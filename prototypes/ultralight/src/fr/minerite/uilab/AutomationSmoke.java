package fr.minerite.uilab;
import fr.minerite.companion.api.CompanionApi;
import kiru.swing.modules.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.*;
public final class AutomationSmoke {
 private static boolean started,done;private static int ticks,age,phase,index;private static double beforeZ;private static long beforeMined;private static String settings;private static boolean oldPause;
 private static java.util.concurrent.CompletableFuture<Void> setup;
 private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
 private static void policies(Map<String,String> value)throws Exception{var f=RemoteModules.class.getDeclaredField("disabled");f.setAccessible(true);f.set(null,value);}
 private static void restore(Minecraft mc){AutoMining.stop();CameraLock.reset();if(settings!=null){ModuleSettings.data=new com.google.gson.Gson().fromJson(settings,ModuleSettings.Data.class);ModuleSettings.save();mc.options.pauseOnLostFocus=oldPause;}}
 private static Screen options(Minecraft mc){try{
  try{return OptionsScreen.class.getConstructor(Screen.class,net.minecraft.client.Options.class,boolean.class).newInstance(null,mc.options,false);}
  catch(NoSuchMethodException ignored){return OptionsScreen.class.getConstructor(Screen.class,net.minecraft.client.Options.class).newInstance(null,mc.options);}
 }catch(ReflectiveOperationException failure){throw new IllegalStateException(failure);}}
 private static Screen screen(Minecraft mc,int index){return switch(index){
  case 0,7->new InventoryScreen(mc.player);case 1->new ChatScreen("",false);case 2->new PauseScreen(true);
  case 3->options(mc);case 4->new HubScreen();case 5->new AutoMiningScreen();
  default->new Screen(Component.literal("Modal screen test")){@Override public boolean isPauseScreen(){return true;}};
 };}
 public static void initialize(CompanionApi api){
 try{var worker=RemoteModules.class.getDeclaredField("worker");worker.setAccessible(true);((java.util.concurrent.ScheduledExecutorService)worker.get(null)).shutdownNow();}catch(ReflectiveOperationException failure){throw new IllegalStateException(failure);}
net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(mc->{if(done||mc.gui.overlay()!=null)return;try{
  if(++ticks>2000)throw new AssertionError("Automation test timed out phase="+phase);
  if(!started){
   if(Boolean.getBoolean("companion.uilab.disposable"))ModuleSettings.data.setupVersion=1;
   if(!(mc.gui.screen() instanceof TitleScreen)){mc.gui.setScreen(new TitleScreen());return;}
   started=true;settings=new com.google.gson.Gson().toJson(ModuleSettings.data);oldPause=mc.options.pauseOnLostFocus;mc.options.pauseOnLostFocus=false;TestWorld.open(api);return;}
  TestWorld.tick(api);if(mc.level==null||mc.player==null)return;
  policies(Map.of());var focus=mc.getWindow().getClass().getDeclaredField("focused");focus.setAccessible(true);focus.setBoolean(mc.getWindow(),true);
  if(phase==0){
   if(mc.gui.screen() instanceof LevelLoadingScreen)return;
   mc.gui.setScreen(null);ModuleSettings.data.autoMiningEnabled=true;CameraLock.settings().enabled=false;
   var server=mc.getSingleplayerServer();var dimension=mc.level.dimension();
   setup=java.util.concurrent.CompletableFuture.runAsync(()->{
    var level=server.getLevel(dimension);
    for(int x=-3;x<=3;x++)for(int z=-2;z<=120;z++){level.setBlockAndUpdate(new BlockPos(x,63,z),Blocks.STONE.defaultBlockState());level.setBlockAndUpdate(new BlockPos(x,64,z),Blocks.STONE.defaultBlockState());for(int y=65;y<=68;y++)level.setBlockAndUpdate(new BlockPos(x,y,z),z>=3&&x>=-1&&x<=1&&y==66?Blocks.STONE.defaultBlockState():Blocks.AIR.defaultBlockState());}
    server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"gamemode creative @a");
    server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"item replace entity @a weapon.mainhand with minecraft:netherite_pickaxe");
    server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"tp @a 0.5 65 0.5 0 0");
   },server);phase=1;age=0;
  }else if(phase==1&&setup.isDone()&&++age>60&&mc.level.hasChunkAt(new BlockPos(0,65,48))&&mc.level.getBlockState(new BlockPos(0,64,0)).is(Blocks.STONE)&&Math.abs(mc.player.getX()-.5)<.1&&Math.abs(mc.player.getZ()-.5)<.1){
   setup.join();mc.gui.setScreen(null);KeyMapping.click(InputConstants.getKey("key.keyboard.j"));phase=2;age=0;
  }else if(phase==2&&++age>4){
   check(AutoMining.active(),"Automine did not start");openMenu(mc);
  }else if(phase==3&&++age>30){
   check(mc.gui.screen()!=null&&!mc.mouseHandler.isMouseGrabbed(),"Menu lost cursor or closed: "+index);
   if(index==7)check(mc.player.containerMenu!=mc.player.inventoryMenu,"Server container closed during mining");
   check(mc.player.getZ()>beforeZ+.15,"No movement with menu open: "+index+" "+AutoMining.status());
   long mined=kiru.swing.modules.mining.MiningFeedback.total()-beforeMined;
   check(mined>0,"No server-confirmed break with menu open: "+index);
   if(mc.gui.screen() instanceof ChatScreen chat){
    var field=(net.minecraft.client.gui.components.EditBox)chat.getFocused();
    check(field.getValue().equals("wasd j"),"Chat draft was changed by the route");
   }
   check(AutoMining.active(),"Opening GUI stopped automine: "+index);
   check(!AutoMining.input(mc.options.keyAttack,false),"Mining input leaked into GUI controls: "+index);
   check(!mc.isPaused(),"GUI still paused the world: "+index);
   check(!AutoMining.input(mc.options.keyUp,false),"Forward input leaked into GUI "+index);
   System.out.println("AUTOMINE_GUI_PASSED "+api.minecraftVersion()+" "+index+" "+mc.gui.screen().getClass().getSimpleName()+" blocks="+mined+" movement="+(mc.player.getZ()-beforeZ));
   beforeZ=mc.player.getZ();
   if(index==7)mc.player.closeContainer();else mc.gui.setScreen(null);phase=30;age=0;
  }else if(phase==30&&++age>14){
   check(AutoMining.active(),"Closing GUI stopped automine: "+index);
   check(mc.missTime==0,"Closing GUI left attack cooldown latched: "+index+" missTime="+mc.missTime);
   check(mc.player.getZ()>beforeZ+.1,"Tunnel did not resume after closing GUI "+index);
   System.out.println("AUTOMINE_GUI_CLOSE_MINING_PASSED "+api.minecraftVersion()+" "+index);
   if(++index<7){openMenu(mc);}
   else if(index==7){
    AutoMining.stop();var server=mc.getSingleplayerServer();
    setup=java.util.concurrent.CompletableFuture.runAsync(()->{
     server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"gamemode survival @a");
     server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"item replace entity @a weapon.mainhand with minecraft:netherite_pickaxe");
    },server);phase=40;age=0;
   }else{AutoMining.stop();check(!AutoMining.active(),"Stop failed");mc.gui.setScreen(null);phase=4;age=0;}
  }else if(phase==40&&setup.isDone()&&++age>12){
   setup.join();check(!mc.player.isCreative(),"Survival regression did not enter survival");
   KeyMapping.click(InputConstants.getKey("key.keyboard.j"));phase=2;age=0;
  }else if(phase==4&&++age>3){
   mc.player.setYRot(12);mc.player.setXRot(-15);CameraLock.settings().horizontal=true;CameraLock.settings().vertical=true;CameraLock.settings().useSaved=false;CameraLock.enabled(true);mc.player.turn(200,200);
   check(Math.abs(mc.player.getYRot()-12)<.001&&Math.abs(mc.player.getXRot()+15)<.001,"Camera did not lock both axes");
   check(!AutoMining.active(),"Camera lock started automine");
   CameraLock.settings().horizontal=false;float prior=mc.player.getYRot();mc.player.turn(100,100);check(mc.player.getYRot()!=prior&&Math.abs(mc.player.getXRot()+15)<.001,"Independent axis locks failed");
   mc.gui.setScreen(new CameraLockScreen());check(!mc.mouseHandler.isMouseGrabbed(),"Camera lock grabbed menu cursor");
   CameraLock.enabled(false);prior=mc.player.getXRot();mc.player.turn(0,20);check(mc.player.getXRot()!=prior,"Camera did not unlock");
   System.out.println("CAMERA_LOCK_INDEPENDENCE_AXES_CURSOR_PASSED "+api.minecraftVersion());
   mc.gui.setScreen(null);KeyMapping.click(InputConstants.getKey("key.keyboard.j"));phase=5;age=0;
  }else if(phase==5&&++age>3){
   check(AutoMining.active(),"Restart failed");ModuleSettings.data.autoMiningEnabled=false;AutoMining.tick();check(!AutoMining.active(),"Module disable did not stop automine");
   ModuleSettings.data.autoMiningEnabled=true;KeyMapping.click(InputConstants.getKey("key.keyboard.j"));phase=6;age=0;
  }else if(phase==6&&++age>3){
   check(AutoMining.active(),"Second restart failed");policies(Map.of("auto","Test disabled"));AutoMining.tick();check(!AutoMining.active(),"Remote disable did not stop automine");policies(Map.of());
   var position=mc.player.position();boolean flying=mc.player.getAbilities().flying;
   mc.player.getAbilities().flying=true;mc.player.setPos(2000000,65,2000000);
   check(!kiru.swing.modules.mining.MiningTerrain.loaded(mc,mc.player.blockPosition().south()),"Flight bypassed unloaded terrain guard");
   mc.player.setPos(position);mc.player.getAbilities().flying=flying;
   System.out.println("AUTOMATION_STOP_POLICY_PASSED "+api.minecraftVersion());System.out.println("MINING_UNLOADED_FLIGHT_GUARD_PASSED "+api.minecraftVersion());restore(mc);done=true;mc.stop();
  }
 }catch(Throwable failure){failure.printStackTrace();System.out.println("AUTOMATION_SMOKE_FAILED");restore(mc);done=true;mc.stop();}});}
 private static void openMenu(Minecraft mc){
  beforeZ=mc.player.getZ();beforeMined=kiru.swing.modules.mining.MiningFeedback.total();phase=3;age=0;
  if(index==7){
   var server=mc.getSingleplayerServer();
   server.execute(()->server.getPlayerList().getPlayers().getFirst().openMenu(new net.minecraft.world.SimpleMenuProvider(
    (id,inventory,player)->net.minecraft.world.inventory.ChestMenu.threeRows(id,inventory),Component.literal("Server shop"))));
  }else{
   mc.gui.setScreen(screen(mc,index));
   if(mc.gui.screen() instanceof ChatScreen chat){
    for(char c:"wasd j".toCharArray())chat.charTyped(new net.minecraft.client.input.CharacterEvent(c));
   }
  }
 }
 private AutomationSmoke(){}
}
