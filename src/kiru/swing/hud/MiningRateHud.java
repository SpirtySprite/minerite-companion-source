package kiru.swing.hud;

import kiru.swing.modules.RemoteModules;
import kiru.swing.stats.MiningRateTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

public final class MiningRateHud {
    private static final MiningRateTracker tracker=new MiningRateTracker();
    private static ClientLevel world;
    private static boolean available;
    private static long now(){return System.nanoTime()/1_000_000;}
    public static void tick(){
        var mc=Minecraft.getInstance();boolean next=mc.player!=null&&mc.level!=null&&HudLayout.settings.bps.visible&&RemoteModules.allowed("bps");
        if(world!=mc.level||available!=next){tracker.clear();world=mc.level;available=next;}
    }
    public static void attempt(BlockPos pos){
        tick();if(!available||world.getBlockState(pos).isAir())return;
        tracker.attempt(pos.asLong(),pos.getX(),pos.getY(),pos.getZ(),now());
    }
    public static void update(ClientLevel level,BlockPos pos,BlockState state){
        tick();if(!available||world!=level)return;
        tracker.changed(pos.asLong(),pos.getX(),pos.getY(),pos.getZ(),!level.getBlockState(pos).isAir(),state.isAir(),now());
    }
    public static double average(){tick();return tracker.average(now());}
    public static void applied(ClientLevel level,BlockPos pos){if(available&&world==level)tracker.applied(pos.asLong(),level.getBlockState(pos).isAir());}
    public static long blocks(){tick();return tracker.blocks(now());}
    private MiningRateHud(){}
}
