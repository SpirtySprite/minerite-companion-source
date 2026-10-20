package kiru.swing.hud;
import java.util.*;
public final class CrosshairGeometry {
    public record Rect(int x,int y,int w,int h){}
     
    public static List<Rect> parts(CrosshairSettings.Style s){
        int t=s.thickness*2,g=s.gap*2,l=s.length*2;var parts=new ArrayList<Rect>();
        switch(s.shape){
            case DOT->parts.add(new Rect(-t/2,-t/2,t,t));
            case SQUARE->{int r=Math.max(g+l,t*2);parts.add(new Rect(-r,-r,r*2,t));parts.add(new Rect(-r,r-t,r*2,t));parts.add(new Rect(-r,-r+t,t,r*2-t*2));parts.add(new Rect(r-t,-r+t,t,r*2-t*2));}
            case CROSS,T->{parts.add(new Rect(g,-t/2,l,t));parts.add(new Rect(-g-l,-t/2,l,t));parts.add(new Rect(-t/2,g,t,l));if(s.shape==CrosshairSettings.Shape.CROSS)parts.add(new Rect(-t/2,-g-l,t,l));}
        }
        if(s.dot&&s.shape!=CrosshairSettings.Shape.DOT)parts.add(new Rect(-t/2,-t/2,t,t));
        return List.copyOf(parts);
    }
}
