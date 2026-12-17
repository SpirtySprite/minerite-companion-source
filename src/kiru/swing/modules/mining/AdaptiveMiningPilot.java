package kiru.swing.modules.mining;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.phys.Vec3;
import kiru.swing.modules.mining.AdaptiveMiningController.Passage;
import kiru.swing.modules.mining.AdaptiveMiningController.Heading;
import kiru.swing.modules.mining.AdaptiveMiningController.Work;

/** Follows block-aligned rows using only terrain the local player can observe. */
public final class AdaptiveMiningPilot {
    private final AdaptiveMiningController route=new AdaptiveMiningController(this::survey);
    private final BlockPos.MutableBlockPos probeCell=new BlockPos.MutableBlockPos();
    private int retryTicks;
    private BlockPos waitingAt;
    private final MiningProgress progress=new MiningProgress();
    private final PickaxeCut cut=new PickaxeCut();
    private record Tool(int slot,Object item,Object lore,Object name,Object enchantments,Object customData) {}
    private Tool tool;
    private java.lang.ref.WeakReference<net.minecraft.client.multiplayer.ClientLevel> toolLevel=new java.lang.ref.WeakReference<>(null);
    private static Tool currentTool(net.minecraft.client.player.LocalPlayer player){
        var held=player.getMainHandItem();
        return new Tool(player.getInventory().getSelectedSlot(),held.getItem(),
            held.get(net.minecraft.core.component.DataComponents.LORE),held.get(net.minecraft.core.component.DataComponents.CUSTOM_NAME),
            held.get(net.minecraft.core.component.DataComponents.ENCHANTMENTS),held.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA));
    }
    public PickaxeCut cut(){return cut;}
    private Vec3 last,previousMotion;
    private net.minecraft.world.phys.Vec2 flightCorrection;
    public net.minecraft.world.phys.Vec2 flightCorrection(){return flightCorrection;}
    public boolean cruising(){return forward&&!centering&&!route.shifting();}
    private double entryCenter;
    private boolean centering;
    private int strafe,blockedCenterTicks;
    public int strafe(){return strafe;}
    private BlockPos destroyTarget;
    private int furthestStage;
    private boolean forward,mine,wasPaused;
    private String status="À l’arrêt";

    public void start(Minecraft mc) {
        var player=mc.player;
        var hit=player.pick(player.blockInteractionRange(),1,false);
        var laneBlock=player.blockPosition();
        float yaw=player.getYRot();
        if(hit instanceof net.minecraft.world.phys.BlockHitResult block&&hit.getType()==net.minecraft.world.phys.HitResult.Type.BLOCK){
            laneBlock=block.getBlockPos();
            var face=block.getDirection();
            if(face.getAxis().isHorizontal()){
                var inward=face.getOpposite();
                for(var axis:Heading.values())if(axis.x==inward.getStepX()&&axis.z==inward.getStepZ())yaw=axis.yaw;
            }
        }
        route.start(yaw);
        retryTicks=0;waitingAt=null;
        entryCenter=(route.heading().x==0?laneBlock.getX():laneBlock.getZ())+.5;
        centering=true;strafe=blockedCenterTicks=0;
        if(toolLevel.get()!=mc.level||!currentTool(player).equals(tool)){
            tool=null;
            cut.reset(new MiningFootprint(1,1,1));
            toolLevel=new java.lang.ref.WeakReference<>(mc.level);
        }
        cut.direction(route.heading());
        last=mc.player.position();previousMotion=player.getDeltaMovement();flightCorrection=null;
        player.setSprinting(false);
        resetProgress(mc);
        forward=mine=wasPaused=false;
        status="Rangée 1 · Prêt";
    }
    public boolean forward(){return forward;}
    public boolean mine(){return mine;}
    public String status(){return status;}
    public boolean paused(Minecraft mc){return mc.gui.overlay()!=null;}
    private void resetProgress(Minecraft mc){
        progress.reset(mc.player.getX(),mc.player.getZ(),MiningFeedback.total());
        destroyTarget=null;furthestStage=-1;
    }
    private boolean stopped(String reason){
        forward=mine=false;
        status=reason;
        return false;
    }
    public boolean tick(Minecraft mc,MiningAim aim){
        var player=mc.player;
        var pos=player.position();
        boolean flying=player.getAbilities().flying;
        var step=pos.subtract(last);
        double acceleration=player.getAbilities().getFlyingSpeed()*(player.isSprinting()?2:1);
        if(step.lengthSqr()>64){
            // A wall can shorten a valid flight step anywhere along its expected path.
            double fraction=Math.clamp(step.dot(previousMotion)/Math.max(.001,previousMotion.lengthSqr()),0,1);
            if(!flying||step.subtract(previousMotion.scale(fraction)).length()>2+acceleration)
                return stopped("Téléportation détectée");
        }
        previousMotion=player.getDeltaMovement();
        flightCorrection=null;
        double glideX=pos.x-last.x,glideZ=pos.z-last.z;
        last=pos;strafe=0;
        if(!player.getMainHandItem().is(ItemTags.PICKAXES))return stopped("Tenez une pioche pour miner");
        if(paused(mc)){
            forward=mine=false;wasPaused=true;
            player.setSprinting(false);status="En pause pendant le chargement";
            return true;
        }
        if(wasPaused){resetProgress(mc);wasPaused=false;}
        var heading=route.heading();
        var size=aim.footprint(player.getMainHandItem());
        var key=currentTool(player);
        if(!key.equals(tool)){
            tool=key;
            cut.reset(size);
            cut.direction(route.shifting()?null:heading);
        }
        if(centering){
            forward=mine=false;
            boolean aligned=orient(player,heading,0);
            if(!aligned&&!flying)return true;
            double across=heading.x==0?pos.x:pos.z;
            double velocity=heading.x==0?glideX:glideZ;
            double error=entryCenter-across;
            // Air drag leaves several ticks of lateral drift after input is released.
            if(!aligned||Math.abs(error)>(flying?.035:.08)||Math.abs(velocity)>(flying?.005:.035)){
                if(flying){
                    correctFlight(mc,heading.x==0?error:0,heading.x==0?0:error);
                    status="Centrage sur le bloc visé";
                    return true;
                }
                double remaining=error-velocity*1.2;
                if(Math.abs(remaining)>.06)strafe=(remaining*(heading.x-heading.z)>0)?1:-1;
                if(player.horizontalCollision&&strafe!=0&&Math.abs(velocity)<.005)blockedCenterTicks++;
                else blockedCenterTicks=0;
                if(blockedCenterTicks>=20)return stopped("Centrage bloqué : dégagez le passage latéral");
                status="Centrage sur le bloc visé";
                return true;
            }
            centering=false;
            resetProgress(mc);
        }
        // A server can restore a protected block after each predicted break. Replaying
        // the same crack stages there is not progress, but a very hard block still is.
        if(mc.gameMode.isDestroying()&&mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit){
            var cell=hit.getBlockPos();
            if(!cell.equals(destroyTarget)){destroyTarget=cell.immutable();furthestStage=-1;}
            int stage=mc.gameMode.getDestroyStage();
            if(stage>furthestStage){
                progress.reset(pos.x,pos.z,MiningFeedback.total());
                furthestStage=stage;
            }
        }
        boolean stalled=progress.blocked(pos.x,pos.z,forward||mine,player.horizontalCollision,MiningFeedback.total(),heading.yaw);
        double speed=Math.hypot(player.getDeltaMovement().x,player.getDeltaMovement().z);
        // Releasing forward on ordinary ground still carries the player about one tick's
        // travel. Brake before the lane centre so the body clears both adjacent columns.
        boolean wasShifting=route.shifting();
        double coast=wasShifting&&!flying?1.2:0;
        double lookAhead=flying?.65:Math.clamp(.55+speed*2,.65,8);
        if(retryTicks>0 && player.blockPosition().equals(waitingAt)){
            retryTicks--;
            if(flying)correctFlight(mc,0,0);
            return true;
        }
        retryTicks=0;
        boolean ready=route.advance(pos.x+coast*glideX,pos.z+coast*glideZ,cut.left(),cut.right(),
            (dir,distance)->dir==heading&&stalled&&player.horizontalCollision?Passage.EDGE:passage(mc,dir,distance==0?lookAhead:distance));
        if(!ready||heading!=route.heading()){
            if(mine||heading!=route.heading())mc.gameMode.stopDestroyBlock();
            forward=mine=false;player.setSprinting(false);
            if(flying){
                correctFlight(mc,0,0);
                if(wasShifting&&!route.shifting()){
                    centering=true;entryCenter=route.connectorCenter();
                }
            }
            if(heading!=route.heading()){
                resetProgress(mc);
                cut.direction(route.shifting()?null:route.heading());
            }
            if(!ready && !route.shifting()){
                retryTicks=9;waitingAt=player.blockPosition();
            }
            status=ready?"Alignement sur la nouvelle direction":route.exhausted()?
                "Galeries vides · Recherche d’une rangée à miner":"En attente d’un passage accessible";
            return true;
        }
        // An eye-level strike clears the whole face with a three-high tool.
        // Narrow tools only lower the view for an actual foot-level obstruction.
        float pitch=0;
        var feet=player.blockPosition();
        var front=BlockPos.containing(pos.x+.85*heading.x,pos.y,pos.z+.85*heading.z);
        if(cut.below()==0&&!front.equals(feet)&&mineable(mc,front)&&mc.level.getBlockState(front.above()).isAir()
            &&!cut.awaitingArea(front.above(),mc.level.getGameTime()))pitch=52;
        forward=orient(player,heading,pitch);
        if(flying&&route.shifting()){
            double error=route.connectorCenter()-(heading.x==0?pos.z:pos.x);
            correctFlight(mc,forward&&heading.x!=0?error:0,forward&&heading.z!=0?error:0);
        }
        var hit=player.pick(player.blockInteractionRange(),1,false);
        mine=forward&&hit instanceof net.minecraft.world.phys.BlockHitResult block&&hit.getType()==net.minecraft.world.phys.HitResult.Type.BLOCK
            &&block.getBlockPos().getY()>=feet.getY()&&mineable(mc,block.getBlockPos());
        status=route.shifting()?"Passage à la rangée suivante":"Rangée "+route.rowNumber()+" · Minage en ligne droite";
        return true;
    }
    /** Converts a target displacement into ordinary directional input during flight turns. */
    private void correctFlight(Minecraft mc,double errorX,double errorZ){
        var player=mc.player;
        var velocity=player.getDeltaMovement();
        double acceleration=Math.max(.001,player.getAbilities().getFlyingSpeed()*(player.isSprinting()?2:1));
        double maxStep=Math.min(1.5,Math.sqrt(acceleration*2*Math.hypot(errorX,errorZ)));
        double x=(Math.clamp(.4*errorX,-maxStep,maxStep)-velocity.x)/acceleration;
        double z=(Math.clamp(.4*errorZ,-maxStep,maxStep)-velocity.z)/acceleration;
        double yaw=Math.toRadians(player.getYRot());
        double norm=Math.max(1,Math.hypot(x,z));
        flightCorrection=new net.minecraft.world.phys.Vec2((float)((x*Math.cos(yaw)+z*Math.sin(yaw))/norm),
            (float)((z*Math.cos(yaw)-x*Math.sin(yaw))/norm));
    }
    // A pickaxe can clear several blocks beyond the block in reach. Look past
    // this cut before deciding that a corridor is already exhausted.
    private Work survey(Heading dir,int lane){
        var mc=Minecraft.getInstance();
        var p=mc.player;
        int x=dir.x==0?lane:p.getBlockX(),z=dir.z==0?lane:p.getBlockZ();
        int y=p.getBlockY(),limit=AdaptiveMiningController.horizon(p.blockInteractionRange(),cut.depth());
        var border=mc.level.getWorldBorder();
        for(int i=1;i<=limit;i++){
            x+=dir.x;z+=dir.z;
            probeCell.set(x,y,z);
            if(x< -10000 || x>=10000 || z< -10000 || z>=10000 || !border.isWithinBounds(probeCell))return Work.EMPTY;
            if((i==1 || (x>>4)!=((x-dir.x)>>4) || (z>>4)!=((z-dir.z)>>4)) && !MiningTerrain.loaded(mc,probeCell))return Work.UNKNOWN;
            boolean found=false;
            for(int up=0;up<2;up++){
                probeCell.setY(y+up);
                var state=mc.level.getBlockState(probeCell);
                if(state.isAir())continue;
                if(!state.getFluidState().isEmpty())return Work.EMPTY;
                if(state.getCollisionShape(mc.level,probeCell).isEmpty())continue;
                if(state.getDestroySpeed(mc.level,probeCell)<0)return Work.EMPTY;
                found=true;
            }
            if(found)return Work.BLOCK;
        }
        return Work.EMPTY;
    }
    private static boolean mineable(Minecraft mc,BlockPos block){
        var state=mc.level.getBlockState(block);
        return !state.isAir()&&state.getFluidState().isEmpty()&&state.getDestroySpeed(mc.level,block)>=0
            &&mc.level.getWorldBorder().isWithinBounds(block);
    }
    private static boolean orient(net.minecraft.client.player.LocalPlayer player,Heading heading,float pitch){
        float yaw=player.getYRot();
        float delta=MiningAim.wrap(heading.yaw-yaw);
        float next=yaw+Math.clamp(delta,-15f,15f);
        player.setYRot(next);
        player.yHeadRot=next;
        player.setXRot(player.getXRot()+Math.clamp(pitch-player.getXRot(),-12f,12f));
        return Math.abs(MiningAim.wrap(heading.yaw-next))<.1&&Math.abs(pitch-player.getXRot())<.1;
    }
    private static Passage passage(Minecraft mc,Heading heading,double distance){
        var p=mc.player;
        var border=mc.level.getWorldBorder();

        for(double step=.25;;step+=.25){
            double offset=Math.min(step,distance);
            double x=p.getX()+heading.x*offset,z=p.getZ()+heading.z*offset;
            double radius=p.getBbWidth()/2.;
            if(x-radius<Math.max(-10000,border.getMinX())||x+radius>Math.min(10000,border.getMaxX())||
               z-radius<Math.max(-10000,border.getMinZ())||z+radius>Math.min(10000,border.getMaxZ()))return Passage.EDGE;
            var feet=BlockPos.containing(x,p.getY(),z);
            if(!MiningTerrain.loaded(mc,feet))return Passage.UNLOADED;
            for(int up=0;up<2;up++){
                var cell=feet.above(up);
                var state=mc.level.getBlockState(cell);
                if(!state.getFluidState().isEmpty()||!state.getCollisionShape(mc.level,cell).isEmpty()&&state.getDestroySpeed(mc.level,cell)<0)return Passage.EDGE;
            }
            if(offset>=distance)return Passage.OPEN;
        }
    }
}
