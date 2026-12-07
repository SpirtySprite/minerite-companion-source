package kiru.swing.modules.mining;

public final class BpsOptimizer {
    private static final long WINDOW=4_000_000_000L;
    private long began;
    private int blocks,windows;
    private double walking=-1,sprinting=-1;
    private boolean sprint;
    public void reset(long now){began=now;blocks=0;windows=0;walking=-1;sprinting=-1;sprint=false;}
    public void confirmed(){blocks++;}
    public void tick(long now,boolean productive){
        if(!productive){began=now;blocks=0;return;}
        long elapsed=now-began;if(elapsed<WINDOW)return;
        double rate=blocks*1_000_000_000.0/elapsed;
        if(sprint)sprinting=sprinting<0?rate:sprinting*.6+rate*.4;
        else walking=walking<0?rate:walking*.6+rate*.4;
        if(walking<0)sprint=false;else if(sprinting<0)sprint=true;
        else if(++windows%4==0)sprint=!sprint;
        else sprint=sprinting>walking*1.05;
        began=now;blocks=0;
    }
    public boolean sprint(){return sprint;}
    public double best(){return Math.max(0,Math.max(walking,sprinting));}
}
