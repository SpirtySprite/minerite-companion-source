package kiru.swing.hud;
import java.util.*;
public final class HudPacking {
    public static PanelLayout.Bounds avoid(PanelLayout.Bounds target,List<PanelLayout.Bounds> occupied,int width,int height){
        if(occupied.stream().noneMatch(b->overlaps(target,b,3)))return target;
        for(int gap:new int[]{6,3,0}){
            var xs=new LinkedHashSet<Integer>();var ys=new LinkedHashSet<Integer>();xs.add(target.x());ys.add(target.y());xs.add(4);ys.add(4);xs.add(width-target.width()-4);ys.add(height-target.height()-4);
            for(var b:occupied){xs.add(b.x()-target.width()-gap);xs.add(b.x()+b.width()+gap);ys.add(b.y()-target.height()-gap);ys.add(b.y()+b.height()+gap);}
            PanelLayout.Bounds best=null;int score=Integer.MAX_VALUE;
            for(int x:xs)for(int y:ys){if(x<4||y<4||x+target.width()>width-4||y+target.height()>height-4)continue;int distance=Math.abs(x-target.x())+Math.abs(y-target.y());if(distance>=score)continue;var candidate=new PanelLayout.Bounds(x,y,target.width(),target.height(),target.scale());boolean free=true;for(var b:occupied)if(overlaps(candidate,b,gap)){free=false;break;}if(free){best=candidate;score=distance;}}
            if(best!=null)return best;
        }
        return target;
    }
    public static boolean overlaps(PanelLayout.Bounds a,PanelLayout.Bounds b,int gap){return a.x()<b.x()+b.width()+gap&&a.x()+a.width()+gap>b.x()&&a.y()<b.y()+b.height()+gap&&a.y()+a.height()+gap>b.y();}
    private HudPacking(){}
}
