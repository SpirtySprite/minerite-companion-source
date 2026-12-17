package kiru.swing.modules;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.*;
import kiru.swing.modules.CrateKeys.Kind;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.*;

public final class CrateAura {
    static final Kind[] TYPES=Kind.values();
    private static KeyMapping key;
    private static final CrateKeys.Shortcut shortcut=new CrateKeys.Shortcut();
    private final CrateKeys.Startup startup=new CrateKeys.Startup();
    private boolean started;
    private static CrateAura running;
    private static String last="À l’arrêt";
    private static java.lang.ref.WeakReference<ClientLevel> boundWorld=new java.lang.ref.WeakReference<>(null);
    final LocalPlayer player;
    final Vec3 origin;
    final int original;
    final int[] counts=new int[TYPES.length], slots=new int[TYPES.length];
    final int[] rotation=new int[TYPES.length];
    final String[] names=new String[36];
    final Kind[] kinds=new Kind[36];
    final CrateKeys.Batch batch;
    private static final CrateKeys.Timers timers=new CrateKeys.Timers();
    private final CrateLoot loot=new CrateLoot();
    private long waitUntil,finishAfter;
    Map<Kind,List<CrateTargets.Target>> targets=Map.of();
    int ticks,selected,emptyTicks,nextClick,staged=-1,stageSlot=-1,nextScan,swaps;
    ItemStack parked=ItemStack.EMPTY;

