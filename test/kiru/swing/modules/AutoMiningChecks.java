package kiru.swing.modules;

import kiru.swing.modules.mining.*;
import java.util.List;

public final class AutoMiningChecks {
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    public static void main(String[] args){
        adaptiveDecisions();
        clearedTunnels();
        check(MiningFootprint.fromLore(List.of("Zone de minage : 5 × 3 × 2")).equals(new MiningFootprint(5,3,2)),"Explicit tool dimensions not detected");
        check(MiningFootprint.fromLore(List.of("Minage : 99 x 3 x 2")).equals(new MiningFootprint(1,1,1)),"Invalid footprint accepted");
        check(MiningFootprint.fromLore(List.of("Texture 5 x 3 x 2")).equals(new MiningFootprint(1,1,1)),"Unrelated dimensions treated as mining area");
        check(MiningFootprint.fromLore(List.of("§aMinage II")).equals(new MiningFootprint(3,3,2)),"Roman Minage II not recognized");
        check(MiningFootprint.fromLore(List.of("✦ Minage : 1")).equals(new MiningFootprint(3,1,1)),"Minage I not recognized");
        check(MiningFootprint.fromLore(List.of("Minage III")).equals(new MiningFootprint(1,1,1)),"Unconfirmed Minage III guessed");
        check(MiningFootprint.fromLore(List.of("Minage 20")).width()==1,"Unsupported tool tier guessed");
        var progress=new MiningProgress();progress.reset(0,0,0);boolean blocked=false;
        for(int tick=1;tick<=40;tick++)blocked=progress.blocked(.001,0,true,true,0);
        check(blocked,"Collision without movement never triggered recovery");
        progress.reset(0,0,0);for(int tick=1;tick<=100;tick++)blocked=progress.blocked(0,.001,true,true,tick);
        check(blocked,"Nearby breaks masked a permanent movement obstruction");
        progress.reset(0,0,0);for(int tick=1;tick<=100;tick++)blocked=progress.blocked(0,Math.sin(tick*.2)*.3,true,true,tick,-90);
        check(blocked,"Sideways oscillation hid a blocked forward route");
        progress.reset(0,0,0);for(int tick=1;tick<=200;tick++)check(!progress.blocked(tick*.03,0,true,false,0),"Slow genuine movement counted as stuck");
        System.out.println("AUTOMINE_PROGRESS_PASSED tool dimensions, collisions and sideways motion");
    }

    private static void clearedTunnels(){
        var open=AdaptiveMiningController.Passage.OPEN;
        var edge=AdaptiveMiningController.Passage.EDGE;
        var empty=AdaptiveMiningController.Work.EMPTY;
        var block=AdaptiveMiningController.Work.BLOCK;
        var unknown=AdaptiveMiningController.Work.UNKNOWN;
        check(AdaptiveMiningController.horizon(4.5,1)==12 && AdaptiveMiningController.horizon(13,5)==20,
            "Probe must cover the pickaxe cut");
        for(var dir:AdaptiveMiningController.Heading.values()){
            for(int width:new int[]{0,1,2}){
                int stride=3+width*2;
                int from=-23;
                int target=from+stride*2;
                var route=new AdaptiveMiningController((h,lane)->lane==target && h==dir.opposite()?block:empty);
                route.start(dir.yaw);
                check(route.advance(-22.5,-22.5,width,width,(h,d)->open) && route.shifting(),"Did not leave empty row");
                check(route.connectorCenter()==target+.5,"Selected an already empty lane");
                double x=dir.x==0?target+.5:-22.5,z=dir.z==0?target+.5:-22.5;
                check(route.advance(x,z,width,width,(h,d)->open) && !route.shifting() && route.heading()==dir.opposite(),"Failed to reach fresh lane");
                check(route.advance(x,z,width,width,(h,d)->open) && !route.shifting(),"Fresh tunnel abandoned");
            }
            boolean[] respawn={false};
            var route=new AdaptiveMiningController((h,lane)->respawn[0]&&h==dir.opposite()?block:empty);
            route.start(dir.yaw);
            for(int tick=0;tick<200;tick++){
                check(!route.advance(.5,.5,1,1,(h,d)->d>0?edge:open) && route.exhausted() && route.rowNumber()==1,"Reversed into an empty corridor");
            }
            respawn[0]=true;
            check(route.advance(.5,.5,1,1,(h,d)->d>0?edge:open)&&route.heading()==dir.opposite(),"Ignored regenerated corridor");
            var missing=new AdaptiveMiningController((h,lane)->unknown);
            missing.start(dir.yaw);
            check(!missing.advance(.5,.5,0,0,(h,d)->open)&&!missing.exhausted(),"Unloaded lane classified as empty");
            var forward=new AdaptiveMiningController((h,lane)->lane!=0&&h==dir?block:empty);
            forward.start(dir.yaw);
            check(forward.advance(.5,.5,1,1,(h,d)->open)&&forward.shifting(),"Missed forward work beside a cleared lane");
            double goal=forward.connectorCenter();
            check(forward.advance(dir.x==0?goal:.5,dir.z==0?goal:.5,1,1,(h,d)->open)&&forward.heading()==dir,"Turned back into empty side of lane");
        }
        System.out.println("AUTOMINE_EMPTY_PASSED all directions, skipped lanes, empty reversal, unloaded, respawn");
    }

