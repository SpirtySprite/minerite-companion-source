package kiru.swing.modules;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import kiru.swing.compat.NativeInput;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.level.block.Blocks;

public final class AutoMining {
    private static KeyMapping toggle;
    private static KeyMapping mode;
    private static final AutoMiningState state = new AutoMiningState();
    private static Object sessionLevel,sessionPlayer;
    private static final kiru.swing.modules.mining.MiningAim aim=new kiru.swing.modules.mining.MiningAim();
    private static boolean optimising;
    private static float miningYaw;
    private static String lastStatus="À l’arrêt";
    private static final kiru.swing.modules.mining.AdaptiveMiningPilot pilot=new kiru.swing.modules.mining.AdaptiveMiningPilot();
    public static boolean optimising(){return optimising&&active()&&(ModuleSettings.data.autoMining.adaptive||ModuleSettings.data.autoMining.optimiseBps);}
    public static boolean mining(){return active()&&ModuleSettings.data.autoMining.mine&&(ModuleSettings.data.autoMining.adaptive?!pilot.paused(Minecraft.getInstance())&&pilot.mine():!optimising()||aim.aligned());}
    public static String status(){return active()?ModuleSettings.data.autoMining.adaptive?pilot.status():"Mode manuel : réglages conservés":lastStatus;}
    private static int toolSlot(Minecraft mc){
        var inventory=mc.player.getInventory();
        int held=inventory.getSelectedSlot();
        var settings=ModuleSettings.data.autoMining;
        if(!settings.adaptive||!settings.mine||active())return inventory.getItem(held).is(ItemTags.PICKAXES)?held:-1;
        return availablePickaxe(mc,held);
    }
    private static int availablePickaxe(Minecraft mc,int held){
        var inventory=mc.player.getInventory();
        int best=-1;
        float speed=-1;
        for(int i=0;i<9;i++){
            var tool=inventory.getItem(i);
            if(!tool.is(ItemTags.PICKAXES)||kiru.swing.modules.mining.AdaptiveMiningPilot.almostBroken(tool))continue;
            if(i==held)return held;
            float candidate=tool.getDestroySpeed(Blocks.STONE.defaultBlockState());
            if(candidate>speed){speed=candidate;best=i;}
        }
        return best;
    }
    public static String detectedTool(){
        var mc=Minecraft.getInstance();
        if(mc.player==null)return "En jeu uniquement";
        int slot=toolSlot(mc);
        if(slot<0)return "Aucune pioche disponible";
        return mc.player.getInventory().getItem(slot).getHoverName().getString()+" · case "+(slot+1);
    }
    public static String dimensions(){
        var mc=Minecraft.getInstance();
        if(mc.player==null)return "En jeu uniquement";
        int slot=toolSlot(mc);
        if(slot<0)return "—";
        var size=aim.footprint(mc.player.getInventory().getItem(slot));
        String width="";
        if(active()&&ModuleSettings.data.autoMining.adaptive){
            var cut=pilot.cut();
            if(cut.left()+cut.right()+1>size.width())width=" · largeur observée "+(cut.left()+cut.right()+1);
        }
        return size.width()+" × "+size.height()+" × "+size.depth()+" blocs"+width+" · portée "+String.format(java.util.Locale.ROOT,"%.1f",mc.player.blockInteractionRange());
    }
    public static kiru.swing.modules.mining.PickaxeCut activeCut(){
        return optimising&&active()&&ModuleSettings.data.autoMining.adaptive&&ModuleSettings.data.autoMining.mine?pilot.cut():null;
    }
    public static boolean aimAligned(){return aim.aligned();}
    public static String rate(){return String.format(java.util.Locale.ROOT,"%.1f BPS · %s",kiru.swing.modules.mining.MiningFeedback.bps(),aim.sprint()?"sprint":"marche");}
    public static void initialize(KeyMapping.Category category) {
        toggle = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.kiru.auto_mining", com.mojang.blaze3d.platform.InputConstants.KEY_J, category));
        mode = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.kiru.auto_sprint_mode", com.mojang.blaze3d.platform.InputConstants.KEY_LSHIFT, category));
    }
    public static String binding() { return toggle == null ? "J" : toggle.getTranslatedKeyMessage().getString(); }
    public static String modeBinding(){return mode==null?"Left Shift":mode.getTranslatedKeyMessage().getString();}
    private static boolean modeHeld(Minecraft mc){
        if(mode==null)return false;var key=KeyMappingHelper.getBoundKeyOf(mode);if(key.getValue()<0)return false;
        return key.getType()==InputConstants.Type.MOUSE?NativeInput.mouseButton(mc.getWindow().handle(),key.getValue())==1:kiru.swing.compat.NativeInput.keyDown(mc.getWindow(),key.getValue());
    }
    private static boolean allowed(Minecraft mc) {
        return RemoteModules.allowed("auto") && ModuleSettings.data.autoMiningEnabled && mc.player != null && mc.level != null && mc.player.isAlive() && !mc.player.isSpectator();
    }
    public static boolean active() {
        var mc = Minecraft.getInstance();
        return state.active && sessionLevel == mc.level && sessionPlayer == mc.player && allowed(mc);
    }
    /** A deliberate Start from settings is equivalent to the module shortcut. */
    public static void start(){
        var mc=Minecraft.getInstance();if(active())return;
        var issue=startIssue();
        if(!issue.isEmpty()){lastStatus=issue;return;}
        var settings=ModuleSettings.data.autoMining;
        if(settings.adaptive&&settings.mine){
            int slot=toolSlot(mc);
            mc.player.getInventory().setSelectedSlot(slot);
        }
        if(!ModuleSettings.data.autoMiningEnabled){ModuleSettings.data.autoMiningEnabled=true;ModuleSettings.save();}
        SmartMining.stop("Minage automatique activé");state.start(modeHeld(mc));sessionLevel=mc.level;sessionPlayer=mc.player;
        var target=settings.target;target.sanitize();
        if(settings.applyAngles&&target.configured){
            float yaw=(float)target.yaw,pitch=(float)target.pitch;
            mc.player.setYRot(yaw);mc.player.yRotO=yaw;
            mc.player.setXRot(pitch);mc.player.xRotO=pitch;
            mc.player.yHeadRot=yaw;mc.player.yHeadRotO=yaw;
        }
        kiru.swing.modules.mining.MiningFeedback.reset();aim.reset();miningYaw=mc.player.getYRot();pilot.start(mc);
    }
    static String startIssue(){
        var mc=Minecraft.getInstance();
        if(!RemoteModules.allowed("auto"))return "Désactivé par l’administrateur";
        if(mc.player==null||mc.level==null||!mc.player.isAlive()||mc.player.isSpectator())return "Rejoignez une mine avant de démarrer";
        var settings=ModuleSettings.data.autoMining;
        if(!settings.forward&&!settings.mine)return "Activez le déplacement ou le minage dans les commandes manuelles";
        if(settings.adaptive&&settings.mine&&toolSlot(mc)<0)return "Placez une pioche en bon état dans la barre rapide";
        return "";
    }
    public static void tick() {
        var mc = Minecraft.getInstance();
        boolean shift = modeHeld(mc);
        if (state.active && (!allowed(mc) || sessionLevel != mc.level || sessionPlayer != mc.player || !ModuleSettings.data.autoMining.forward&&!ModuleSettings.data.autoMining.mine)) { stop(); }
        while (toggle != null && toggle.consumeClick()) {
            if (!allowed(mc) || !mc.isWindowActive() || mc.gui.screen()!=null) { continue; }
            if (state.active) { stop(); notify(mc, "Auto mining off"); }
            else {
                start();
                if(!active())notify(mc,lastStatus);
                else notify(mc,ModuleSettings.data.autoMining.adaptive?"Minage adaptatif démarré":"Marche automatique · "+modeBinding()+" pour changer d’allure");
            }
        }
        if(active()&&ModuleSettings.data.autoMining.adaptive){
            optimising=!pilot.paused(mc);
            var held=mc.player.getMainHandItem();
            if(optimising&&ModuleSettings.data.autoMining.mine&&held.is(ItemTags.PICKAXES)&&kiru.swing.modules.mining.AdaptiveMiningPilot.almostBroken(held)){
                var inventory=mc.player.getInventory();
                int next=availablePickaxe(mc,inventory.getSelectedSlot());
                if(next>=0){mc.gameMode.stopDestroyBlock();inventory.setSelectedSlot(next);aim.reset();}
            }
            if(!pilot.tick(mc,aim,ModuleSettings.data.autoMining.forward,ModuleSettings.data.autoMining.mine)){
                String reason=pilot.status();stop();lastStatus=reason;notify(mc,reason);
            }
            return;
        }
        boolean oldSprint = state.sprint;
        if(active()&&ModuleSettings.data.autoMining.optimiseBps&&ModuleSettings.data.autoMining.mine)state.synchronizeShift(shift);
        else if (mc.isWindowActive() && mc.gui.screen()==null) { state.tick(allowed(mc), shift); } else { state.synchronizeShift(shift); }
        boolean optimise=active()&&ModuleSettings.data.autoMining.optimiseBps&&ModuleSettings.data.autoMining.mine&&mc.player.getMainHandItem().is(net.minecraft.tags.ItemTags.PICKAXES);
        if(optimise&&!optimising){kiru.swing.modules.mining.MiningFeedback.reset();aim.reset();miningYaw=mc.player.getYRot();}
        optimising=optimise;
        if(optimise)aim.tick(mc,miningYaw,aim.footprint(mc,null),30,true);
        if (active() && ModuleSettings.data.autoMining.forward && !(optimise?aim.sprint():state.sprint)) { mc.player.setSprinting(false); }
        if (active() && oldSprint != state.sprint) { notify(mc, state.sprint ? "Auto movement · sprint" : "Auto movement · walk"); }
    }
    public static void stop() {
        var mc = Minecraft.getInstance();
        if (state.active && mc.player != null) { mc.player.setSprinting(false); }
        if(state.active&&mc.gameMode!=null&&mc.level!=null)mc.gameMode.stopDestroyBlock();
        if(state.active)kiru.swing.modules.mining.MiningFeedback.reset();
        optimising=false;state.stop(); sessionLevel = null;sessionPlayer=null;lastStatus="Arrêt manuel";
    }

