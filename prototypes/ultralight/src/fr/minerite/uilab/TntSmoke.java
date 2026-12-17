package fr.minerite.uilab;

import java.util.List;
import fr.minerite.companion.api.CompanionApi;
import kiru.swing.modules.AutoTnt;
import kiru.swing.hud.HudLayout;
import kiru.swing.stats.MiningStats;
import kiru.swing.ui.UiOptions;
import net.minecraft.client.gui.screens.ChatScreen;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.block.Blocks;

final class TntSmoke {
    private static volatile int placements, tools, boxes, requests;
    private static volatile boolean wrongPrice, unsafeTransfer, wrongBin;
    private static volatile int trashVisits, discarded;
    private static boolean opened, started, done, stopTest, captured;
    private static int ticks, restartAt;

    private static ItemStack placer() {
        var tool = new ItemStack(Items.STICK);
        tool.set(DataComponents.ITEM_MODEL, net.minecraft.resources.Identifier.withDefaultNamespace("tnt"));
        tool.set(DataComponents.CUSTOM_NAME, Component.literal("Poseur de TNT ▸ \ua595"));
        tool.set(DataComponents.LORE, new ItemLore(List.of(Component.literal("Durabilité: 17280/17280"),
                Component.literal("Quantité : 1"), Component.literal("Total : " + (wrongPrice ? "950,000$" : "900,000$")))));
        return tool;
    }
    private static net.minecraft.world.item.Item item(String name) {
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.withDefaultNamespace(name));
    }
    private static ItemStack box() {
        var item = new ItemStack(item("red_shulker_box"));
        item.set(DataComponents.CUSTOM_NAME, Component.literal("Shulker de TNT"));
        item.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.TNT,64))));
        return item;
    }
    private static ItemStack namedBox(ItemStack... contents) {
        var stack = box();
        stack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(contents)));
        return stack;
    }

    private static void trash(ServerPlayer player) {
        trashVisits++;
        var bin = new SimpleContainer(27);
        // This was an eligible empty when /trash was issued. The authoritative menu now says otherwise.
        player.getInventory().setItem(22, namedBox(new ItemStack(Items.DIAMOND)));
        player.openMenu(new SimpleMenuProvider((id,inv,p) -> new ChestMenu(MenuType.GENERIC_9x3,id,inv,bin,3) {
            @Override public void clicked(int index,int button,ContainerInput input,Player actor) {
                var slot = getSlot(index);
                if (wrongBin || slot.container != inv || slot.getContainerSlot()!=4
                        || input!=ContainerInput.QUICK_MOVE || !ItemStack.matches(slot.getItem(),namedBox())) unsafeTransfer=true;
                super.clicked(index,button,input,actor);
            }
            @Override public void removed(Player actor) {
                for (int i=0;i<bin.getContainerSize();i++) {
                    var item=bin.getItem(i);
                    if (item.isEmpty()) continue;
                    if (!ItemStack.matches(item,namedBox())) unsafeTransfer=true;
                    discarded+=item.getCount();
                }
                super.removed(actor);
            }
        },Component.literal(wrongBin ? "Stockage" : "Poubelle")));
    }

    private static void shop(ServerPlayer player, boolean confirm, boolean tool) {
        var shelf = new SimpleContainer(27);
        if (confirm) {
            shelf.setItem(11, new ItemStack(item("red_stained_glass_pane")));
            shelf.setItem(13, tool ? placer() : box());
            shelf.setItem(15, new ItemStack(item("lime_stained_glass_pane")));
        } else {
            var decoy = placer();
            decoy.set(DataComponents.CUSTOM_NAME,Component.literal("Poseur de TNT ▸ Rare"));
            shelf.setItem(1, decoy);
            shelf.setItem(4, placer());
            shelf.setItem(6, box());
            shelf.setItem(8, new ItemStack(item("red_shulker_box")));
        }
        player.openMenu(new SimpleMenuProvider((id,inv,p) -> new ChestMenu(MenuType.GENERIC_9x3,id,inv,shelf,3) {
            @Override public void clicked(int slot,int button,ContainerInput input,Player actor) {
                if (!confirm && (slot==4 || slot==6)) shop(player,true,slot==4);
                else if (confirm && slot==15) {
                    if (tool) tools++; else boxes++;
                    player.closeContainer();
                    player.getInventory().setItem(tool ? 12 : 4, tool ? placer() : box());
                } else throw new AssertionError("Unexpected shop action " + slot);
            }
        },Component.literal(confirm ? "Achat de " + (tool ? "Poseur de TNT" : "Shulker de TNT") : "Boutique")));
    }

    static void initialize(CompanionApi api) {
        CommandRegistrationCallback.EVENT.register((dispatcher,registry,selection)->dispatcher.register(Commands.literal("trash").executes(context->{
            trash(context.getSource().getPlayerOrException()); return 1;
        })));
        CommandRegistrationCallback.EVENT.register((dispatcher,registry,selection)->dispatcher.register(Commands.literal("shop").executes(context->{
            requests++; shop(context.getSource().getPlayerOrException(),false,false); return 1;
        })));
        UseBlockCallback.EVENT.register((player,world,hand,hit)->{
            if (!player.getItemInHand(hand).is(Items.STICK)) return InteractionResult.PASS;
            if (player instanceof ServerPlayer serverPlayer) {
                var target = hit.getBlockPos().relative(hit.getDirection());
                if (target.getZ()!=0 || target.getY()!=160 || !world.isEmptyBlock(target)) return InteractionResult.FAIL;
                for (int z=-1;z<=1;z++) world.setBlock(target.offset(0,0,z),Blocks.TNT.defaultBlockState(),3);
                placements++;
                if (placements==4 || placements==13) player.getInventory().setItem(4,namedBox());
                if ((placements==5 && boxes!=1) || (placements==14 && boxes!=2)) unsafeTransfer=true;
                if (placements==8 || placements==20) player.setItemInHand(hand,ItemStack.EMPTY);
                if (placements==20) wrongPrice=true;
            }
            return InteractionResult.SUCCESS;
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc->{
            if(done || mc.gui.overlay()!=null)return;
            try {
                if(!opened){
                    if(!Boolean.getBoolean("companion.uilab.disposable")) throw new AssertionError("Use a disposable review profile");
                    kiru.swing.modules.ModuleSettings.data.setupVersion=1;
                    if(!(mc.gui.screen() instanceof TitleScreen)){mc.gui.setScreen(new TitleScreen());return;}
                    opened=true;TestWorld.open(api);
                }
                TestWorld.tick(api);
                if(mc.level==null || mc.player==null)return;
                ticks++;
                if(ticks==50){
                    mc.gui.setScreen(null);
                    mc.options.pauseOnLostFocus=false;
                    mc.player.getInventory().setItem(0,new ItemStack(Items.DIAMOND_PICKAXE));
                    mc.player.getInventory().setSelectedSlot(0);
                    HudLayout.settings.session.visible=true;
                    UiOptions.current.webHud=true;
                    MiningStats.reset();
                    MiningStats.mining();
                    mc.gui.setScreen(new ChatScreen("",false));
                }
                if(ticks==57||ticks==65){
                    if(!(mc.gui.screen() instanceof ChatScreen)||!HudLayout.bounds.containsKey(HudLayout.Widget.SESSION))
                        throw new AssertionError("Session panel hidden in chat web="+UiOptions.current.webHud+" "+HudLayout.bounds.keySet());
                    MiningStats.mining();
                    var block=mc.player.blockPosition().offset(3,2,ticks==57?0:1);
                    mc.level.setServerVerifiedBlockState(block,Blocks.DIAMOND_ORE.defaultBlockState(),3);
                    MiningStats.attempt(block);
                    mc.level.setServerVerifiedBlockState(block,Blocks.AIR.defaultBlockState(),3);
                    mc.player.getInventory().setItem(1,new ItemStack(Items.DIAMOND,ticks==57?3:7));
                    if(ticks==57)UiOptions.current.webHud=false;
                }
                if(ticks==72){
                    var session=MiningStats.book.active;
                    if(session.totalDrops()!=7||session.observedBlocks!=2)
                        throw new AssertionError("Chat session drops="+session.totalDrops()+" blocks="+session.observedBlocks);
                    mc.gui.setScreen(null);
                    UiOptions.current.webHud=true;
                    System.out.println("CHAT_SESSION_PASSED both HUD modes, 2 observed blocks, 7 drops");
                }
                if(ticks==76){
                    mc.options.pauseOnLostFocus=false;
                    var server=mc.getSingleplayerServer();
                    server.execute(()->{
                        var p=server.getPlayerList().getPlayers().getFirst();
                        p.getInventory().clearContent();
                        p.teleportTo(-2.6,160,.67);
                        p.getAbilities().mayfly=true;p.getAbilities().flying=false;p.onUpdateAbilities();
                        var inv=p.getInventory();
                        for(int i=0;i<36;i++)inv.setItem(i,new ItemStack(Items.STONE));
                        inv.setItem(0,placer());inv.setSelectedSlot(0);inv.setItem(4,box());
                        inv.setItem(12,ItemStack.EMPTY);
                        inv.setItem(20,box()); // A full reserve must not mask depletion or count as a delivery.
                        inv.setItem(21,namedBox()); inv.setItem(22,namedBox());
                        inv.setItem(23,namedBox(new ItemStack(Items.DIAMOND)));
                        inv.setItem(24,namedBox(new ItemStack(Items.TNT),new ItemStack(Items.DIAMOND)));
                        inv.setItem(25,new ItemStack(item("red_shulker_box")));
                        var similar=namedBox();similar.set(DataComponents.CUSTOM_NAME,Component.literal("Shulker de TNT privée"));inv.setItem(26,similar);
                        var unknown=namedBox();unknown.remove(DataComponents.CONTAINER);
                        unknown.set(DataComponents.LORE,new ItemLore(List.of(Component.literal("Vide"))));inv.setItem(27,unknown);
                        var fake=new ItemStack(Items.PAPER);fake.set(DataComponents.CUSTOM_NAME,Component.literal("Shulker de TNT"));
                        fake.set(DataComponents.CONTAINER,ItemContainerContents.EMPTY);inv.setItem(28,fake);
                        inv.setItem(29,namedBox(new ItemStack(Items.TNT)));
                        for(int x=-40;x<=3;x++)for(int z=-1;z<=1;z++)server.overworld().setBlock(new BlockPos(x,160,z),Blocks.AIR.defaultBlockState(),3);
                        for(int x=-40;x<=3;x++)for(int z=-1;z<=1;z++)server.overworld().setBlock(new BlockPos(x,159,z),Blocks.STONE.defaultBlockState(),3);
                    });
                }
                if(ticks==112){
                    mc.gui.setScreen(null);mc.player.setYRot(-90);mc.player.setXRot(27.5f);
                    if(!mc.player.onGround() || mc.player.getAbilities().flying) throw new AssertionError("Expected a grounded start");
                    AutoTnt.toggle();started=true;
                    var focus=mc.getWindow().getClass().getDeclaredField("focused");
                    var pause=net.minecraft.client.Minecraft.class.getDeclaredMethod("pauseIfInactive");
                    var last=net.minecraft.client.Minecraft.class.getDeclaredField("lastActiveTime");
                    focus.setAccessible(true);pause.setAccessible(true);last.setAccessible(true);
                    boolean original=focus.getBoolean(mc.getWindow());
                    long previous=last.getLong(mc);
                    try{
                        mc.options.pauseOnLostFocus=true;
                        focus.setBoolean(mc.getWindow(),false);
                        last.setLong(mc,net.minecraft.util.Util.getMillis()-1000);
                        pause.invoke(mc);
                        if(mc.gui.screen()!=null||!AutoTnt.active())throw new AssertionError("Lost focus paused Auto TNT");
                        System.out.println("TNT_FOCUS_PASSED simulated focus loss with vanilla auto pause enabled");
                    }finally{
                        focus.setBoolean(mc.getWindow(),original);
                        last.setLong(mc,previous);
                        mc.options.pauseOnLostFocus=false;
                    }
                }
                if(started && placements>=10 && !stopTest) {
                    if(Math.abs(mc.player.getZ()-.5)>.14 || mc.player.getX()>-8 || Math.abs(mc.player.getXRot()-17.7)>.01)
                        throw new AssertionError("Lane drift or wrong flight direction: "+mc.player.position());
                    AutoTnt.toggle();
                    if(AutoTnt.active())throw new AssertionError("Toggle did not stop");
                    AutoTnt.toggle();stopTest=true;
                }
                if(placements >= 15 && !captured) {
                    captured=true;
                    net.minecraft.client.Screenshot.takeScreenshot(mc.gameRenderer.mainRenderTarget(), image->{
                        try { image.writeToFile(java.nio.file.Path.of(System.getProperty("companion.uilab.root"),"build","auto-tnt-local.png")); }
                        catch(java.io.IOException failure){throw new IllegalStateException(failure);}
                        finally{image.close();}
                    });
                }
                if(restartAt != 0 && ticks == restartAt){
                    mc.gui.setScreen(null);
                    mc.player.setYRot(-90); mc.player.setXRot(17.7f);
                    AutoTnt.toggle();started=true;
                }
                if(started && !AutoTnt.active() && wrongBin){
                    if(trashVisits!=3 || discarded!=2 || unsafeTransfer || !AutoTnt.status().contains("Menu différent"))
                        throw new AssertionError("Unexpected action in unrelated container: "+AutoTnt.status());
                    System.out.println("AUTO_TNT_SMOKE_PASSED placements="+placements+" tools="+tools+" boxes="+boxes+" discarded="+discarded+" protected boxes retained, wrong container and wrong price rejected");
                    done=true; mc.stop(); return;
                }
                if(started && !AutoTnt.active()){
                    if(placements!=20 || tools!=1 || boxes!=2 || requests!=4 || trashVisits!=2 || discarded!=2 || unsafeTransfer || !AutoTnt.status().contains("prix attendu"))
                        throw new AssertionError("Stopped: "+AutoTnt.status()+" placements="+placements+" tools="+tools+" boxes="+boxes+" requests="+requests+" pos="+mc.player.position());
                    started=false;wrongBin=true;
                    var server=mc.getSingleplayerServer();
                    server.execute(()->{
                        var player=server.getPlayerList().getPlayers().getFirst();
                        player.closeContainer();
                        player.getInventory().setItem(0,placer());
                        player.getInventory().setSelectedSlot(0);
                        player.getInventory().setItem(4,namedBox());
                        player.getInventory().setItem(20,ItemStack.EMPTY);
                    });
                    restartAt=ticks+15;
                }
                if(ticks>950)throw new AssertionError("Timeout "+AutoTnt.status()+" placements="+placements);
            } catch(Throwable failure){failure.printStackTrace();System.out.println("AUTO_TNT_SMOKE_FAILED");done=true;mc.stop();}
        });
    }
}
