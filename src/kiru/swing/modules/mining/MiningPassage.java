package kiru.swing.modules.mining;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

public final class MiningPassage {
    public static SweepRoute.Heading alternative(Minecraft mc,SweepRoute.Heading heading){
        SweepRoute.Heading best=null;int bestScore=Integer.MAX_VALUE;
        for(int rotation:new int[]{1,3,2}){
            var candidate=SweepRoute.Heading.values()[(heading.ordinal()+rotation)%4];
            if(!MiningTerrain.traversable(MiningTerrain.support(mc,candidate.yaw)))continue;
            int score=rotation==2?4:0;
            if(mc.player.getX()*candidate.x+mc.player.getZ()*candidate.z>0)score++;
            for(int distance=1;distance<=3;distance++)for(int up=0;up<=1;up++){
                var pos=BlockPos.containing(mc.player.getX()+candidate.x*distance,mc.player.getY()+up,mc.player.getZ()+candidate.z*distance);
                if(!MiningTerrain.loaded(mc,pos)||Math.abs(pos.getX())>=9998||Math.abs(pos.getZ())>=9998){score=Integer.MAX_VALUE;break;}
                var state=mc.level.getBlockState(pos);
                if(!state.getFluidState().isEmpty()||!state.getCollisionShape(mc.level,pos).isEmpty()&&state.getDestroySpeed(mc.level,pos)<0){score=Integer.MAX_VALUE;break;}
                if(!state.getCollisionShape(mc.level,pos).isEmpty()&&score<Integer.MAX_VALUE)score+=2;
            }
            if(score<bestScore){bestScore=score;best=candidate;}
        }
        return best;
    }
    private MiningPassage(){}
}
