package kiru.swing.modules.mining;

public final class DolphinSweep {
    private float heading,previousHeading;
    private long began;
    private boolean initialized;
    public void reset(float yaw,long now){heading=yaw;previousHeading=Float.NaN;began=now;initialized=true;}
    public float yaw(float desired,SmartMiningSettings settings,long now){
        if(!initialized)reset(desired,now);
        if(Float.isNaN(previousHeading)||Math.abs(MiningAim.wrap(desired-previousHeading))>.1){began=now;previousHeading=desired;}
        float difference=MiningAim.wrap(desired-heading);
        heading+=(float)Math.clamp(difference,-settings.turnSpeed,settings.turnSpeed);
        if(Math.abs(difference)>.1){began=now;return heading;}
        double seconds=(now-began)/1_000_000_000.0;
        return heading+(float)(settings.sweepAngle*Math.sin(seconds*Math.PI*2/period(settings)));
    }
    public boolean turning(float desired){return Math.abs(MiningAim.wrap(desired-heading))>.1;}
    public static double period(SmartMiningSettings settings){return Math.max(settings.sweepSeconds,Math.PI*2*settings.sweepAngle/(settings.turnSpeed*20));}
    public static int steering(float viewYaw,float travelYaw){return Math.floorMod(Math.round(MiningAim.wrap(travelYaw-viewYaw)/45),8);}
    public static boolean forward(int steering){return steering==0||steering==1||steering==7;}
    public static boolean back(int steering){return steering>=3&&steering<=5;}
    public static boolean right(int steering){return steering>=1&&steering<=3;}
    public static boolean left(int steering){return steering>=5&&steering<=7;}
}
