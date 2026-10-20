package kiru.swing.ui;

 
public final class SmoothScroll {
    private double position,target,max;private long last,interaction;
    public void range(double content,double viewport){max=Math.max(0,content-viewport);target=Math.clamp(target,0,max);position=Math.clamp(position,0,max);}
    public boolean wheel(double delta,double row,long now){return target(target-delta*row*2,now);}
    public boolean target(double next,long now){interaction=now;next=Math.clamp(next,0,max);if(next==target)return false;target=next;return true;}
    public void snap(double next){position=target=Math.clamp(next,0,max);last=0;}
    public double step(long now,boolean smooth,int millis){double dt=last==0?0:Math.clamp((now-last)/1e9,0,.1);last=now;if(!smooth)position=target;else position+=(target-position)*(1-Math.exp(-dt*6000/Math.max(60,millis)));if(Math.abs(position-target)<.05)position=target;return position;}
    public double position(){return position;}public double target(){return target;}public double max(){return max;}
    public float visibility(long now){return max<=0?0:(float)Math.clamp(1-(now-interaction-650_000_000L)/350_000_000.0,0,1);}
}
