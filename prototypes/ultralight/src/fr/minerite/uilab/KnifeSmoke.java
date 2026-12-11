package fr.minerite.uilab;

import fr.minerite.companion.api.CompanionApi;
import kiru.swing.modules.ModuleSettings;
import kiru.swing.weapons.ButterflyKnife;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import java.nio.file.Path;

public final class KnifeSmoke {
    private static boolean started,done;
    private static int ticks,age;
    private static String saved;
    private static String savedHud;
    private static void capture(CompanionApi api,String name){
        net.minecraft.client.Screenshot.takeScreenshot(api.client().gameRenderer.mainRenderTarget(),image->{
            try{image.writeToFile(Path.of(System.getProperty("companion.uilab.root"),"build","knife",name+"-"+api.minecraftVersion()+".png"));}
            catch(Exception failure){throw new IllegalStateException(failure);}finally{image.close();}
        });
    }
    public static void initialize(CompanionApi api){
        ClientTickEvents.END_CLIENT_TICK.register(mc->{
            if(done||mc.gui.overlay()!=null)return;
            try{
                if(++ticks>1600)throw new AssertionError("Knife smoke timed out");
                if(!started){if(!(mc.gui.screen() instanceof TitleScreen))return;started=true;saved=new com.google.gson.Gson().toJson(ModuleSettings.data);savedHud=new com.google.gson.Gson().toJson(kiru.swing.hud.HudLayout.settings);TestWorld.open(api);}
                TestWorld.tick(api);if(mc.level==null||mc.player==null)return;
                age++;
                if(age==5){
                    mc.options.pauseOnLostFocus=false;
                    var server=mc.getSingleplayerServer();server.execute(()->{
                        var player=server.getPlayerList().getPlayers().getFirst();
                        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"time set noon");
                        player.teleportTo(0,72,0);
                        var inventory=player.getInventory();inventory.setItem(0,new ItemStack(Items.NETHERITE_PICKAXE));inventory.setSelectedSlot(0);
                        for(int x=-8;x<=8;x++)for(int z=-8;z<=8;z++){
                            server.overworld().setBlock(new net.minecraft.core.BlockPos(x,71,z),net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(),3);
                            for(int y=72;y<78;y++)server.overworld().setBlock(new net.minecraft.core.BlockPos(x,y,z),net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),3);
                        }
                    });
                    kiru.swing.hud.HudLayout.settings.session.visible=false;kiru.swing.hud.HudLayout.settings.bps.visible=false;kiru.swing.hud.HudLayout.settings.coordinates.visible=false;kiru.swing.hud.HudLayout.settings.fps.visible=false;
                    kiru.swing.modules.AutoMining.stop();kiru.swing.modules.SmartMining.enabled(false);
                    ModuleSettings.selectModel(ButterflyKnife.ID);ModuleSettings.data.appearance.enabled=true;ModuleSettings.data.appearance.authoredAnimation=true;
                    mc.player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(Items.NETHERITE_PICKAXE));
                    mc.player.setXRot(0);mc.player.setYRot(0);
                    mc.options.setCameraType(CameraType.FIRST_PERSON);mc.gui.setScreen(null);
                    for(var context:ItemDisplayContext.values()){
                        var state=new ItemStackRenderState();
                        var stack=new ItemStack(Items.NETHERITE_PICKAXE);
                        stack.set(net.minecraft.core.component.DataComponents.ITEM_MODEL,net.minecraft.resources.Identifier.parse(ButterflyKnife.ID));
                        mc.getItemModelResolver().updateForLiving(state,stack,context,mc.player);
                        if(state.isEmpty())throw new AssertionError("Empty knife in "+context);
                    }
                }
                if(age==42)capture(api,"first-person");
                if(age==48)ButterflyKnife.play("fan");
                if(age==67)capture(api,"fan");
                if(age==105){mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);mc.player.setXRot(-8);}
                if(age==118)capture(api,"third-person");
                if(age==125){mc.gui.setScreen(new InventoryScreen(mc.player));}
                if(age==137)capture(api,"inventory");
                if(age==143){mc.gui.setScreen(null);mc.options.setCameraType(CameraType.FIRST_PERSON);ButterflyKnife.fold();}
                if(age==180)capture(api,"closed");
                if(age==185){
                    kiru.swing.hud.HudLayout.settings=new com.google.gson.Gson().fromJson(savedHud,kiru.swing.hud.HudLayout.Settings.class);
                    ModuleSettings.data=new com.google.gson.Gson().fromJson(saved,ModuleSettings.Data.class);ModuleSettings.save();
                    System.out.println("KNIFE_NATIVE_SMOKE_PASSED "+api.minecraftVersion()+" all display contexts, first person, fan, third person, inventory and folding");done=true;mc.stop();
                }
            }catch(Throwable failure){failure.printStackTrace();System.out.println("KNIFE_NATIVE_SMOKE_FAILED");if(saved!=null){ModuleSettings.data=new com.google.gson.Gson().fromJson(saved,ModuleSettings.Data.class);ModuleSettings.save();}done=true;mc.stop();}
        });
    }
    private KnifeSmoke(){}
}
