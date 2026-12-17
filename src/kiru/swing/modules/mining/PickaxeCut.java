package kiru.swing.modules.mining;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.HashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import kiru.swing.modules.mining.AdaptiveMiningController.Heading;

/** A short-lived group of server changes around a block the player actually struck. */
public final class PickaxeCut {
    private static final int WINDOW_TICKS = 12;
    private static final int MAX_RADIUS = 12;
    private static final class Swing {
        final BlockPos target;
        final HashSet<BlockPos> removed = new HashSet<>();
        final HashSet<BlockPos> connected = new HashSet<>();
        long tick;
        Swing(BlockPos target,long tick){this.target=target.immutable();this.tick=tick;}
    }

    private final ArrayDeque<Swing> swings = new ArrayDeque<>();
    private record Offset(int lateral,int vertical,int forward) {}
    private static final class Evidence {
        BlockPos first,second;
    }
    private final HashMap<Offset,Evidence> isolatedOffsets=new HashMap<>();
    private Heading heading;
    private int left,right,below,above,front,back;
    public void reset(MiningFootprint hint){
        // MiningAim offsets from -width/2 along the leftward axis.
        right=hint.width()/2;
        left=hint.width()-1-right;
        below=hint.height()/2;
        above=hint.height()-1-below;
        front=hint.depth()-1;
        back=0;
        isolatedOffsets.clear();
        direction(null);
    }
    public void direction(Heading next){
        swings.clear();
        heading=next;
    }
    public int left(){return left;}
    public int right(){return right;}
    public int below(){return below;}
    public int height(){return below+above+1;}
    public int depth(){return back+front+1;}
    public boolean awaitingArea(BlockPos hit,long tick){
        for(var swing:swings)if(tick-swing.tick<=WINDOW_TICKS&&swing.target.equals(hit))return true;
        return false;
    }
    public void attempt(BlockPos target,long tick){
        if(heading==null)return;
        expire(tick);
        var last=swings.peekLast();
        if(last!=null&&last.target.equals(target)){last.tick=tick;return;}
        if(swings.size()==4)swings.removeFirst();
        swings.addLast(new Swing(target,tick));
    }
    private Offset offset(BlockPos target,BlockPos cell){
        int dx=cell.getX()-target.getX(),dz=cell.getZ()-target.getZ();
        return new Offset(-dx*heading.z+dz*heading.x,cell.getY()-target.getY(),dx*heading.x+dz*heading.z);
    }
    private void include(Offset offset){
        left=Math.max(left,-offset.lateral);
        right=Math.max(right,offset.lateral);
        below=Math.max(below,-offset.vertical);
        above=Math.max(above,offset.vertical);
        front=Math.max(front,offset.forward);
        back=Math.max(back,-offset.forward);
    }
    private void recordIsolated(BlockPos target,BlockPos cell){
        var offset=offset(target,cell);
        if(offset.lateral>=-left&&offset.lateral<=right&&offset.vertical>=-below&&offset.vertical<=above&&offset.forward>=-back&&offset.forward<=front)return;
        var evidence=isolatedOffsets.computeIfAbsent(offset,ignored->new Evidence());
        if(evidence.first==null)evidence.first=target;
        else if(!target.equals(evidence.first)){
            if(evidence.second==null)evidence.second=target;
            else if(!target.equals(evidence.second))include(offset);
        }
    }
    private void expire(long tick){
        while(!swings.isEmpty()&&tick-swings.getFirst().tick>WINDOW_TICKS)swings.removeFirst();
    }
    public void update(BlockPos pos,boolean air,long tick){
        expire(tick);
        Swing nearest=null;
        int distance=Integer.MAX_VALUE;
        for(var swing:swings){
            if(!air){swing.removed.remove(pos);continue;}
            int d=swing.target.distManhattan(pos);
            if(d<=MAX_RADIUS&&d<=distance){nearest=swing;distance=d;}
        }
        if(nearest==null||nearest.removed.size()>=512||!nearest.removed.add(pos.immutable()))return;
        if(!nearest.removed.contains(nearest.target))return;
        // Disconnected cuts need the same offset at three distinct confirmed
        // targets. Neighbouring players can otherwise inflate the measured width.
        if(pos.equals(nearest.target)){
            for(var removed:nearest.removed)recordIsolated(nearest.target,removed);
        }else recordIsolated(nearest.target,pos);
        var pending=new ArrayDeque<BlockPos>();
        if(!pos.equals(nearest.target)){
            boolean touches=false;
            for(var face:Direction.values())if(nearest.connected.contains(pos.relative(face))){touches=true;break;}
            if(!touches)return;
        }
        pending.add(pos);
        nearest.connected.add(pos);
        while(!pending.isEmpty()){
            var cell=pending.removeFirst();
            include(offset(nearest.target,cell));
            for(var face:Direction.values()){
                var neighbor=cell.relative(face);
                if(nearest.removed.contains(neighbor)&&nearest.connected.add(neighbor))pending.add(neighbor);
            }
        }
    }
}
