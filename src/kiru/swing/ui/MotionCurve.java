package kiru.swing.ui;


public final class MotionCurve {
    private double start,target; private long since; private int duration;
    public MotionCurve(double initial){start=target=initial;}
    public double value(long now){
        if(start==target||now-since>=duration*1_000_000L)return target;
        double t=Math.clamp((now-since)/Math.max(1.0,duration*1_000_000.0),0,1);
        return start+(target-start)*ease(t);
    }
    public double to(double next,long now,int millis,boolean enabled){
        if(!enabled){start=target=next;since=now;duration=0;return next;}
        if(next!=target){start=value(now);target=next;since=now;duration=millis;}
        return value(now);
    }
    public static double blend(double t){t=Math.clamp(t,0,1);return t*t*(3-2*t);}
    public static double ease(double t){t=Math.clamp(t,0,1);return 1-Math.pow(1-t,3);}
}
