package fr.minerite.uilab;

import fr.minerite.companion.api.CompanionApi;
import kiru.swing.modules.*;
import kiru.swing.modules.mining.MiningFeedback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public final class SmartMiningSmoke {
    private static boolean started,done;
    private static int age,phase;
    private static String settings;
    private static CompletableFuture<Void> setup;
    private static double progress;
    private static boolean sweptLeft,sweptRight,steeredLeft,steeredRight,interpolatedLook;
    private static long sweepBlocks;
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    private static void policy(Map<String,String> map)throws Exception{var field=RemoteModules.class.getDeclaredField("disabled");field.setAccessible(true);field.set(null,map);}
    private static void restore(){SmartMining.stop("Fin du test");AutoMining.stop();if(settings!=null){ModuleSettings.data=new com.google.gson.Gson().fromJson(settings,ModuleSettings.Data.class);ModuleSettings.save();}}
    public static void initialize(CompanionApi api){
        try{var worker=RemoteModules.class.getDeclaredField("worker");worker.setAccessible(true);((java.util.concurrent.ScheduledExecutorService)worker.get(null)).shutdownNow();}catch(Exception failure){throw new IllegalStateException(failure);}
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(mc->{if(done||mc.gui.overlay()!=null)return;try{
            if(++age>2400)throw new AssertionError("Smart mining timed out at phase "+phase+" state="+SmartMining.status()+" position="+(mc.player==null?"none":mc.player.position()));
            if(!started){if(!(mc.gui.screen() instanceof TitleScreen))return;started=true;settings=new com.google.gson.Gson().toJson(ModuleSettings.data);policy(Map.of());TestWorld.open(api);return;}
            TestWorld.tick(api);if(mc.player==null||mc.level==null)return;
            if((phase==10||phase==12)&&age==120)System.out.println("DOLPHIN_FIXTURE_WAIT phase="+phase+" position="+mc.player.position()+" target="+mc.level.getBlockState(new BlockPos(108,66,0)));
            if(phase==0){
                AutoMining.stop();SmartMining.stop("Préparation");CameraLock.settings().enabled=false;ModuleSettings.data.autoMiningEnabled=true;
                SmartMining.settings().dolphinSweep=false;
                SmartMining.settings().stripMining=false;
                mc.gui.setScreen(null);var server=mc.getSingleplayerServer();var dimension=mc.level.dimension();
                setup=CompletableFuture.runAsync(()->{
                    var level=server.getLevel(dimension);
                    for(int x=9940;x<=10001;x++)for(int z=-6;z<=12;z++){
                        level.setBlockAndUpdate(new BlockPos(x,64,z),Blocks.STONE.defaultBlockState());
                        for(int y=65;y<=68;y++)level.setBlockAndUpdate(new BlockPos(x,y,z),x<10000&&y<67&&z<9?Blocks.STONE.defaultBlockState():Blocks.AIR.defaultBlockState());
                    }
                    level.setBlockAndUpdate(new BlockPos(9990,65,0),Blocks.AIR.defaultBlockState());level.setBlockAndUpdate(new BlockPos(9990,66,0),Blocks.AIR.defaultBlockState());
                    level.setBlockAndUpdate(new BlockPos(9991,65,0),Blocks.DIAMOND_ORE.defaultBlockState());
                    level.setBlockAndUpdate(new BlockPos(9991,66,4),Blocks.DIAMOND_ORE.defaultBlockState());
                    server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"gamemode survival @a");
                    server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"attribute @p minecraft:block_interaction_range base set 4.5");
                    server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"attribute @p minecraft:movement_speed base set 0.1");
                    server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"item replace entity @a weapon.mainhand with minecraft:netherite_pickaxe");
                    server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"tp @a 9990.5 65 0.5 -90 0");
                },server);phase=1;age=0;
            }else if(phase==1&&setup.isDone()&&age>60&&mc.level.getBlockState(new BlockPos(9990,64,0)).is(Blocks.STONE)&&Math.abs(mc.player.getX()-9990.5)<.1){
                setup.join();SmartMining.settings().enabled=true;SmartMining.settings().manualFootprint=true;
                SmartMining.settings().width=1;SmartMining.settings().height=1;SmartMining.settings().depth=1;
                CameraLock.settings().enabled=true;CameraLock.settings().horizontal=true;CameraLock.settings().vertical=true;CameraLock.settings().useSaved=false;
                SmartMining.start();check(SmartMining.active(),"Smart mining did not start: "+SmartMining.status());phase=2;age=0;
            }else if(phase==2){
                check(SmartMining.active(),"Smart mining stopped before border turn: "+SmartMining.status()+" x="+mc.player.getX()+" z="+mc.player.getZ());
                check(Math.abs(mc.player.getX())<10000&&Math.abs(mc.player.getZ())<10000,"Crossed hard coordinate boundary");
                if(age>180){
                    check(SmartMining.turns()>=2,"Did not shift and reverse at the border");
                    check(mc.player.getX()<9991.5,"Did not return along the next row");
                    check(mc.level.getBlockState(new BlockPos(9991,65,0)).isAir(),"Ore directly in the route was not mined normally");
                    check(mc.level.getBlockState(new BlockPos(9991,66,4)).is(Blocks.DIAMOND_ORE),"Off-route ore was targeted");
                    check(MiningFeedback.total()>0,"No confirmed block feedback recorded");
                    System.out.println("SMART_MINING_BORDER_ROUTE_ORE_SCOPE_PASSED "+api.minecraftVersion()+" turns="+SmartMining.turns()+" blocks="+MiningFeedback.total());
                    progress=mc.player.getX();mc.gui.setScreen(new PauseScreen(true));phase=3;age=0;
                }
            }else if(phase==3&&age>30){
                check(SmartMining.active()&&!mc.isPaused(),"Menu stopped or paused smart mining");
                check(mc.player.getX()<progress-.05,"Mining did not progress behind the menu");mc.gui.setScreen(null);phase=4;age=0;
            }else if(phase==4&&age>15){
                check(SmartMining.active()&&mc.missTime==0,"Closing the menu latched the attack cooldown");
                policy(Map.of("auto","Test"));RemoteModules.enforce();check(!SmartMining.active(),"Legacy automation policy did not stop smart module");policy(Map.of());
                System.out.println("SMART_MINING_GUI_AND_REMOTE_STOP_PASSED "+api.minecraftVersion());
                SmartMining.start();check(SmartMining.active(),"Smart mining could not restart");
                ModuleSettings.data.smartMining.enabled=false;SmartMining.tick();check(!SmartMining.active(),"Module toggle failed to stop mining");
                SmartMining.start();SmartMining.input(mc.options.keyUp,true);check(!SmartMining.active(),"Manual movement did not stop the route");
                SmartMining.start();mc.player.setPos(mc.player.getX()-12,mc.player.getY(),mc.player.getZ());SmartMining.tick();check(!SmartMining.active(),"Teleportation did not stop the route");
                ModuleSettings.data.autoMiningEnabled=true;ModuleSettings.data.autoMining.mine=true;ModuleSettings.data.autoMining.forward=true;ModuleSettings.data.autoMining.applyAngles=false;ModuleSettings.data.autoMining.optimiseBps=true;
                net.minecraft.client.KeyMapping.click(com.mojang.blaze3d.platform.InputConstants.getKey("key.keyboard.j"));
                var focus=mc.getWindow().getClass().getDeclaredField("focused");focus.setAccessible(true);focus.setBoolean(mc.getWindow(),true);
                phase=5;age=0;
            }else if(phase==5&&age>8){
                check(AutoMining.active()&&AutoMining.optimising()&&!SmartMining.active(),"Simple BPS mode did not start independently");
                mc.gui.setScreen(new PauseScreen(true));phase=6;age=0;
            }else if(phase==6&&age>30){
                check(AutoMining.active()&&!mc.isPaused(),"Simple BPS mode stopped in a menu");
                mc.gui.setScreen(null);phase=7;age=0;
            }else if(phase==7&&age>15){
                check(AutoMining.active()&&mc.missTime==0,"Simple BPS mode failed after closing menu");
                SmartMining.start();check(SmartMining.active()&&!AutoMining.active(),"Starting smart mining did not stop simple mining");
                mc.player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,net.minecraft.world.item.ItemStack.EMPTY);SmartMining.tick();check(!SmartMining.active(),"Removing the pickaxe did not stop smart mining");
                System.out.println("SMART_MINING_SIMPLE_BPS_EXCLUSION_AND_SAFETY_PASSED "+api.minecraftVersion());
                CameraLock.settings().enabled=false;
                var server=mc.getSingleplayerServer();var dimension=mc.level.dimension();
                setup=CompletableFuture.runAsync(()->{
                    var level=server.getLevel(dimension);
                    for(int x=30;x<=65;x++)for(int z=-4;z<=16;z++){
                        for(int y=62;y<=69;y++)level.setBlockAndUpdate(new BlockPos(x,y,z),y<64||y==64&&x<44?Blocks.STONE.defaultBlockState():Blocks.AIR.defaultBlockState());
                    }
                    for(int y=64;y<=68;y++)level.setBlockAndUpdate(new BlockPos(48,y,4),Blocks.BEDROCK.defaultBlockState());
                    server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"item replace entity @a weapon.mainhand with minecraft:netherite_pickaxe");
                    server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"tp @a 40.5 65 4.5 -90 0");
                },server);phase=8;age=0;
            }else if(phase==8&&setup.isDone()&&age>60&&mc.level.getBlockState(new BlockPos(48,65,4)).is(Blocks.BEDROCK)){
                setup.join();SmartMining.settings().width=3;SmartMining.settings().height=3;SmartMining.settings().depth=1;
                SmartMining.start();check(SmartMining.active(),"Obstacle test failed to start");phase=9;age=0;
            }else if(phase==9){
                check(SmartMining.active(),"Ledge or obstruction stopped the route: "+SmartMining.status()+" position="+mc.player.position());
                check(Math.abs(mc.player.getXRot())<=70,"Aiming became vertical during descent");
                if(SmartMining.turns()>=2&&mc.player.getZ()<2.5&&mc.player.getX()<47){
                    check(mc.player.getY()<64.1,"Did not walk down the one-block ledge");
                    System.out.println("SMART_MINING_LEDGE_PITCH_AND_OBSTACLE_RECOVERY_PASSED "+api.minecraftVersion());
                    SmartMining.stop("Test dolphin");net.minecraft.client.KeyMapping.releaseAll();mc.player.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);var server=mc.getSingleplayerServer();var dimension=mc.level.dimension();
                    setup=CompletableFuture.runAsync(()->{
                        var level=server.getLevel(dimension);
                        for(int x=90;x<=150;x++)for(int z=-20;z<=20;z++)for(int y=64;y<=68;y++)level.setBlockAndUpdate(new BlockPos(x,y,z),y==64||y==66&&x>=108&&x<=145&&Math.abs(z)<=15?Blocks.STONE.defaultBlockState():Blocks.AIR.defaultBlockState());
                        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"gamemode creative @a");
                        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"attribute @p minecraft:block_interaction_range base set 11");
                        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"attribute @p minecraft:movement_speed base set 0.4");
                        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"tp @a 100.5 65 0.5 -90 0");
                    },server);phase=10;age=0;
                }else check(age<=200,"Did not change direction and escape the bedrock pillar: "+mc.player.position());
            }else if(phase==10&&setup.isDone()&&age>60&&mc.level.getBlockState(new BlockPos(108,66,0)).is(Blocks.STONE)&&Math.abs(mc.player.getX()-100.5)<2){
                setup.join();check(mc.player.blockInteractionRange()>=11,"Server-granted reach was not received");mc.player.getAbilities().flying=false;
                SmartMining.settings().dolphinSweep=true;SmartMining.settings().sweepAngle=40;SmartMining.settings().sweepSeconds=1.2;SmartMining.settings().sweepPitch=0;
                SmartMining.start();check(SmartMining.active(),"Dolphin mode did not start");sweepBlocks=MiningFeedback.total();phase=11;age=0;
            }else if(phase==11){
                check(SmartMining.active(),"Dolphin mode stopped: "+SmartMining.status());
                float offset=kiru.swing.modules.mining.MiningAim.wrap(mc.player.getYRot()+90);
                sweptLeft|=offset<-30;sweptRight|=offset>30;steeredLeft|=SmartMining.input(mc.options.keyLeft,false);steeredRight|=SmartMining.input(mc.options.keyRight,false);
                interpolatedLook|=Math.abs(kiru.swing.modules.mining.MiningAim.wrap(mc.player.getViewYRot(.5f)-mc.player.getYRot()))>.1;
                check(Math.abs(mc.player.getXRot())<.1,"Dolphin mode tilted toward the floor");
                if(age==30){check(!mc.level.getBlockState(new BlockPos(108,66,0)).is(Blocks.STONE)||MiningFeedback.total()>sweepBlocks,"No long-reach block was mined");mc.gui.setScreen(new PauseScreen(true));}
                if(age==60){check(!mc.isPaused(),"Dolphin mode paused in menu");mc.gui.setScreen(null);}
                if(age>150){
                    check(sweptLeft&&sweptRight&&steeredLeft&&steeredRight,"Sweep or compensating movement was missing");
                    check(interpolatedLook,"Sweep camera lost render interpolation");
                    check(mc.player.getX()>102.5,"Dolphin movement made no forward progress: "+mc.player.position());
                    check(MiningFeedback.total()>sweepBlocks+5,"Dolphin mode did not sustain mining");
                    check(mc.missTime==0,"Dolphin menu close latched attack cooldown");
                    System.out.println("DOLPHIN_MINING_SWEEP_STRAFE_11_REACH_FAST_MOVEMENT_GUI_PASSED "+api.minecraftVersion()+" blocks="+MiningFeedback.total()+" x="+mc.player.getX());
                    SmartMining.stop("Test du vide");var server=mc.getSingleplayerServer();var dimension=mc.level.dimension();
                    setup=CompletableFuture.runAsync(()->{
                        var level=server.getLevel(dimension);
                        for(int x=155;x<=180;x++)for(int z=-12;z<=12;z++)for(int y=60;y<=68;y++)level.setBlockAndUpdate(new BlockPos(x,y,z),y==64&&x<170?Blocks.STONE.defaultBlockState():Blocks.AIR.defaultBlockState());
                        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"gamemode survival @a");
                        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"tp @a 167.5 65 0.5 -90 0");
                    },server);phase=12;age=0;
                }
            }else if(phase==12&&setup.isDone()&&age>60&&mc.level.getBlockState(new BlockPos(167,64,0)).is(Blocks.STONE)&&Math.abs(mc.player.getX()-167.5)<2){
                setup.join();SmartMining.start();check(SmartMining.active(),"Void recovery did not start");phase=13;age=0;
            }else if(phase==13){
                check(SmartMining.active(),"Void recovery stopped despite clear side passages: "+SmartMining.status());
                check(mc.player.getX()<169.75&&mc.player.getY()>64.9,"Fast movement crossed the void: "+mc.player.position());
                if(SmartMining.turns()>0&&age>30){
                    System.out.println("DOLPHIN_MINING_FAST_VOID_AVOIDANCE_PASSED "+api.minecraftVersion());SmartMining.stop("Test sans issue");
                    var server=mc.getSingleplayerServer();var dimension=mc.level.dimension();
                    setup=CompletableFuture.runAsync(()->{
                        var level=server.getLevel(dimension);
                        for(int x=198;x<=202;x++)for(int z=-2;z<=2;z++)for(int y=64;y<=68;y++)level.setBlockAndUpdate(new BlockPos(x,y,z),y==64?Blocks.STONE.defaultBlockState():x==200&&z==0?Blocks.AIR.defaultBlockState():Blocks.BEDROCK.defaultBlockState());
                        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"tp @a 200.5 65 0.5 -90 0");
                    },server);phase=14;age=0;
                }else check(age<120,"Void avoidance never chose another direction");
            }else if(phase==14&&setup.isDone()&&age>60&&mc.level.getBlockState(new BlockPos(201,65,0)).is(Blocks.BEDROCK)){
                setup.join();SmartMining.start();check(SmartMining.active(),"Enclosed test did not start");phase=15;age=0;
            }else if(phase==15){
                if(!SmartMining.active()){
                    check(SmartMining.status().contains("Aucun passage"),"Enclosed recovery stopped for the wrong reason: "+SmartMining.status());
                    System.out.println("DOLPHIN_MINING_ENCLOSED_SPACE_BOUNDED_STOP_PASSED "+api.minecraftVersion());restore();done=true;mc.stop();
                }else check(age<140,"Enclosed space caused an endless recovery loop");
            }
        }catch(Throwable failure){failure.printStackTrace();System.out.println("SMART_MINING_SMOKE_FAILED");restore();done=true;mc.stop();}});
    }
    private SmartMiningSmoke(){}
}
