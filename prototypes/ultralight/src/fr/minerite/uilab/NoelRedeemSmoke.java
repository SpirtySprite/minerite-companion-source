package fr.minerite.uilab;

import java.util.List;
import java.util.Optional;
import fr.minerite.companion.api.CompanionApi;
import kiru.swing.modules.NoelCalendar;
import kiru.swing.modules.NoelRedeem;
import kiru.swing.modules.AutoNoel;
import kiru.swing.menus.NoelCalendarScreen;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.commands.Commands;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.dialog.*;
import net.minecraft.server.dialog.action.*;
import net.minecraft.server.dialog.input.TextInput;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;

final class NoelRedeemSmoke {
    private static final String[] expected="zf7p5x 68fhn7 s4q29s kjg997 8qh8q2 5jpd29 5rp6p3 6p6eaq e3ha45 4ra2jk x7m7zg bb4s4r h2cb87".split(" ");
    private static volatile int opened,received,clicks;
    private static volatile int batch;
    private static boolean started,done;
    private static int ticks,lastId=-1,ready;
    private static int slot(int day){return 10+(day-1)/6*9+(day-1)%6+((day-1)%6>=3?1:0);}
    private static void calendar(ServerPlayer player){
        opened++;
        var bin=new SimpleContainer(54);
        for(int i=1;i<=24;i++){
            var stack=new ItemStack(Items.PAPER,i);
            if(i%2==0)stack.set(DataComponents.CUSTOM_NAME,Component.literal("Case "+i));
            if(batch==2&&i<=12)stack.set(DataComponents.ITEM_MODEL,net.minecraft.resources.Identifier.parse(i==12?"nexo:iconic_lock":"nexo:iconic_check"));
            bin.setItem(slot(i),stack);
        }
        player.openMenu(new SimpleMenuProvider((id,inv,p)->new ChestMenu(MenuType.GENERIC_9x6,id,inv,bin,6){
            @Override public void clicked(int index,int button,ContainerInput mode,Player actor){
                int day=++clicks;
                if(batch==2)day=13;
                if(index!=slot(day)||button!=0||mode!=ContainerInput.PICKUP)throw new AssertionError("Wrong day slot "+index);
                player.closeContainer();
                var input=new Input("password",new TextInput(200,Component.literal("Mot de passe"),true,"",6,Optional.empty()));
                var message=new net.minecraft.server.dialog.body.PlainMessage(
                    Component.literal("Entre le mot de passe du "+day+" décembre."),300);
                var common=new CommonDialogData(Component.literal("Case "+(day==14?1:day)).withStyle(net.minecraft.ChatFormatting.DARK_RED),Optional.empty(),
                    true,false,DialogAction.CLOSE,List.of(message),List.of(input));
                var template=ParsedTemplate.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE,
                    new com.google.gson.JsonPrimitive("/testnoel $(password)")).getOrThrow();
                var yes=new ActionButton(new CommonButtonData(Component.literal("Valider").withStyle(net.minecraft.ChatFormatting.GREEN),150),Optional.of(new CommandTemplate(template)));
                var no=new ActionButton(new CommonButtonData(Component.literal("Retour"),150),Optional.empty());
                player.connection.send(new net.minecraft.network.protocol.common.ClientboundShowDialogPacket(
                    Holder.direct(new ConfirmationDialog(common,yes,no))));
            }
        },Component.literal(opened==8?"Calendrier de Noël":"Coffre du serveur")));
    }
    static void initialize(CompanionApi api){
        if(!Boolean.getBoolean("companion.uilab.disposable"))throw new AssertionError("Disposable profile required");
        CommandRegistrationCallback.EVENT.register((dispatcher,registry,selection)->{
            dispatcher.register(Commands.literal("noel").executes(c->{calendar(c.getSource().getPlayerOrException());return 1;}));
            dispatcher.register(Commands.literal("testnoel").then(Commands.argument("value",com.mojang.brigadier.arguments.StringArgumentType.word()).executes(c->{
                String code=c.getArgument("value",String.class);
                if(received>=expected.length||!code.equals(expected[batch==2?12:received]))throw new AssertionError("Wrong code "+code);
                System.out.println("NOEL_RECEIVED "+(++received));
                if(received==7)calendar(c.getSource().getPlayerOrException());
                return 1;
            })));
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc->{
            if(done||mc.gui.overlay()!=null)return;
            try{
                if(!started){
                    kiru.swing.modules.ModuleSettings.data.setupVersion=1;
                    if(!(mc.gui.screen() instanceof TitleScreen)){mc.gui.setScreen(new TitleScreen());return;}
                    started=true;TestWorld.open(api);
                }
                TestWorld.tick(api);
                if(mc.level==null||mc.player==null)return;
                ticks++;
                if(ticks==30){mc.options.pauseOnLostFocus=false;mc.player.connection.sendCommand("noel");}
                if(batch!=0){
                    if(ticks>950)throw new AssertionError("Batch timeout "+opened+" "+clicks+" "+received);
                    if(mc.gui.screen()==null&&!AutoNoel.active()&&opened==0){
                        if(batch==3){
                            System.out.println("AUTONOEL_PASSED all known days, server return, checkmarks, locked tiles and no duplicates");
                            done=true;mc.stop();return;
                        }
                        var dispatcher=net.fabricmc.fabric.api.client.command.v2.ClientCommands.getActiveDispatcher();
                        dispatcher.execute("autonoel",(net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource)(Object)mc.player.connection.getSuggestionsProvider());
                        if(!AutoNoel.active())throw new AssertionError("Command not active");
                    }else if(!AutoNoel.active()){
                        int wanted=batch==1?13:1;
                        if(clicks!=wanted||received!=wanted||opened!=wanted+1)
                            throw new AssertionError("Batch "+batch+" opened="+opened+" clicks="+clicks+" sent="+received);
                        System.out.println("AUTONOEL_BATCH "+batch+" sent="+received+" ticks="+ticks);
                        mc.player.closeContainer();batch++;opened=clicks=received=0;
                    }
                    return;
                }
                if(mc.gui.screen() instanceof NoelCalendarScreen && mc.player.containerMenu instanceof ChestMenu menu
                        &&menu.containerId!=lastId&&menu.getSlot(10).hasItem()){
                    if(++ready<3)return;
                    ready=0;lastId=menu.containerId;
                    int day=opened;
                    if(day!=received+1||day!=clicks+1)throw new AssertionError("Unexpected reopen "+day);
                    if(day==1){
                        if(!NoelCalendar.settings().autoRedeem)throw new AssertionError("Default off");
                        NoelCalendar.settings().autoRedeem=false;
                        NoelRedeem.select(menu,1);
                        NoelCalendar.settings().autoRedeem=true;
                        NoelRedeem.select(menu,24);
                    }
                    if(day==14){
                        if(NoelCalendar.codes().containsKey(14))throw new AssertionError("Invented code");
                        NoelCalendar.settings().calendars.computeIfAbsent(NoelCalendar.calendarKey(),k->new java.util.HashMap<>()).put(14,"abcdef");
                    }
                    if(day%2==0)NoelRedeem.select(menu,day);
                    else mc.gameMode.handleContainerInput(lastId,slot(day),0,ContainerInput.PICKUP,mc.player);
                }
                if(clicks==14&&mc.gui.screen() instanceof net.minecraft.client.gui.screens.dialog.DialogScreen<?> &&++ready>12){
                    if(received!=13||opened!=14)throw new AssertionError("Wrong-day dialog submitted");
                    System.out.println("NOEL_REDEEM_PASSED 13 codes, 12 command returns, 1 server return, disabled and unknown days skipped, mismatched day left open");
                    mc.gui.setScreen(null);batch=1;opened=clicks=received=0;
                }
                if(ticks>390)throw new AssertionError("Timeout clicks="+clicks+" received="+received+" opened="+opened+" screen="+mc.gui.screen());
            }catch(Throwable failure){failure.printStackTrace();done=true;mc.stop();}
        });
    }
}
