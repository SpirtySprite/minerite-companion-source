package kiru.swing.menus;

import java.util.List;

 
public final class InventoryButtonGeometry {
    public record Box(int x,int y,int w,int h){
        public boolean contains(double px,double py){return px>=x&&px<x+w&&py>=y&&py<y+h;}
        public boolean overlaps(Box b){return x<b.x+b.w&&x+w>b.x&&y<b.y+b.h&&y+h>b.y;}
    }
    public static int snap(double position,int step){return (int)Math.round(position/step)*step;}
    public static Box place(int sw,int sh,int originX,int originY,InventoryButtonSettings.Shortcut button,List<Box> blocked){
        int size=button.size;
        if(sw<size+8||sh<size+8)return null;
        var requested=new Box(Math.clamp(originX+button.x,4,sw-size-4),Math.clamp(originY+button.y,4,sh-size-4),size,size);
        if(free(requested,blocked))return requested;
        Box best=null;long distance=Long.MAX_VALUE;
        var xs=new java.util.TreeSet<Integer>();var ys=new java.util.TreeSet<Integer>();
        xs.add(4);xs.add(sw-size-4);xs.add(requested.x);ys.add(4);ys.add(sh-size-4);ys.add(requested.y);
        for(int x=4;x+size<=sw-4;x+=size+4)xs.add(x);
        for(int y=4;y+size<=sh-4;y+=size+4)ys.add(y);
        for(var obstacle:blocked){xs.add(Math.clamp(obstacle.x-size-2,4,sw-size-4));xs.add(Math.clamp(obstacle.x+obstacle.w+2,4,sw-size-4));ys.add(Math.clamp(obstacle.y-size-2,4,sh-size-4));ys.add(Math.clamp(obstacle.y+obstacle.h+2,4,sh-size-4));}
        for(int y:ys)for(int x:xs){
            long dx=x-requested.x,dy=y-requested.y,d=dx*dx+dy*dy;if(d>=distance)continue;
            var candidate=new Box(x,y,size,size);if(!free(candidate,blocked))continue;
            distance=d;best=candidate;
        }
        return best;
    }
    private static boolean free(Box box,List<Box> blocked){for(var obstacle:blocked)if(box.overlaps(obstacle))return false;return true;}
    private InventoryButtonGeometry(){}
}
