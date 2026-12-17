package kiru.swing.modules;

import java.util.*;
import kiru.swing.modules.CrateKeys.Kind;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;

/** Targets are resolved from the real world every scan. Never click the label itself. */
final class CrateTargets {
    record Target(BlockPos block,UUID entity,Vec3 anchor) {
        static Target at(Entity e){return new Target(null,e.getUUID(),e.position());}
        static Target at(BlockPos b){return new Target(b.immutable(),null,Vec3.atCenterOf(b));}
        HitResult hit(Minecraft mc){
            var p=mc.player;
            Vec3 eye=p.getEyePosition();
            if(block!=null){
                if(!p.isWithinBlockInteractionRange(block,0))return null;
                var hit=trace(mc,anchor);
                return hit.getType()==HitResult.Type.BLOCK && hit.getBlockPos().equals(block)
                        && eye.distanceToSqr(hit.getLocation())<=Math.pow(p.blockInteractionRange(),2)?hit:null;
            }
            var e=mc.level.getEntity(entity);
            if(e==null || e.isRemoved() || !e.isPickable() || e.position().distanceToSqr(anchor)>.25
                    || !p.isWithinEntityInteractionRange(e,0))return null;
            var box=e.getBoundingBox();
            var point=box.clip(eye,box.getCenter()).orElse(box.getCenter());
            if(eye.distanceToSqr(point)>Math.pow(p.entityInteractionRange(),2))return null;
            var obstruction=trace(mc,point);
            if(obstruction.getType()!=HitResult.Type.MISS && eye.distanceToSqr(obstruction.getLocation())+.01<eye.distanceToSqr(point))return null;
            return new EntityHitResult(e,point);
        }
    }
    static BlockHitResult trace(Minecraft mc,Vec3 end){
        return mc.level.clip(new ClipContext(mc.player.getEyePosition(),end,ClipContext.Block.OUTLINE,ClipContext.Fluid.NONE,mc.player));
    }
    private static final LinkedHashMap<Target,Kind> bound=new LinkedHashMap<>();
    static void clear(){bound.clear();}
    static boolean bind(Minecraft mc,Kind kind){
        Target t=null;
        if(mc.hitResult instanceof EntityHitResult hit && !(hit.getEntity() instanceof net.minecraft.world.entity.player.Player))
            t=Target.at(hit.getEntity());
        if(mc.hitResult instanceof BlockHitResult hit && hit.getType()==HitResult.Type.BLOCK)t=Target.at(hit.getBlockPos());
        if(t==null || t.hit(mc)==null)return false;
        bound.put(t,kind);
        return true;
    }
    static Map<Kind,List<Target>> scan(Minecraft mc){
        var result=new EnumMap<Kind,List<Target>>(Kind.class);
        var level=mc.level;
        var p=mc.player;
        var near=level.getEntities(p,p.getBoundingBox().inflate(16),e->e instanceof Interaction
                ||e instanceof Display.TextDisplay||e instanceof ArmorStand);
        for(var label:near){
            String text=label instanceof Display.TextDisplay display?display.getText().getString():
                    label.hasCustomName()?label.getCustomName().getString():"";
            if(text.isBlank())continue;
            Kind kind=null;
            for(String line:text.split("\\R")){
                kind=CrateKeys.parse(line,false,PackGlyphs.entries());
                if(kind!=null)break;
            }
            if(kind==null)continue;
            var at=label.position();
            if(label instanceof Display.TextDisplay display && display.renderState()!=null){
                var offset=display.renderState().transformation().get(1f).translation();
                at=at.add(0,offset.y(),0);
            }
            var candidates=result.computeIfAbsent(kind,k->new ArrayList<>());
            for(var e:near){
                if(!(e instanceof Interaction || e instanceof ArmorStand && e!=label && !e.hasCustomName()) || !e.isPickable())continue;
                var d=at.subtract(e.position());
                if(d.horizontalDistanceSqr()<=.85 && d.y>=-.2 && d.y<=3.8) candidates.add(Target.at(e));
            }
            for(int i=0;i<4;i++){
                BlockPos pos=BlockPos.containing(at).below(i);
                var state=level.getBlockState(pos);
                if(state.is(Blocks.CHEST)||state.is(Blocks.ENDER_CHEST)||state.is(Blocks.TRAPPED_CHEST)
                        ||state.is(Blocks.BARREL)||state.is(Blocks.BARRIER)||state.is(Blocks.NOTE_BLOCK)){
                    candidates.add(Target.at(pos));
                    break;
                }
            }
        }
        bound.forEach((t,kind)->{
            for(var list:result.values())list.remove(t);
            result.computeIfAbsent(kind,k->new ArrayList<>()).addFirst(t);
        });
        return result;
    }
    private CrateTargets(){}
}
