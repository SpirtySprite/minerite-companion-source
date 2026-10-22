package kiru.swing.ui;
public final class UiScaling {
    public static double menu(int pixels,int gui,UiOptions s){double base=switch(s.menuScaling){case ADAPTIVE->Math.clamp(pixels/1280.0,1,2);case FIXED->1;case MINECRAFT->pixels/(double)Math.max(1,gui);};return Math.clamp(base*s.menuScale,.4,Math.max(.4,pixels/640.0));}
    public static double hud(int pixels,int gui,UiOptions s){double nativeScale=pixels/(double)Math.max(1,gui);double base=switch(s.hudScaling){case ADAPTIVE->Math.clamp(pixels/1280.0,1,2)/nativeScale;case FIXED->1/nativeScale;case MINECRAFT->1;};return base*s.hudScale;}
    private UiScaling(){}
}
