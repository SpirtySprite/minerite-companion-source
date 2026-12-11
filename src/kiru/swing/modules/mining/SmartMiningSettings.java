package kiru.swing.modules.mining;

public final class SmartMiningSettings {
    public boolean enabled;
    public boolean stripMining=true;
    public boolean automaticTechnique=true;
    public boolean optimiseBps=true;
    public boolean dolphinSweep=true;
    public double sweepAngle=40,sweepSeconds=1.2,sweepPitch=0;
    public boolean manualFootprint;
    public int width=1,height=1,depth=1;
    public double turnMargin=6;
    public double turnSpeed=30;
    public void sanitize(){width=Math.clamp(width,1,9);height=Math.clamp(height,1,9);depth=Math.clamp(depth,1,5);turnMargin=Math.clamp(Double.isFinite(turnMargin)?turnMargin:6,3,32);turnSpeed=Math.clamp(Double.isFinite(turnSpeed)?turnSpeed:30,5,90);sweepAngle=Math.clamp(Double.isFinite(sweepAngle)?sweepAngle:40,5,75);sweepSeconds=Math.clamp(Double.isFinite(sweepSeconds)?sweepSeconds:1.2,.5,4);sweepPitch=Math.clamp(Double.isFinite(sweepPitch)?sweepPitch:0,-15,15);}
}
