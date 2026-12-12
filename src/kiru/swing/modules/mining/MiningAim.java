package kiru.swing.modules.mining;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import java.util.List;

public final class MiningAim {
    private BlockPos target;
    private final BpsOptimizer optimiser=new BpsOptimizer();
    private long observed;
    private boolean aligned;
    private boolean sweepSafe;
    private float lastYaw=Float.NaN;
    private net.minecraft.world.item.component.ItemLore cachedLore;
    private MiningFootprint cachedFootprint=new MiningFootprint(1,1,1);
    public void reset(){target=null;aligned=false;lastYaw=Float.NaN;observed=MiningFeedback.total();optimiser.reset(System.nanoTime());}
    public boolean aligned(){return aligned;}

    public boolean canMineAlongRow(Minecraft mc,MiningFootprint size){
        if(target==null||!aligned)return false;
        var hit=mc.player.pick(mc.player.blockInteractionRange(),1,false);
        if(!(hit instanceof net.minecraft.world.phys.BlockHitResult block)||hit.getType()!=HitResult.Type.BLOCK)return false;
        return usable(mc,block.getBlockPos(),size)&&inCorridor(mc,block.getBlockPos(),lastYaw)&&mc.level.getWorldBorder().isWithinBounds(block.getBlockPos());
    }
    public boolean sweepSafe(){return sweepSafe;}
    public boolean sprint(){return optimiser.sprint();}
    public double best(){return optimiser.best();}
    public MiningFootprint footprint(Minecraft mc,SmartMiningSettings settings){
        if(settings!=null&&settings.manualFootprint)return new MiningFootprint(settings.width,settings.height,settings.depth);
        return footprint(mc.player.getMainHandItem());
    }
    public MiningFootprint footprint(net.minecraft.world.item.ItemStack tool){
        var lore=tool.get(net.minecraft.core.component.DataComponents.LORE);
        if(lore!=cachedLore){cachedLore=lore;cachedFootprint=MiningFootprint.fromLore(lore==null?List.of():lore.lines().stream().map(line->line.getString()).toList());}
        return cachedFootprint;
    }
    public void tick(Minecraft mc,float routeYaw,MiningFootprint size,double turnSpeed,boolean optimise){
        tick(mc,routeYaw,size,turnSpeed,optimise,false);
    }
    public void tick(Minecraft mc,float routeYaw,MiningFootprint size,double turnSpeed,boolean optimise,boolean lockYaw){
        if(Float.isNaN(lastYaw)||Math.abs(wrap(routeYaw-lastYaw))>40)target=null;lastYaw=routeYaw;
        observe();
        if(target==null||!usable(mc,target,size)||!inCorridor(mc,target,routeYaw)||!visible(mc,target))target=select(mc,routeYaw,size);
        float yaw=routeYaw,pitch=0;
        if(target!=null){var delta=aimPoint(mc,target).subtract(mc.player.getEyePosition());yaw=(float)(Math.toDegrees(Math.atan2(delta.z,delta.x))-90);pitch=(float)-Math.toDegrees(Math.atan2(delta.y,Math.hypot(delta.x,delta.z)));}
        if(lockYaw)yaw=routeYaw;
        pitch=Math.clamp(pitch,-70,70);
        float current=mc.player.getYRot(),change=wrap(yaw-current);
        float next=current+(float)Math.clamp(change,-turnSpeed,turnSpeed);
        mc.player.setYRot(next);mc.player.setXRot(mc.player.getXRot()+(float)Math.clamp(pitch-mc.player.getXRot(),-turnSpeed,turnSpeed));
        mc.player.yHeadRot=next;
        aligned=Math.abs(wrap(yaw-next))<7&&Math.abs(pitch-mc.player.getXRot())<7;
        if(optimise)optimiser.tick(System.nanoTime(),(target!=null||MiningFeedback.recent()));
    }
    public void tickSweep(Minecraft mc,float yaw,MiningFootprint size,SmartMiningSettings settings){
        observe();target=null;
        float previous=mc.player.getYRot(),pitch=mc.player.getXRot();
        float next=previous+(float)Math.clamp(wrap(yaw-previous),-settings.turnSpeed,settings.turnSpeed);
        mc.player.setYRot(next);mc.player.setXRot(pitch+(float)Math.clamp(settings.sweepPitch-pitch,-settings.turnSpeed,settings.turnSpeed));mc.player.yHeadRot=next;
        aligned=Math.abs(wrap(yaw-next))<7&&Math.abs(settings.sweepPitch-mc.player.getXRot())<7;
        var hit=mc.player.pick(mc.player.blockInteractionRange(),1,false);
        sweepSafe=true;
        if(hit instanceof net.minecraft.world.phys.BlockHitResult block&&hit.getType()==HitResult.Type.BLOCK){
            target=block.getBlockPos().immutable();sweepSafe=usable(mc,target,size)&&!(target.getX()==mc.player.blockPosition().getX()&&target.getZ()==mc.player.blockPosition().getZ());
        }
        if(settings.optimiseBps)optimiser.tick(System.nanoTime(),target!=null&&sweepSafe||MiningFeedback.recent());
    }
    private void observe(){long total=MiningFeedback.total();for(long n=observed;n<total;n++)optimiser.confirmed();observed=total;}
    private BlockPos select(Minecraft mc,float yaw,MiningFootprint size){
        double radians=Math.toRadians(yaw),dx=-Math.sin(radians),dz=Math.cos(radians),reach=mc.player.blockInteractionRange();
        BlockPos best=null;int score=-1;
        for(int distance=1;distance<=Math.min(32,(int)Math.ceil(reach));distance++)for(int up=size.height()/2;up<=Math.max(2,size.height()/2+1);up++){
            var candidate=BlockPos.containing(mc.player.getX()+dx*distance,Math.floor(mc.player.getY())+up,mc.player.getZ()+dz*distance);
            if(!usable(mc,candidate,size)||!inCorridor(mc,candidate,yaw)||!visible(mc,candidate))continue;
            int fill=0;int rightX=(int)Math.round(dz),rightZ=(int)Math.round(-dx);
            for(int depth=0;depth<size.depth();depth++)for(int row=-size.height()/2;row<size.height()-size.height()/2;row++)for(int side=-size.width()/2;side<size.width()-size.width()/2;side++){
                var pos=candidate.offset((int)Math.round(dx*depth)+rightX*side,row,(int)Math.round(dz*depth)+rightZ*side);
                if(MiningTerrain.loaded(mc,pos)&&!mc.level.getBlockState(pos).isAir()&&mc.level.getBlockState(pos).getFluidState().isEmpty()&&mc.level.getBlockState(pos).getDestroySpeed(mc.level,pos)>=0)fill++;
            }
            int value=fill*10-distance;
            if(value>score){score=value;best=candidate;}
        }
        return best;
    }
    private boolean usable(Minecraft mc,BlockPos pos,MiningFootprint size){
        return Math.abs(pos.getX())+size.width()/2+size.depth()<10000&&Math.abs(pos.getZ())+size.width()/2+size.depth()<10000&&MiningTerrain.loaded(mc,pos)&&!mc.level.isOutsideBuildHeight(pos)&&!mc.level.getBlockState(pos).isAir()
                &&mc.level.getBlockState(pos).getFluidState().isEmpty()&&mc.level.getBlockState(pos).getDestroySpeed(mc.level,pos)>=0
                &&(mc.player.getAbilities().flying||pos.getY()-size.height()/2>=Math.floor(mc.player.getY()))
                &&mc.player.getEyePosition().distanceTo(aimPoint(mc,pos))<=mc.player.blockInteractionRange();
    }
    private static Vec3 aimPoint(Minecraft mc,BlockPos pos){return new Vec3(pos.getX()+.5,MiningCorridor.aimHeight(mc.player.getEyeY(),pos.getY()),pos.getZ()+.5);}
    private static boolean inCorridor(Minecraft mc,BlockPos pos,float yaw){return MiningCorridor.contains(mc.player.getX(),mc.player.getZ(),pos.getX()+.5,pos.getZ()+.5,yaw);}
    private boolean visible(Minecraft mc,BlockPos pos){
        var hit=mc.level.clip(new ClipContext(mc.player.getEyePosition(),aimPoint(mc,pos),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,mc.player));
        return hit.getType()==HitResult.Type.BLOCK&&hit.getBlockPos().equals(pos);
    }
    public static float wrap(float angle){return (float)(angle-360*Math.floor((angle+180)/360));}
    public static boolean groundAhead(Minecraft mc,float yaw){
        return MiningTerrain.traversable(MiningTerrain.support(mc,yaw));
    }
}
