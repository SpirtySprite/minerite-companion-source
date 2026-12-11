package kiru.swing.stats;

import java.util.ArrayDeque;

public final class BlockRateWindow {
    public static final long DURATION=30_000;
    private record Sample(long time,long count){}
    private final ArrayDeque<Sample> samples=new ArrayDeque<>();
    private long total,last=Long.MIN_VALUE;
    public void clear(){samples.clear();total=0;last=Long.MIN_VALUE;}
    private void advance(long now){
        if(now<last)clear();last=now;
        while(!samples.isEmpty()&&now-samples.getFirst().time()>=DURATION)total-=samples.removeFirst().count();
    }
    public void add(long now,long count){
        if(count<=0)throw new IllegalArgumentException("Positive block count required");
        advance(now);
        long combined=count;
        if(!samples.isEmpty()&&samples.getLast().time()==now)combined+=samples.removeLast().count();
        samples.addLast(new Sample(now,combined));total+=count;
    }
    public long total(long now){advance(now);return total;}
    public double average(long now){return total(now)/30.0;}
}
