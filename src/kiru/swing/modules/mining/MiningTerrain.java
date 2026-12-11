package kiru.swing.modules.mining;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

public final class MiningTerrain {
    public enum Support { READY, STEP_DOWN, MISSING, UNLOADED }
    public static boolean loaded(Minecraft mc,BlockPos pos){return mc.level.getChunkSource().getChunk(pos.getX()>>4,pos.getZ()>>4,net.minecraft.world.level.chunk.status.ChunkStatus.FULL,false)!=null;}
    public static Support support(Minecraft mc,float yaw){
        return support(mc,yaw,.9);
    }
    public static Support support(Minecraft mc,float yaw,double distance){
        double radians=Math.toRadians(yaw),feet=mc.player.getY();
        var ahead=BlockPos.containing(mc.player.getX()-Math.sin(radians)*distance,feet-.001,mc.player.getZ()+Math.cos(radians)*distance);
        if(!loaded(mc,ahead))return Support.UNLOADED;
        if(mc.player.getAbilities().flying)return Support.READY;
        for(int down=0;down<=2;down++){
            var pos=ahead.below(down);var state=mc.level.getBlockState(pos);
            if(!state.getFluidState().isEmpty())return Support.MISSING;
            var shape=state.getCollisionShape(mc.level,pos);
            if(shape.isEmpty())continue;
            double drop=feet-(pos.getY()+shape.max(net.minecraft.core.Direction.Axis.Y));
            if(drop<-.05)continue;
            return classify(drop);
        }
        return Support.MISSING;
    }
    public static Support path(Minecraft mc,float yaw,double speed){
        Support result=Support.READY;
        double distance=Math.clamp(speed*2+.9,.9,8);
        for(double step=.4;step<=distance+.001;step+=.4){
            Support support=support(mc,yaw,step);
            if(!traversable(support))return support;
            if(support==Support.STEP_DOWN)result=support;
        }
        return result;
    }
    public static Support classify(double drop){return drop<=.15?Support.READY:drop<=1.25?Support.STEP_DOWN:Support.MISSING;}
    public static boolean traversable(Support support){return support==Support.READY||support==Support.STEP_DOWN;}
    private MiningTerrain(){}
}