    public static boolean input(KeyMapping key, boolean physical) {
        if (!active()) { return physical; }
        var mc = Minecraft.getInstance();
        var settings = ModuleSettings.data.autoMining;
        if(settings.adaptive){
            if(pilot.paused(mc))return physical;
            if(physical&&mc.gui.screen()==null&&(key==mc.options.keyUp||key==mc.options.keyDown||key==mc.options.keyLeft||key==mc.options.keyRight||key==mc.options.keyJump)){
                stop();return physical;
            }
            if(key==mc.options.keyAttack)return pilot.mine()||physical;
            if(key==mc.options.keyUp)return pilot.forward()||physical;
            if(key==mc.options.keySprint)return pilot.forward()&&pilot.maySprint()&&aim.sprint()||physical;
            return physical;
        }
        if (settings.mine && key == mc.options.keyAttack) { return mc.gui.screen()==null&&mc.gui.overlay()==null&&(!optimising()||aim.aligned())||physical; }
        if (settings.forward && key == mc.options.keyUp) { return !optimising()||aim.aligned()&&kiru.swing.modules.mining.MiningAim.groundAhead(mc,miningYaw); }
        if (settings.forward && key == mc.options.keySprint) { return optimising()?aim.sprint():state.sprint; }
        if (settings.forward && key == mc.options.keyShift) {
            var bound = KeyMappingHelper.getBoundKeyOf(key);
            if (mode != null && bound.getValue() >= 0 && bound.equals(KeyMappingHelper.getBoundKeyOf(mode))) { return false; }
        }
        return physical;
    }
    private static void notify(Minecraft mc, String text) { mc.gui.hud.setOverlayMessage(kiru.swing.i18n.FrenchUI.component(text), false); }
}
