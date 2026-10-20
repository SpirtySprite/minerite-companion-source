package kiru.swing.modules;
import kiru.swing.ui.MotionCurve;
 
public final class ZoomModel {
    private final MotionCurve curve=new MotionCurve(0);
    private boolean held;
    private double selected=4;
    public double update(boolean down,long now,ZoomSettings s){
        if(down&&!held&&!s.remember)selected=s.factor;
        held=down;selected=Math.clamp(selected,1.25,s.maximum);
        return Math.exp(curve.to(down?Math.log(selected):0,now,s.transitionMillis,s.transitionMillis>0));
    }
    public void scroll(double amount,ZoomSettings s){if(held&&s.scroll&&Double.isFinite(amount))selected=Math.clamp(selected*Math.pow(1+s.wheelStep,Math.clamp(amount,-20,20)),1.25,s.maximum);}
    public void reset(long now,ZoomSettings s){held=false;selected=s.factor;curve.to(0,now,0,false);}
    public static float fov(float normal,double magnification){return magnification<=1.000001?normal:(float)Math.toDegrees(2*Math.atan(Math.tan(Math.toRadians(Math.clamp(normal,1,179))/2)/magnification));}
}
