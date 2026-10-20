package kiru.swing.ui;

 
public final class MotionChecks {
    public static void main(String[] args){
        long start=1_000_000_000L;
        var curve=new MotionCurve(0);
        close(curve.to(1,start,160,true),0,"Start jumped");
        double last=0;
        for(int ms=0;ms<=160;ms++){
            double value=curve.value(start+ms*1_000_000L);
            if(value<last||value<0||value>1)throw new AssertionError("Overshoot or reversal");last=value;
        }
        close(last,1,"Did not finish");
        for(int fps:new int[]{20,30,60,144,240}){
            var sampled=new MotionCurve(0);sampled.to(1,start,160,true);
            for(int frame=0;frame<fps;frame++)sampled.value(start+(long)(frame*1e9/fps));
            close(sampled.value(start+80_000_000),curve.value(start+80_000_000),"Frame rate changes timing");
        }
        double mid=curve.value(start+80_000_000);
        close(curve.to(0,start+80_000_000,160,true),mid,"Interrupted toggle jumped");
        if(curve.value(start+100_000_000)>=mid)throw new AssertionError("Retargeting did not reverse");
        close(curve.value(start+240_000_000),0,"Reverse did not settle");
        curve.to(1,start+300_000_000,160,true);
        close(curve.to(1,start+320_000_000,160,false),1,"Disabling animations did not snap");
        close(curve.to(0,start+321_000_000,160,false),0,"Reduced-motion toggle animated");
        var old=new com.google.gson.Gson().fromJson("{}",UiOptions.class);old.sanitize();
        if(!old.layoutName().equals("Centrée")&&old.layout==UiOptions.Layout.FOCUS)throw new AssertionError("French layout name corrupted");
        if(!old.animations||!old.menuAnimations||!old.controlAnimations||old.openMillis!=170||old.motion!=UiOptions.Motion.GLIDE)throw new AssertionError("Existing config lost animation defaults");
        old.motion=null;old.openMillis=-1;old.closeMillis=10000;old.switchMillis=0;old.controlMillis=0;old.sanitize();
        if(old.motion==null||old.openMillis!=60||old.closeMillis!=300||old.switchMillis!=60||old.controlMillis!=60)throw new AssertionError("Invalid timing survived migration");
        System.out.println("MOTION_CHECKS_PASSED interrupted/reversed toggles, 5 frame rates, reduced motion and config migration");
    }
    private static void close(double actual,double expected,String message){if(Math.abs(actual-expected)>1e-9)throw new AssertionError(message);}
}
