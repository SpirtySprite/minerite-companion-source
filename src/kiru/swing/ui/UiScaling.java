package kiru.swing.ui;
public final class UiScaling {
    public static double menu(int pixels,int gui,UiOptions s){double base=switch(s.menuScaling){case ADAPTIVE->Math.clamp(pixels/1920.0,1,2);case FIXED->1;case MINECRAFT->pixels/(double)Math.max(1,gui);};return Math.clamp(base*s.menuScale,.4,Math.max(.4,pixels/640.0));}
    public static double hud(int pixels,int gui,UiOptions s){double nativeScale=pixels/(double)Math.max(1,gui);double base=switch(s.hudScaling){case ADAPTIVE->Math.clamp(pixels/1280.0,1,2)/nativeScale;case FIXED->1/nativeScale;case MINECRAFT->1;};return base*s.hudScale;}
    public record Raster(int width,int height,double scale) {}
    /** Ultralight's software renderer clips layers below device scale 1. Render at
     * logical resolution instead and let the existing linear blit downsample.
     * Keep the aspect ratio when the requested size exceeds the surface budget. */
    public static Raster raster(int width,int height,double requested){
        double limit=Math.min(8192.0/Math.max(width,height),Math.sqrt(16777216.0/((double)width*height)));
        double factor=Math.min(limit,1/Math.min(requested,1));
        return new Raster(Math.max(1,(int)Math.floor(width*factor)),Math.max(1,(int)Math.floor(height*factor)),Math.max(1,requested));
    }
    private UiScaling(){}
}
