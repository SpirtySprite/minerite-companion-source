package kiru.swing.ui;
public final class TooltipGeometry {
    public record Rect(int x,int y,int width,int height){public boolean overlaps(Rect b){return x<b.x+b.width&&x+width>b.x&&y<b.y+b.height&&y+height>b.y;}}
    public static Rect place(int sw,int sh,int width,int height,int mx,int my,Rect source){
        width=Math.min(width,Math.max(1,sw-8));height=Math.min(height,Math.max(1,sh-8));
        Rect[] choices={new Rect(source.x+source.width+10,my-10,width,height),new Rect(source.x-width-10,my-10,width,height),new Rect(mx+12,source.y+source.height+10,width,height),new Rect(mx+12,source.y-height-10,width,height)};
        Rect fallback=null;
        for(var candidate:choices){var fitted=new Rect(Math.clamp(candidate.x,4,Math.max(4,sw-width-4)),Math.clamp(candidate.y,4,Math.max(4,sh-height-4)),width,height);if(fallback==null)fallback=fitted;if(!fitted.overlaps(source))return fitted;}
        return fallback;
    }
}
