package kiru.swing.stats;

public final class MiningRateChecks {
    private static void require(boolean condition,String message){if(!condition)throw new AssertionError(message);}
    public static void main(String[] args){
        var rate=new BlockRateWindow();rate.add(0,300);rate.add(0,600);rate.add(15_000,300);
        require(rate.average(15_000)==40,"Batched blocks or fixed 30-second divisor incorrect");
        require(rate.total(29_999)==1200&&rate.total(30_000)==300,"Old samples did not expire at 30 seconds");
        require(rate.average(45_000)==0,"Idle time did not decay to zero");
        rate.add(45_001,30);require(rate.average(45_001)==1,"Restart after idle retained old blocks");
        require(rate.average(1)==0,"Clock rollback did not reset");
        try{rate.add(2,0);throw new AssertionError("Zero sample accepted");}catch(IllegalArgumentException expected){}
        var tracker=new MiningRateTracker();tracker.attempt(100,0,0,0,0);
        for(int x=-1;x<=1;x++)for(int y=-1;y<=1;y++)for(int z=0;z<2;z++){
            long key=1000+x*100+y*10+z;
            require(tracker.changed(key,x,y,z,true,true,100),"Area mining missed a confirmed block");
            require(!tracker.changed(key,x,y,z,false,true,101),"Repeated air notification double counted");
        }
        require(tracker.blocks(101)==18,"Counted swings instead of actual area blocks");
        require(!tracker.changed(5000,30,0,0,true,true,150),"Unrelated distant mining counted");
        require(!tracker.changed(5001,1,0,0,true,true,2101),"Stale mining attempt accepted");
        tracker.attempt(6000,2,2,2,2200);
        require(tracker.changed(6000,2,2,2,false,true,2250),"Predicted local break lost its server confirmation");
        require(!tracker.changed(6000,2,2,2,true,true,2250),"Deferred duplicate state counted twice");
        require(!tracker.changed(6000,2,2,2,false,true,2251),"Predicted break counted twice");
        tracker.changed(6000,2,2,2,true,false,2300);tracker.attempt(6000,2,2,2,2350);
        require(tracker.changed(6000,2,2,2,true,true,2400),"Regenerated block could not be counted again");
        tracker.applied(6000,true);tracker.attempt(6001,2,2,3,2450);
        require(tracker.changed(6000,2,2,2,true,true,2451),"Chunk-based mine reset retained the previous block identity");
        tracker.attempt(7000,3,3,3,2500);tracker.changed(7000,3,3,3,false,false,2550);
        require(!tracker.changed(7000,3,3,3,false,true,2560),"Rejected prediction counted as mining");
        tracker.clear();require(tracker.blocks(2600)==0,"World change retained block totals");
        var large=new BlockRateWindow();long expected=0;
        for(int ms=0;ms<90_000;ms++){large.add(ms,200);expected=Math.min(ms+1,30_000)*200L;if(ms%1000==0)require(large.total(ms)==expected,"High-volume window lost blocks");}
        require(large.total(90_000)==5_999_800&&large.total(120_000)==0,"High-volume expiry failed");
        System.out.println("MINING_RATE_CHECKS_PASSED 30-second boundary, idle decay, batched area mining, deduplication, prediction confirmation, rejection, regeneration and 18 million blocks");
    }
    private MiningRateChecks(){}
}
