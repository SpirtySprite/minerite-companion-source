package kiru.swing.modules;

import kiru.swing.modules.mining.*;
import java.util.List;

public final class SmartMiningChecks {
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    public static void main(String[] args){
        adaptiveDecisions();
        check(MiningFootprint.fromLore(List.of("Zone de minage : 5 × 3 × 2")).equals(new MiningFootprint(5,3,2)),"Explicit tool dimensions not detected");
        check(MiningFootprint.fromLore(List.of("Minage : 99 x 3 x 2")).equals(new MiningFootprint(1,1,1)),"Invalid footprint accepted");
        check(MiningFootprint.fromLore(List.of("Texture 5 x 3 x 2")).equals(new MiningFootprint(1,1,1)),"Unrelated dimensions treated as mining area");
        check(MiningFootprint.fromLore(List.of("§aMinage II")).equals(new MiningFootprint(3,3,2)),"Roman Minage II not recognized");
        check(MiningFootprint.fromLore(List.of("✦ Minage : 1")).equals(new MiningFootprint(3,1,1)),"Minage I not recognized");
        check(MiningFootprint.fromLore(List.of("Minage III")).equals(new MiningFootprint(1,1,1)),"Unconfirmed Minage III guessed");
        check(MiningFootprint.fromLore(List.of("Minage 20")).width()==1,"Unsupported tool tier guessed");
        for(var heading:SweepRoute.Heading.values()){
            checkGalleries(heading);
            double x=heading.x==0?0:heading.x*9993.4,z=heading.z==0?0:heading.z*9993.4;
            var route=new SweepRoute(10000,6,x,z,heading.yaw);
            check(route.advance(x,z,3)&&route.shifting(),"Border did not start a row shift: "+heading);
            var shift=route.heading();check(shift!=heading&&shift!=heading.opposite(),"Border reversal omitted row spacing");
            x+=shift.x*3;z+=shift.z*3;
            check(route.advance(x,z,3)&&!route.shifting()&&route.heading()==heading.opposite(),"Sweep did not reverse after shifting");
            check(!route.inside(10000,0)&&!route.inside(-10000,0)&&!route.inside(Double.NaN,0),"Unsafe coordinate accepted");
        }
        var corner=new SweepRoute(10000,6,9993.4,9993.4,-90);
        corner.advance(9993.4,9993.4,3);check(corner.heading()==SweepRoute.Heading.NORTH,"Corner moved outside border");
        var small=new SweepRoute(20,4,0,0,0);double x=0,z=0;int oldTurns=0;
        for(int tick=0;tick<20000;tick++){
            check(small.advance(x,z,3),"Valid serpentine path stopped");var direction=small.heading();x+=direction.x*.1;z+=direction.z*.1;
            check(small.inside(x,z),"Serpentine escaped bounds at "+tick);oldTurns=small.turns();
        }
        check(oldTurns>30,"Sweep never revisited adjacent rows");
        try {
            SweepRoute.galleries(10000,6,0,9500,0);
            throw new AssertionError("A gallery that crosses the border was accepted");
        } catch (IllegalArgumentException expected) { }
        var finalLane=SweepRoute.galleries(10000,6,9988,0,180);
        check(finalLane.advance(9988,-1000,3)&&finalLane.advance(9993,-1000,3),"Last available connector failed");
        check(!finalLane.advance(9993,0,3),"Route reversed lateral direction at the border");
        var walking=new BpsOptimizer();walking.reset(0);
        for(int i=0;i<40;i++)walking.confirmed();walking.tick(4_000_000_000L,true);check(walking.sprint(),"Sprint comparison never started");
        for(int i=0;i<20;i++)walking.confirmed();walking.tick(8_000_000_000L,true);check(!walking.sprint()&&walking.best()==10,"Slower sprint incorrectly chosen");
        var sprinting=new BpsOptimizer();sprinting.reset(0);
        for(int i=0;i<20;i++)sprinting.confirmed();sprinting.tick(4_000_000_000L,true);
        for(int i=0;i<80;i++)sprinting.confirmed();sprinting.tick(8_000_000_000L,true);check(sprinting.sprint()&&sprinting.best()==20,"Faster sprint not selected");
        var settings=new SmartMiningSettings();settings.width=999;settings.height=-5;settings.depth=99;settings.turnMargin=Double.NaN;settings.turnSpeed=-9;settings.sanitize();
        check(!settings.enabled&&settings.width==9&&settings.height==1&&settings.depth==5&&settings.turnMargin==6&&settings.turnSpeed==5,"Smart mining configuration not bounded");
        var old=new com.google.gson.Gson().fromJson("{}",ModuleSettings.Data.class);
        check(old.smartMining!=null&&!old.smartMining.enabled&&!old.autoMining.optimiseBps,"Old settings silently activated automation");
        check(!MiningCorridor.contains(.5,.5,.5,.5,0),"Standing over a cached target kept a downward aim");
        check(!MiningCorridor.contains(.1,.1,.5,.5,0),"Off-center floor target in the player's column was accepted");
        check(!MiningCorridor.contains(.5,2,.5,1.5,0),"Target behind the player remained active");
        check(MiningCorridor.contains(.5,.5,.5,2.5,0),"Forward corridor target was rejected");
        check(MiningCorridor.aimHeight(66.62,66)==66.62,"Head-level target aimed below eye level");
        check(MiningTerrain.classify(.8)==MiningTerrain.Support.STEP_DOWN&&MiningTerrain.classify(1.01)==MiningTerrain.Support.STEP_DOWN,"Normal descent treated as missing ground");
        check(MiningTerrain.classify(1.5)==MiningTerrain.Support.MISSING,"Unsafe drop accepted");
        var progress=new MiningProgress();progress.reset(0,0,0);boolean blocked=false;
        for(int tick=1;tick<=40;tick++)blocked=progress.blocked(.001,0,true,true,0);
        check(blocked,"Collision without movement never triggered recovery");
        progress.reset(0,0,0);for(int tick=1;tick<=100;tick++)blocked=progress.blocked(0,.001,true,true,tick);
        check(blocked,"Nearby breaks masked a permanent movement obstruction");
        progress.reset(0,0,0);for(int tick=1;tick<=100;tick++)blocked=progress.blocked(0,Math.sin(tick*.2)*.3,true,true,tick,-90);
        check(blocked,"Sideways oscillation hid a blocked forward route");
        progress.reset(0,0,0);for(int tick=1;tick<=200;tick++)check(!progress.blocked(tick*.03,0,true,false,0),"Slow genuine movement counted as stuck");
        var obstacle=new SweepRoute(10000,6,0,0,0);check(obstacle.avoidObstacle(0,0,3)&&obstacle.shifting()&&obstacle.heading()==SweepRoute.Heading.EAST,"Obstacle did not start a lateral detour");
        check(obstacle.advance(3,0,3)&&obstacle.heading()==SweepRoute.Heading.NORTH,"Detour did not resume the next row");
        var dolphin=new DolphinSweep();var sweepSettings=new SmartMiningSettings();dolphin.reset(0,0);dolphin.yaw(0,sweepSettings,0);
        double period=DolphinSweep.period(sweepSettings);
        check(Math.abs(dolphin.yaw(0,sweepSettings,(long)(period*250_000_000))-40)<.01,"Sweep did not reach the right edge");
        check(Math.abs(dolphin.yaw(0,sweepSettings,(long)(period*750_000_000))+40)<.01,"Sweep did not reach the left edge");
        check(DolphinSweep.left(DolphinSweep.steering(40,0))&&DolphinSweep.right(DolphinSweep.steering(-40,0)),"Strafing did not compensate the camera sweep");
        for(int angle=-180;angle<=180;angle++){
            int steering=DolphinSweep.steering(angle,0);
            check(Math.abs(MiningAim.wrap(angle+steering*45))<=22.51,"Movement diverged from route during sweep");
            check(!(DolphinSweep.left(steering)&&DolphinSweep.right(steering))&&!(DolphinSweep.forward(steering)&&DolphinSweep.back(steering)),"Conflicting movement keys");
        }
        sweepSettings.turnSpeed=5;sweepSettings.sweepAngle=75;check(DolphinSweep.period(sweepSettings)>4,"Fast sweep exceeded rotation speed");
        var fast=new SweepRoute(10000,6,9985,0,-90);check(fast.advance(9985,0,3,12)&&fast.shifting(),"High speed did not anticipate the boundary");
        var reverse=new SweepRoute(10000,6,0,0,0);check(reverse.avoidObstacle(0,0,3,SweepRoute.Heading.NORTH)&&reverse.heading()==SweepRoute.Heading.NORTH,"Clear retreat was not selected");
        System.out.println("DOLPHIN_SWEEP_CHECKS_PASSED bounded oscillation, countersteering, rotation limits, high-speed turns and alternative passages");
        System.out.println("SMART_MINING_CHECKS_PASSED four borders, corner reversal, 20000 sweep steps, conservative tool shapes, adaptive BPS selection and opt-in migration");
    }

