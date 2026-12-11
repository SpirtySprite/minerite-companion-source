package kiru.swing.modules.mining;

public final class MiningProgress {
    private double anchorX,anchorZ;
    private int stationary,unproductive;
    private long blocks;
    private float heading=Float.NaN;
    private void anchor(double x,double z,long confirmed){anchorX=x;anchorZ=z;blocks=confirmed;stationary=0;unproductive=0;}
    public void reset(double x,double z,long confirmed){anchor(x,z,confirmed);heading=Float.NaN;}
    public boolean blocked(double x,double z,boolean trying,boolean collision,long confirmed){
        return check(x,z,trying,collision,confirmed,Math.hypot(x-anchorX,z-anchorZ));
    }
    public boolean blocked(double x,double z,boolean trying,boolean collision,long confirmed,float yaw){
        if(Float.isNaN(heading)||Math.abs(MiningAim.wrap(yaw-heading))>.1){anchor(x,z,confirmed);heading=yaw;}
        double angle=Math.toRadians(yaw),distance=-(x-anchorX)*Math.sin(angle)+(z-anchorZ)*Math.cos(angle);
        return check(x,z,trying,collision,confirmed,distance);
    }
    private boolean check(double x,double z,boolean trying,boolean collision,long confirmed,double distance){
        if(distance>.15){anchor(x,z,confirmed);return false;}
        if(!trying){stationary=0;unproductive=0;blocks=confirmed;return false;}
        stationary++;
        unproductive=confirmed!=blocks?0:unproductive+1;blocks=confirmed;
        return collision&&unproductive>=40||stationary>=100;
    }
}
