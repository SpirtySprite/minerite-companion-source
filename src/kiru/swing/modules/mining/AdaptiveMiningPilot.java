package kiru.swing.modules.mining;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.phys.Vec3;

/** Local, loaded-world sensing for the independent automatic-mining module. */
public final class AdaptiveMiningPilot {
    private final AdaptiveMiningController controller=new AdaptiveMiningController();
    private final MiningProgress progress=new MiningProgress();
    private Vec3 last, recovery;
    private float health;
    private boolean forward,mine;
    private boolean wasPaused;
    private String status="À l’arrêt";
    public void start(Minecraft mc) {
        controller.start(mc.player.getYRot());last=recovery=mc.player.position();health=mc.player.getHealth();
        progress.reset(last.x,last.z,MiningFeedback.total());forward=mine=false;wasPaused=false;status="Analyse de la pioche et du terrain";
    }
    public boolean forward() { return forward; }
    public boolean mine() { return mine; }
    public String status() { return status; }
    public static boolean almostBroken(net.minecraft.world.item.ItemStack tool){
        return tool.isDamageableItem()&&tool.getMaxDamage()-tool.getDamageValue()<=2;
    }
    public boolean paused(Minecraft mc) { return mc.gui.screen()!=null||mc.gui.overlay()!=null; }
    public boolean tick(Minecraft mc,MiningAim aim,boolean wantsForward,boolean wantsMine) {
        var tool=mc.player.getMainHandItem();var pos=mc.player.position();boolean paused=paused(mc);
        boolean displaced=last!=null&&pos.distanceTo(last)>8;
        boolean damaged=mc.player.getHealth()<health-.01f;
        health=mc.player.getHealth();
        boolean senseTerrain=!paused&&!damaged&&!displaced&&(!wantsMine||tool.is(ItemTags.PICKAXES)&&!almostBroken(tool));
        if(paused){progress.reset(pos.x,pos.z,MiningFeedback.total());wasPaused=true;}
        var size=aim.footprint(mc,null);
        if(senseTerrain){
            if(wasPaused){aim.reset();progress.reset(pos.x,pos.z,MiningFeedback.total());wasPaused=false;}
            aim.tick(mc,controller.yaw(),size,30,true);
        }
        double speed=Math.hypot(mc.player.getDeltaMovement().x,mc.player.getDeltaMovement().z);
        boolean path=senseTerrain&&wantsForward&&safe(mc,controller.yaw(),speed,size);
        boolean blocked=senseTerrain&&wantsForward&&progress.blocked(pos.x,pos.z,forward||mine,mc.player.horizontalCollision,MiningFeedback.total(),controller.yaw());
        Float alternative=senseTerrain&&wantsForward&&(!path||blocked)?alternative(mc,controller.yaw(),speed,size):null;
        var decision=controller.tick(new AdaptiveMiningController.Observation(paused,tool.is(ItemTags.PICKAXES),
            almostBroken(tool),displaced,damaged,path,blocked,
            aim.aligned(),aim.hasTarget(),wantsForward,wantsMine,alternative,recovery==null?0:pos.distanceTo(recovery)));
        forward=decision.forward();mine=decision.mine();status=decision.reason();
        if(decision.turned()){aim.reset();recovery=pos;progress.reset(pos.x,pos.z,MiningFeedback.total());mc.gameMode.stopDestroyBlock();}
        if(!forward)mc.player.setSprinting(false);
        last=pos;
        return !decision.stop();
    }
    private static Float alternative(Minecraft mc,float heading,double speed,MiningFootprint size) {
        Float best=null;double score=Double.NEGATIVE_INFINITY;
        for(float offset:new float[]{90,-90,180}) {
            float yaw=MiningAim.wrap(heading+offset);if(!safe(mc,yaw,speed,size))continue;
            double radians=Math.toRadians(yaw);int blocks=0;boolean obstacle=false;
            for(int distance=1;distance<=Math.min(5,Math.ceil(mc.player.blockInteractionRange()));distance++)for(int up=0;up<2;up++) {
                var p=BlockPos.containing(mc.player.getX()-Math.sin(radians)*distance,mc.player.getY()+up,mc.player.getZ()+Math.cos(radians)*distance);
                if(!MiningTerrain.loaded(mc,p)){obstacle=true;break;}
                var state=mc.level.getBlockState(p);
                if(!state.getFluidState().isEmpty()||!state.getCollisionShape(mc.level,p).isEmpty()&&state.getDestroySpeed(mc.level,p)<0){obstacle=true;break;}
                if(!state.isAir())blocks++;
            }
            if(obstacle)continue;
            double value=blocks-(Math.abs(offset)>100?3:0);
            if(value>score){score=value;best=yaw;}
        }
        return best;
    }
    private static boolean safe(Minecraft mc,float yaw,double speed,MiningFootprint size) {
        double radians=Math.toRadians(yaw),distance=Math.max(2,speed*3+1),margin=size.width()/2.0+size.depth()+1;
        double x=mc.player.getX()-Math.sin(radians)*distance,z=mc.player.getZ()+Math.cos(radians)*distance;
        // The server mine limit and the actual world border both constrain local movement.
        var border=mc.level.getWorldBorder();
        if(x<Math.max(-10000,border.getMinX())+margin||x>Math.min(10000,border.getMaxX())-margin||
           z<Math.max(-10000,border.getMinZ())+margin||z>Math.min(10000,border.getMaxZ())-margin)return false;
        for(double step=.4;step<=distance;step+=.4)for(int up=0;up<2;up++){
            var p=BlockPos.containing(mc.player.getX()-Math.sin(radians)*step,mc.player.getY()+up,mc.player.getZ()+Math.cos(radians)*step);
            if(!MiningTerrain.loaded(mc,p))return false;
            var state=mc.level.getBlockState(p);
            if(!state.getFluidState().isEmpty()||!state.getCollisionShape(mc.level,p).isEmpty()&&state.getDestroySpeed(mc.level,p)<0)return false;
        }
        return MiningTerrain.traversable(MiningTerrain.path(mc,yaw,speed));
    }
}