    private static void adaptiveDecisions(){
        var c=new AdaptiveMiningController();c.start(0);
        var normal=new AdaptiveMiningController.Observation(false,true,false,false,false,true,false,true,true,true,true,null,0);
        var ready=c.tick(normal);check(ready.forward()&&ready.mine()&&!ready.stop(),"Adaptive mining did not start without configuration");
        var walking=c.tick(new AdaptiveMiningController.Observation(false,false,false,false,false,true,false,true,false,true,false,null,0));
        check(walking.forward()&&!walking.mine()&&walking.reason().equals("Marche automatique"),"Walking-only mode reported a mining target");
        var paused=c.tick(new AdaptiveMiningController.Observation(true,true,false,false,false,false,true,true,true,true,true,90f,0));
        check(!paused.forward()&&!paused.mine()&&!paused.stop()&&!paused.turned(),"Interface pause generated movement or changed route");
        var turn=c.tick(new AdaptiveMiningController.Observation(false,true,false,false,false,false,true,true,true,true,true,90f,0));
        check(turn.turned()&&!turn.forward()&&!turn.mine()&&c.yaw()==90,"Unsafe path did not trigger an input-free turn");
        var aligning=c.tick(new AdaptiveMiningController.Observation(false,true,false,false,false,true,false,false,true,true,true,null,0));
        check(!aligning.forward()&&!aligning.mine(),"Movement continued while turning");
        check(c.tick(normal).forward(),"Mining failed to resume after alignment");
        check(c.tick(new AdaptiveMiningController.Observation(false,true,true,false,false,true,false,true,true,true,true,null,0)).stop(),"Almost-broken tool was not stopped");
        check(c.tick(new AdaptiveMiningController.Observation(false,false,false,false,false,true,false,true,true,true,true,null,0)).stop(),"Tool change was ignored");
        check(c.tick(new AdaptiveMiningController.Observation(false,true,false,true,false,true,false,true,true,true,true,null,0)).stop(),"Teleport was ignored");
        check(c.tick(new AdaptiveMiningController.Observation(false,true,false,false,true,true,false,true,true,true,true,null,0)).stop(),"Damage was ignored");
        check(c.tick(new AdaptiveMiningController.Observation(false,true,false,false,false,false,false,true,true,true,true,null,0)).stop(),"No safe alternative did not stop");
        c.start(0);
        for(int i=0;i<4;i++){check(c.tick(new AdaptiveMiningController.Observation(false,true,false,false,false,false,true,true,true,true,true,(float)((i+1)*90),0)).turned(),"Recovery stopped too early");c.tick(normal);}
        check(c.tick(new AdaptiveMiningController.Observation(false,true,false,false,false,false,true,true,true,true,true,90f,0)).stop(),"Repeated recovery loop was not bounded");
    }
    private static void checkGalleries(SweepRoute.Heading first){
        double x=.5,z=.5;
        var route=SweepRoute.galleries(10000,6,x,z,first.yaw);
        for(int lane=0;lane<6;lane++){
            var row=lane%2==0?first:first.opposite();
            check(route.heading()==row&&!route.shifting(),"Wrong gallery heading");
            check(route.advance(x+row.x*999,z+row.z*999,3,12)&&!route.shifting(),"Gallery turned before 1,000 blocks");
            x+=row.x*1000;
            z+=row.z*1000;
            check(route.advance(x,z,3)&&route.shifting(),"Missing connector after 1,000 blocks");
            var side=route.heading();
            check(side.x==-first.z&&side.z==first.x,"Connector did not keep stepping to the initial right");
            check(route.advance(x+side.x*4,z+side.z*4,3)&&route.shifting(),"Connector ended before 5 blocks");
            x+=side.x*5;
            z+=side.z*5;
            check(route.advance(x,z,3)&&!route.shifting(),"Connector exceeded 5 blocks");
        }
        check(route.turns()==12&&!route.avoidObstacle(x,z,3),"A detour changed the gallery layout");
    }
}
