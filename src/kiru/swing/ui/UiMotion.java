package kiru.swing.ui;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.LinkedHashMap;


public final class UiMotion {
    private static final Map<Object,Map<String,MotionCurve>> values=new WeakHashMap<>();
    private UiMotion(){}
    public static float value(Object owner,String key,double target){
        var options=UiOptions.current;
        var cache=values.computeIfAbsent(owner,o->new LinkedHashMap<>(64,.75f,true));
        var curve=cache.computeIfAbsent(key,k->new MotionCurve(target));
        if(cache.size()>2048)cache.remove(cache.keySet().iterator().next());
        return (float)curve.to(target,System.nanoTime(),options.controlMillis,options.animations&&options.controlAnimations);
    }
    public static double hoverRate(){return 300.0/UiOptions.current.controlMillis;}
}
