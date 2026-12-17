package kiru.swing.modules;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Map;
import java.util.regex.Pattern;
import kiru.swing.menus.ServerMenus;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

/** A single pass through the known days, with at most one outstanding click. */
public final class AutoNoel {
    private static final Pattern UNAVAILABLE=Pattern.compile(
        "deja (?:ete )?(?:recupere|ouvert|valide|obtenu|reclame|utilise|collecte)|verrouille|pas encore disponible|indisponible|already (?:claimed|opened)|\\blocked\\b");
    private static AutoNoel run;
    private final Map<Integer,String> codes;
    private final int lastDay;
    private int next=1, sent, timeout=100;
    private boolean clicking;

    private AutoNoel(LocalDate today){
        lastDay=today.getMonthValue()==12?Math.min(today.getDayOfMonth(),24):24;
        codes=NoelCalendar.codes();
    }
    static void initialize(){
        ClientCommandRegistrationCallback.EVENT.register((dispatcher,context)->dispatcher.register(
            ClientCommands.literal("autonoel").executes(c->start())
                .then(ClientCommands.literal("stop").executes(c->{finish("Arrêt demandé");return 1;}))));
    }
    private static void message(String text){
        var player=Minecraft.getInstance().player;
        if(player!=null)player.sendSystemMessage(Component.literal("Noël · "+text));
    }
    private static int start(){
        var mc=Minecraft.getInstance();
        if(run!=null){finish("Arrêt demandé");return 1;}
        if(mc.player==null||!NoelCalendar.minerite()){message("Commande réservée à Minerite.");return 0;}
        if(!NoelCalendar.enabled()||!NoelCalendar.settings().autoRedeem){
            message("Activez le calendrier et la validation automatique.");return 0;
        }
        if(mc.player.containerMenu!=mc.player.inventoryMenu||!mc.player.inventoryMenu.getCarried().isEmpty()){
            message("Fermez le menu et libérez le curseur.");return 0;
        }
        var today=LocalDate.now(ZoneId.of("Europe/Paris"));
        if(today.getMonthValue()!=12&&today.getMonthValue()!=1){message("Calendrier hors saison.");return 0;}
        NoelRedeem.cancel();
        run=new AutoNoel(today);
        mc.player.connection.sendCommand("noel");
        return 1;
    }
    public static boolean active(){return run!=null;}
    static void clear(){run=null;}
    static void finish(String reason){
        if(run==null)return;
        message(reason+" · Codes envoyés : "+run.sent);
        NoelRedeem.cancel();
    }
    static void onClick(){
        if(run!=null&&!run.clicking)finish("Sélection manuelle");
    }
    static void submitted(){
        if(run!=null){run.sent++;run.timeout=100;}
    }
    private static boolean unavailable(ItemStack stack){
        var model=stack.get(DataComponents.ITEM_MODEL);
        if(model!=null&&switch(model.getPath()){
            case "iconic_check","iconic_lock","iconic_jobs_reward_claimed" -> true;
            default -> false;
        })return true;
        var lore=stack.getOrDefault(DataComponents.LORE,ItemLore.EMPTY);
        for(var line:lore.lines())
            if(UNAVAILABLE.matcher(ModuleCatalog.normalize(NoelHolograms.clean(line.getString()))).find())return true;
        return false;
    }
    static void tick(Minecraft mc){
        if(run!=null)run.advance(mc);
    }
    private void advance(Minecraft mc){
        if(--timeout<=0){finish("Calendrier sans réponse");return;}
        if(mc.gui.screen()==null)return;
        if(!(mc.gui.screen() instanceof AbstractContainerScreen<?> screen)
                ||!(screen.getMenu() instanceof ChestMenu menu)||menu!=mc.player.containerMenu
                ||!NoelCalendar.openFor(menu.containerId)||!menu.getCarried().isEmpty()){
            finish("Menu différent ou curseur occupé");return;
        }
        if(ServerMenus.contentRevision(menu.containerId)==0||ServerMenus.loading(menu.containerId))return;
        if(menu.getRowCount()!=6){finish("Calendrier non reconnu");return;}
        // Validate the full grid before sending clicks, even for generic chest titles.
        for(int i=1;i<=24;i++)if(NoelRedeem.dayAt(menu,slot(i))!=i)return;
        while(next<=lastDay){
            int day=next++, index=slot(day);
            String code=codes.get(day);
            if(code==null||!NoelHolograms.code(code)||unavailable(menu.getSlot(index).getItem()))continue;
            clicking=true;
            try{mc.gameMode.handleContainerInput(menu.containerId,index,0,ContainerInput.PICKUP,mc.player);}
            finally{clicking=false;}
            return;
        }
        finish("Calendrier parcouru");
    }
    private static int slot(int day){
        int column=(day-1)%6;
        return 10+(day-1)/6*9+column+(column>=3?1:0);
    }
}
