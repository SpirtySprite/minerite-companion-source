package kiru.swing.ui;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.HashMap;

 
public final class UiMotion {
    private static final Map<Object,Map<String,MotionCurve>> values=new WeakHashMap<>();
    private UiMotion(){}
    public static float value(Object owner,String key,double target){
        var options=UiOptions.current;
        var curve=values.computeIfAbsent(owner,o->new HashMap<>()).computeIfAbsent(key,k->new MotionCurve(target));
        return (float)curve.to(target,System.nanoTime(),options.controlMillis,options.animations&&options.controlAnimations);
    }
    public static double hoverRate(){return 300.0/UiOptions.current.controlMillis;}
}
