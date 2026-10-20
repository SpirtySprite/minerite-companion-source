package kiru.swing.modules;
public final class ZoomSettings {
    public boolean enabled=true,scroll=true,scaleSensitivity=true,remember;
    public double factor=4,maximum=16,wheelStep=.2;
    public int transitionMillis=180;
    public void sanitize(){maximum=valid(maximum,16,2,32);factor=valid(factor,4,1.25,maximum);wheelStep=valid(wheelStep,.2,.05,.5);transitionMillis=Math.clamp(transitionMillis,0,500);}
    private static double valid(double value,double fallback,double min,double max){return Math.clamp(Double.isFinite(value)?value:fallback,min,max);}
}
