package kiru.swing.modules.mining;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.phys.Vec3;
import kiru.swing.modules.mining.AdaptiveMiningController.Passage;
import kiru.swing.modules.mining.SweepRoute.Heading;

/** Follows block-aligned rows using only terrain the local player can observe. */
public final class AdaptiveMiningPilot {
    private final AdaptiveMiningController route=new AdaptiveMiningController();
    private final MiningProgress progress=new MiningProgress();
    private final PickaxeCut cut=new PickaxeCut();
    private record Tool(int slot,Object item,Object lore,Object name,Object enchantments,Object customData) {}
    private Tool tool;
    public PickaxeCut cut(){return cut;}
    private Vec3 last;
    private float health;
    private BlockPos destroyTarget;
    private int furthestStage;
    private boolean forward,mine,wasPaused;
    private String status="À l’arrêt";

    public void start(Minecraft mc) {
        route.start(mc.player.getYRot());
        tool=null;
        cut.reset(new MiningFootprint(1,1,1));
        last=mc.player.position();
        health=mc.player.getHealth();
        resetProgress(mc);
        forward=mine=wasPaused=false;
        status="Rangée 1 · Prêt";
    }
    public boolean forward(){return forward;}
    public boolean mine(){return mine;}
    public boolean maySprint(){return !route.shifting();}
    public String status(){return status;}
    public static boolean almostBroken(net.minecraft.world.item.ItemStack tool){
        return tool.isDamageableItem()&&tool.getMaxDamage()-tool.getDamageValue()<=2;
    }
    public boolean paused(Minecraft mc){return mc.gui.screen()!=null||mc.gui.overlay()!=null;}
    private void resetProgress(Minecraft mc){
        progress.reset(mc.player.getX(),mc.player.getZ(),MiningFeedback.total());
        destroyTarget=null;furthestStage=-1;
    }
    private boolean stopped(String reason){
        forward=mine=false;
        status=reason;
        return false;
    }
    public boolean tick(Minecraft mc,MiningAim aim,boolean wantsForward,boolean wantsMine){
        var player=mc.player;
        var pos=player.position();
        if(pos.distanceTo(last)>8)return stopped("Téléportation détectée");
        if(player.getHealth()<health-.01f)return stopped("Dégâts reçus : reprenez la main");
        double glideX=pos.x-last.x,glideZ=pos.z-last.z;
        last=pos;health=player.getHealth();
        if(wantsMine&&!player.getMainHandItem().is(ItemTags.PICKAXES))return stopped("Tenez une pioche pour miner");
        if(wantsMine&&almostBroken(player.getMainHandItem()))return stopped("Pioche presque cassée");
        if(paused(mc)){
            forward=mine=false;wasPaused=true;
            player.setSprinting(false);status="En pause pendant l’interface";
            return true;
        }
        if(wasPaused){aim.reset();resetProgress(mc);wasPaused=false;}
        var heading=route.heading();
        var size=aim.footprint(mc,null);
        var held=player.getMainHandItem();
        var key=new Tool(player.getInventory().getSelectedSlot(),held.getItem(),
            held.get(net.minecraft.core.component.DataComponents.LORE),held.get(net.minecraft.core.component.DataComponents.CUSTOM_NAME),
            held.get(net.minecraft.core.component.DataComponents.ENCHANTMENTS),held.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA));
        if(!key.equals(tool)){
            tool=key;
            cut.reset(size);
            cut.direction(route.shifting()?null:heading);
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
        double coast=route.shifting()?1.2:0;
        double lookAhead=Math.clamp(.55+speed*2,.65,8);
        boolean ready=!wantsForward||route.advance(pos.x+coast*glideX,pos.z+coast*glideZ,cut.left(),cut.right(),
            (dir,distance)->dir==heading&&stalled?Passage.EDGE:passage(mc,dir,distance==0?lookAhead:distance));
        if(!ready||heading!=route.heading()){
            if(mine||heading!=route.heading())mc.gameMode.stopDestroyBlock();
            forward=mine=false;player.setSprinting(false);
            if(heading!=route.heading()){
                aim.reset();resetProgress(mc);
                cut.direction(route.shifting()?null:route.heading());
            }
            status=ready?"Alignement sur la nouvelle direction":"En attente d’un passage accessible";
            return true;
        }
        // Once a downward cut is observed, aim high enough to preserve the floor.
        int clearance=Math.min(9,2*cut.below()+1);
        if(clearance>size.height())size=new MiningFootprint(size.width(),clearance,size.depth());
        aim.tick(mc,heading.yaw,size,30,true,true);
        forward=wantsForward&&aim.aligned();
        mine=wantsMine&&aim.canMineAlongRow(mc,size);
        if(!forward||route.shifting())player.setSprinting(false);
        status=route.shifting()?"Passage à la rangée suivante":wantsMine?"Rangée "+route.rowNumber()+" · Minage en ligne droite":"Marche automatique";
        return true;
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
            var ground=MiningTerrain.support(mc,heading.yaw,offset);
            if(ground==MiningTerrain.Support.UNLOADED)return Passage.UNLOADED;
            if(!MiningTerrain.traversable(ground))return Passage.EDGE;
            if(offset>=distance)return Passage.OPEN;
        }
    }
}