    private static void adaptiveDecisions(){
        var open=AdaptiveMiningController.Passage.OPEN;
        var edge=AdaptiveMiningController.Passage.EDGE;
        var unknown=AdaptiveMiningController.Passage.UNLOADED;
        for(var first:AdaptiveMiningController.Heading.values())for(int[] cut:new int[][]{{0,0},{1,1},{2,2},{0,2}}){
            var route=new AdaptiveMiningController((direction,lane)->AdaptiveMiningController.Work.BLOCK);
            route.start(first.yaw+17);
            var mined=new java.util.TreeMap<Integer,int[]>();
            int x=0,z=0;
            for(int step=0;step<11000;step++){
                final int px=x,pz=z;
                var before=route.heading();
                check(route.advance(x+.5,z+.5,cut[0],cut[1],(h,d)->{
                    int distance=Math.max(1,(int)Math.round(d));
                    return Math.abs(px+h.x*distance)<=12&&Math.abs(pz+h.z*distance)<=12?open:edge;
                }),"Stopped inside a rectangular mine");
                var h=route.heading();
                if(before!=h)continue;
                x+=h.x;z+=h.z;
                check(Math.abs(x)<=12&&Math.abs(z)<=12,"Row escaped mine");
                if(!route.shifting()){
                    int center=first.x==0?x:z;
                    boolean positiveRight=h.x-h.z>0;
                    var bounds=mined.computeIfAbsent(center,k->new int[]{center,center});
                    bounds[0]=Math.min(bounds[0],center-(positiveRight?cut[0]:cut[1]));
                    bounds[1]=Math.max(bounds[1],center+(positiveRight?cut[1]:cut[0]));
                }
            }
            check(route.rowNumber()>100&&mined.size()>=3,"Sweep did not revisit its lanes");
            int[] previous=null;
            for(var bounds:mined.values()){
                check(previous==null||bounds[0]-previous[1]-1==2,"Wrong solid wall thickness");
                previous=bounds;
            }
        }
        var route=new AdaptiveMiningController((direction,lane)->AdaptiveMiningController.Work.BLOCK);route.start(10);
        check(!route.advance(.5,.5,0,0,(h,d)->unknown)&&route.rowNumber()==1,"Unloaded terrain changed the route");
        check(!route.advance(.5,.5,0,0,(h,d)->edge),"Enclosed miner cannot advance");
        check(route.advance(.5,.5,0,0,(h,d)->h==AdaptiveMiningController.Heading.NORTH?open:edge)&&route.heading()==AdaptiveMiningController.Heading.NORTH,"Single-row mine did not reverse");
        route.start(0);
        route.advance(.5,.5,0,0,(h,d)->h==AdaptiveMiningController.Heading.WEST?open:edge);
        route.advance(-.5,.5,0,0,(h,d)->edge);
        check(route.shifting()&&route.heading()==AdaptiveMiningController.Heading.EAST,"Obstacle started a partial row");
        route.advance(.5,.5,0,0,(h,d)->open);
        check(!route.shifting()&&route.heading()==AdaptiveMiningController.Heading.SOUTH,"Did not return to original lane");
        route.advance(.5,.5,0,0,(h,d)->h==AdaptiveMiningController.Heading.EAST?open:edge);
        route.advance(1.5,.5,0,0,(h,d)->edge);
        route.advance(.5,.5,0,0,(h,d)->open);
        route.advance(.5,.5,0,0,(h,d)->h==AdaptiveMiningController.Heading.SOUTH?edge:open);
        check(!route.shifting()&&route.heading()==AdaptiveMiningController.Heading.NORTH,"A regenerated row should be usable after two blocked connectors");
        route.start(0);
        route.advance(.5,.5,0,0,(h,d)->h==AdaptiveMiningController.Heading.WEST?open:edge);
        route.advance(-2.5,.5,2,2,(h,d)->open);
        check(route.shifting(),"Wider replacement pickaxe inherited the narrow stride");
        route.advance(-4.5,.5,2,2,(h,d)->open);
        check(!route.shifting()&&route.heading()==AdaptiveMiningController.Heading.NORTH,"Wider replacement did not leave two intact columns");

        var pattern=new PickaxeCut();
        var primary=new net.minecraft.core.BlockPos(0,20,0);
        pattern.reset(new MiningFootprint(1,1,1));pattern.direction(AdaptiveMiningController.Heading.SOUTH);
        pattern.attempt(primary,10);
        pattern.update(primary.east(4),true,11);
        pattern.update(primary.west(2),true,11);
        pattern.update(primary.west(),true,11);
        check(pattern.right()==0,"Unconfirmed swing attributed to tool");
        pattern.update(primary,true,12);
        check(pattern.left()==0&&pattern.right()==2,"Asymmetric footprint or disconnected break misclassified");
        pattern.update(primary.east(),true,40);
        check(pattern.left()==0,"Late unrelated break widened the cut");
        for(int i=1;i<=3;i++){
            var hit=primary.south(i*4);
            pattern.attempt(hit,i*20+40);
            pattern.update(hit,true,i*20+40);
            pattern.update(hit.east(3),true,i*20+41);
            check(pattern.left()==(i<3?0:3),"Repeated sparse cut misclassified");
        }
        check(MiningFootprint.fromLore(List.of("Minage I","Zone de minage : 5 × 3 × 2")).width()==5,"Tier masked explicit dimensions");
        System.out.println("AUTOMINE_ROWS_PASSED two intact columns for single, wide and asymmetric cuts in all four directions, with blocked connectors and repeated reversals");
    }
}
