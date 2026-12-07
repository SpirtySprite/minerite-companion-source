package fr.minerite.uilab;

import fr.minerite.companion.api.CompanionApi;
import kiru.swing.hud.*;
import kiru.swing.modules.ModuleSettings;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import java.nio.file.Path;

public final class BpsSmoke {
    private static boolean started,done;
    private static int ticks,age;
    private static String savedModules,savedHud;
    private static boolean savedWeb;
    private static BlockPos origin;
    private static void capture(CompanionApi api,String name){
        net.minecraft.client.Screenshot.takeScreenshot(api.client().gameRenderer.mainRenderTarget(),image->{try{image.writeToFile(Path.of(System.getProperty("companion.uilab.root"),"build","bps",name+"-"+api.minecraftVersion()+".png"));}catch(Exception e){throw new IllegalStateException(e);}finally{image.close();}});
    }
    private static void restore(){if(savedModules!=null)ModuleSettings.data=new com.google.gson.Gson().fromJson(savedModules,ModuleSettings.Data.class);if(savedHud!=null)HudLayout.settings=new com.google.gson.Gson().fromJson(savedHud,HudLayout.Settings.class);kiru.swing.ui.UiOptions.current.webHud=savedWeb;}
    public static void initialize(CompanionApi api){
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(mc->{
            if(done||mc.gui.overlay()!=null)return;
            try{
                if(++ticks>1800)throw new AssertionError("BPS startup timed out");
                if(!started){if(!(mc.gui.screen() instanceof TitleScreen))return;started=true;savedModules=new com.google.gson.Gson().toJson(ModuleSettings.data);savedHud=new com.google.gson.Gson().toJson(HudLayout.settings);savedWeb=kiru.swing.ui.UiOptions.current.webHud;TestWorld.open(api);}
                TestWorld.tick(api);if(mc.player==null||mc.level==null)return;age++;
                if(age==5){mc.options.pauseOnLostFocus=false;mc.gui.setScreen(null);kiru.swing.modules.AutoMining.stop();kiru.swing.modules.SmartMining.enabled(false);HudLayout.settings=new HudLayout.Settings();for(var w:HudLayout.Widget.values())HudLayout.panel(w).visible=w==HudLayout.Widget.BPS;HudLayout.settings.bps.positioned=true;HudLayout.settings.bps.x=.5;HudLayout.settings.bps.y=.25;origin=mc.player.blockPosition().offset(0,1,2);mc.getSingleplayerServer().execute(()->{var level=mc.getSingleplayerServer().getLevel(mc.level.dimension());var player=mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);player.getInventory().setItem(player.getInventory().getSelectedSlot(),new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_PICKAXE));for(int x=-1;x<=1;x++)for(int y=-1;y<=1;y++)level.setBlockAndUpdate(origin.offset(x,y,0),Blocks.STONE.defaultBlockState());});}
                if(age==30){mc.player.getInventory().setItem(mc.player.getInventory().getSelectedSlot(),new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_PICKAXE));System.out.println("BPS_DIRECT_BREAK "+mc.gameMode.startDestroyBlock(origin,Direction.UP)+" clientAir="+mc.level.getBlockState(origin).isAir());}
                if(age==35)mc.getSingleplayerServer().execute(()->{var level=mc.getSingleplayerServer().getLevel(mc.level.dimension());for(int x=-1;x<=1;x++)for(int y=-1;y<=1;y++)if(x!=0||y!=0)level.setBlockAndUpdate(origin.offset(x,y,0),Blocks.AIR.defaultBlockState());});
                if(age==60){if(MiningRateHud.blocks()!=9)throw new AssertionError("Actual server block changes: expected 9, got "+MiningRateHud.blocks());System.out.println("BPS_SERVER_COUNT_PASSED own predicted block and eight server area blocks");mc.getSingleplayerServer().execute(()->mc.getSingleplayerServer().getLevel(mc.level.dimension()).setBlockAndUpdate(origin,Blocks.STONE.defaultBlockState()));}
                if(age==75)mc.gameMode.startDestroyBlock(origin,Direction.UP);
                if(age==90){if(MiningRateHud.blocks()!=10)throw new AssertionError("Regenerated block was not recounted: "+MiningRateHud.blocks());kiru.swing.ui.UiOptions.current.webHud=false;}
                if(age==100){if(!HudLayout.bounds.containsKey(HudLayout.Widget.BPS))throw new AssertionError("Native BPS HUD absent");capture(api,"native");kiru.swing.ui.UiOptions.current.webHud=true;}
                if(age==130){if(!HudLayout.bounds.containsKey(HudLayout.Widget.BPS))throw new AssertionError("Web BPS HUD absent");capture(api,"web");mc.gui.setScreen(new UtilitySettingsScreen(HudLayout.Widget.BPS));}
                if(age==150){capture(api,"settings");mc.gui.setScreen(new HudEditor(HudLayout.Widget.BPS));}
                if(age==170)capture(api,"editor");
                if(age==180){restore();done=true;System.out.println("BPS_NATIVE_SMOKE_PASSED "+api.minecraftVersion()+" confirmed block count, regeneration, native/web HUD, settings and HUD editor");mc.stop();}
            }catch(Throwable failure){failure.printStackTrace();restore();done=true;System.out.println("BPS_NATIVE_SMOKE_FAILED");mc.stop();}
        });
    }
    private BpsSmoke(){}
}