    static void initialize(KeyMapping.Category category){
        key=KeyMappingHelper.registerKeyMapping(new KeyMapping("key.vector.crates",InputConstants.UNKNOWN.getValue(),category));
    }
    static String binding(){return key==null||key.isUnbound()?"Sans touche":key.getTranslatedKeyMessage().getString();}
    public static boolean active(){return running!=null;}
    static String status(){return active()?running.progress():last;}
    private static String issue(Minecraft mc){
        if(!RemoteModules.allowed("crates")||mc.player==null||mc.level==null||mc.gameMode==null
                ||mc.getCurrentServer()==null||!StaffPresence.minerite(mc.getCurrentServer().ip))return "Rejoignez Minerite";
        if(!mc.player.isAlive()||mc.player.isSpectator()||mc.player.isPassenger())return "Joueur indisponible";
        if(mc.player.containerMenu!=mc.player.inventoryMenu||!mc.player.inventoryMenu.getCarried().isEmpty())return "Fermez le conteneur";
        if(AutoMining.active()||AutoTnt.active()||OreSweep.active())return "Arrêtez le minage automatique";
        return null;
    }
    private static void notice(String text){
        last=text;
        var p=Minecraft.getInstance().player;
        if(p!=null)p.sendOverlayMessage(Component.literal("Aura de coffres · "+text));
    }
    static void clearBindings(){CrateTargets.clear();notice("Associations effacées");}
    private static void checkWorld(Minecraft mc){
        if(boundWorld.get()!=mc.level){
            CrateTargets.clear();
            boundWorld=new java.lang.ref.WeakReference<>(mc.level);
        }
    }
    private static void bind(Minecraft mc){
        var issue=issue(mc);
        if(issue!=null){notice(issue);return;}
        checkWorld(mc);
        var kind=CrateKeys.parse(mc.player.getMainHandItem().getHoverName().getString(),true,PackGlyphs.entries());
        if(kind==null){notice("Prenez une clé en main");return;}
        notice(CrateTargets.bind(mc,kind)?"Coffre associé · "+kind.label:"Visez un coffre à portée");
    }
    public static void toggle(){
        var mc=Minecraft.getInstance();
        if(active()){running.finish(mc,"Arrêt manuel");return;}
        var issue=issue(mc);
        if(issue!=null){notice(issue);return;}
        checkWorld(mc);
        var start=new CrateAura(mc.player);
        if(start.batch.left()==0){notice("Aucune clé en vrac reconnue");return;}
        running=start;
        if(mc.gui.screen()!=null)mc.gui.setScreen(null);
        notice(start.progress());
    }
    static void tick(){
        var mc=Minecraft.getInstance();
        boolean clicked=false;
        while(key!=null && key.consumeClick())clicked=true;
        if(shortcut.press(clicked,key!=null && key.isDown()) && mc.gui.screen()==null){
            if(mc.options.keyShift.isDown()){
                if(active())running.finish(mc,"Association");
                bind(mc);
            }else toggle();
        }
        if(active())running.advance(mc);
    }
    CrateAura(LocalPlayer p){
        player=p;origin=p.position();selected=original=p.getInventory().getSelectedSlot();
        inventory();
        batch=new CrateKeys.Batch(counts);
    }
    private void inventory(){
        Arrays.fill(counts,0);
        Arrays.fill(slots,-1);
        for(int i=0;i<36;i++){
            ItemStack stack=player.getInventory().getItem(i);
            if(stack.isEmpty())continue;
            String name=stack.getHoverName().getString();
            if(!name.equals(names[i])){
                names[i]=name;
                kinds[i]=CrateKeys.parse(name,true,PackGlyphs.entries());
            }
            if(kinds[i]==null)continue;
            int id=kinds[i].ordinal();
            counts[id]+=stack.getCount();
            if(slots[id]<0 || i==selected)slots[id]=i;
        }
    }
    String progress(){
        if(!started && running==this)return "Préparation · Relâchez les touches et les boutons de souris";
        long left=waitUntil-System.nanoTime();
        return batch.used+" utilisées · "+batch.left()+" restantes"+(left>0?" · Animation "+((left+999_999_999)/1_000_000_000)+" s":"");
    }
    private void swap(Minecraft mc){
        mc.gameMode.handleContainerInput(player.inventoryMenu.containerId,staged,stageSlot,ContainerInput.SWAP,player);
    }
    private boolean restore(Minecraft mc){
        if(staged<0)return true;
        // An empty hotbar slot needed no displaced item. A reward may now occupy
        // the key's old inventory slot, so leave both slots alone.
        if(parked.isEmpty()){staged=-1;return true;}
        if(player.containerMenu!=player.inventoryMenu || !player.inventoryMenu.getCarried().isEmpty()
                || !ItemStack.matches(parked,player.getInventory().getItem(staged)))return false;
        swap(mc);
        staged=-1;
        return true;
    }
    private void finish(Minecraft mc,String reason){
        running=null;
        if(player==mc.player && player.level()==mc.level && mc.gameMode!=null){
            if(!restore(mc))reason+=" · Vérifiez la barre rapide";
            if(player.getInventory().getSelectedSlot()==selected)player.getInventory().setSelectedSlot(original);
        }
        notice(reason+" · "+progress());
    }
    private void advance(Minecraft mc){
        ticks++;
        if(mc.player!=player || player.level()!=mc.level || boundWorld.get()!=mc.level){finish(mc,"Monde modifié");return;}
        if(started && mc.player.containerMenu==player.inventoryMenu && player.inventoryMenu.getCarried().isEmpty())loot.observe(player);
        var inv=player.getInventory();
        String issue=issue(mc);
        if(issue!=null){finish(mc,issue);return;}
        if(inv.getSelectedSlot()!=selected){finish(mc,"Case sélectionnée modifiée");return;}
        if(player.position().distanceToSqr(origin)>.25){finish(mc,"Déplacement détecté");return;}
        String input=mc.gui.screen()!=null?"Menu ouvert":mc.gui.overlay()!=null?"Écran de chargement":
                player.isUsingItem()?"Objet en cours d’utilisation":mc.options.keyAttack.isDown()?"Attaque":
                mc.options.keyUse.isDown()?"Clic droit":mc.options.keyShift.isDown()?"Accroupissement":null;
        if(!started){
            if(!startup.ready(input!=null || (key!=null && key.isDown()))){
                if(ticks>=100)finish(mc,input==null?"Raccourci maintenu":input);
                return;
            }
            started=true;
            loot.begin(player);
            notice(progress());
        }else if(input!=null){
            finish(mc,input);return;
        }
        boolean pendingBefore=batch.pending();
        inventory();
        batch.observe(counts,ticks);
        long now=System.nanoTime();
        if(pendingBefore && !batch.pending())finishAfter=Math.max(finishAfter,now+1_000_000_000L);
        if(ticks%20==0)notice(progress());
        if(batch.left()==0 || inv.getFreeSlot()<0){
            if(now>=finishAfter && !batch.pending())finish(mc,batch.left()==0?"Terminé":"Inventaire plein");
            return;
        }
        if(ticks<nextClick)return;
        if(ticks>=nextScan){
            targets=CrateTargets.scan(mc);
            nextScan=ticks+10;
        }
        int mask=0;
        for(int i=0;i<slots.length;i++)if(slots[i]>=0 && targets.containsKey(TYPES[i]) && timers.ready(i,now))mask|=1<<i;
        for(int id;(id=batch.next(mask))>=0;){
            mask&=~(1<<id);
            HitResult hit=null;
            var choices=targets.get(TYPES[id]);
            int index=0;
            for(int j=0;j<choices.size();j++){
                index=(rotation[id]+j)%choices.size();
                hit=choices.get(index).hit(mc);
                if(hit!=null)break;
            }
            if(hit==null)continue;
            int slot=slots[id];
            if(slot>=9){
                if(staged>=0){
                    if(!parked.isEmpty() && batch.pending())continue;
                    if(!restore(mc)){finish(mc,"Inventaire modifié");return;}
                    return;
                }
                stageSlot=original;
                for(int j=0;j<9;j++)if(inv.getItem(j).isEmpty()){stageSlot=j;break;}
                parked=inv.getItem(stageSlot).copy();
                staged=slot;
                if(++swaps>4){staged=-1;finish(mc,"Échange de clé non confirmé");return;}
                swap(mc);
                nextClick=ticks+2;
                emptyTicks=0;
                return;
            }
            inv.setSelectedSlot(selected=slot);
            if(CrateKeys.parse(player.getMainHandItem().getHoverName().getString(),true,PackGlyphs.entries())!=TYPES[id]){
                finish(mc,"Clé déplacée");return;
            }
            if(hit instanceof EntityHitResult e)mc.gameMode.interact(player,e.getEntity(),e,InteractionHand.MAIN_HAND);
            else mc.gameMode.useItemOn(player,InteractionHand.MAIN_HAND,(BlockHitResult)hit);
            kiru.swing.compat.MinecraftAccess.swingMainHand(player);
            int seconds=ModuleSettings.data.crateSeconds;
            long sent=System.nanoTime();
            timers.start(id,sent,seconds);
            waitUntil=sent+seconds*1_000_000_000L;
            finishAfter=waitUntil+1_000_000_000L;
            batch.sent(id,counts[id],ticks,seconds);
            rotation[id]=index+1;
            swaps=0;
            emptyTicks=0;
            nextClick=ticks+2;
            return;
        }
        for(int i=0;i<slots.length;i++){
            if(batch.remaining[i]>0 && batch.deadline[i]==0 && !timers.ready(i,now)){emptyTicks=0;return;}
        }
        if(!batch.pending() && now>=finishAfter && ++emptyTicks>=30)finish(mc,batch.failed>0?"Sans confirmation":"Coffres hors portée ou non associés");
    }
}
