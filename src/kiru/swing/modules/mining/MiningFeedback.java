package kiru.swing.modules.mining;

import kiru.swing.modules.AutoMining;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import java.util.HashMap;
import java.util.LinkedHashMap;

public final class MiningFeedback {
    private static final LinkedHashMap<Long,Long> attempts=new LinkedHashMap<>();
    private static final HashMap<Long,Long> counted=new HashMap<>();
    private static Object world;
    private static BlockPos latest;
    private static long lastAttempt,total;
    public static void reset(){attempts.clear();counted.clear();world=null;latest=null;lastAttempt=0;total=0;}
    public static void attempt(BlockPos position){
        if(!AutoMining.optimising())return;
        var mc=Minecraft.getInstance();if(mc.level==null||mc.level.getBlockState(position).isAir())return;
        if(world!=mc.level){reset();world=mc.level;}
        var cut=AutoMining.activeCut();
        if(cut!=null)cut.attempt(position,mc.level.getGameTime());
        long now=System.nanoTime();latest=position.immutable();lastAttempt=now;attempts.put(position.asLong(),now);
        while(attempts.size()>128)attempts.remove(attempts.keySet().iterator().next());
    }
    public static void update(ClientLevel level,BlockPos position,BlockState replacement){
        if(!AutoMining.optimising()||world!=level||latest==null)return;
        long key=position.asLong(),now=System.nanoTime();
        var cut=AutoMining.activeCut();
        if(cut!=null&&(!replacement.isAir()||!level.getBlockState(position).isAir()||attempts.containsKey(key)))
            cut.update(position,replacement.isAir(),level.getGameTime());
        if(!replacement.isAir()){counted.remove(key);return;}
        if(now-lastAttempt>2_000_000_000L||Math.abs(position.getX()-latest.getX())>5||Math.abs(position.getY()-latest.getY())>5||Math.abs(position.getZ()-latest.getZ())>5)return;
        Long predicted=attempts.remove(key);
        if((!level.getBlockState(position).isAir()||predicted!=null&&now-predicted<2_000_000_000L)&&counted.putIfAbsent(key,now)==null)total++;
        if(counted.size()>8192)counted.entrySet().removeIf(entry->now-entry.getValue()>3_000_000_000L);
    }
    public static long total(){return total;}
    private MiningFeedback(){}
}
