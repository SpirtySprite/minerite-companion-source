package kiru.swing.hud;
import java.util.*;
public final class HudPacking {
    public record Request(PanelLayout.Bounds bounds, boolean positioned, boolean status) {}

    /** Requests are ordered with manually placed panels first, followed by status and large panels. */
    public static List<PanelLayout.Bounds> arrange(List<Request> requests, int width, int height,float minimumScale) {
        List<PanelLayout.Bounds> best = List.of();
        int fewestConflicts = Integer.MAX_VALUE;
        for (int percent = 100; percent >= 40; percent -= 10) {
            var placed = new ArrayList<PanelLayout.Bounds>(requests.size());
            var occupied = playArea(width,height);
            int conflicts = 0;
            for (var request : requests) {
                var box = request.bounds();
                if (!request.positioned()) {
                    if (percent < 100 && !request.status() && box.scale()>minimumScale) {
                        float factor=Math.max(percent / 100f,minimumScale / box.scale());
                        box=shrink(box,width,height,factor);
                    }
                    var obstacles=request.status()?placed:occupied;
                    box = request.status() ? placeStatus(box, placed, width, height, minimumScale)
                            : avoid(box, obstacles, width, height);
                    for (var other : obstacles) if (overlaps(box, other, 0)) conflicts++;
                }
                placed.add(box);
                occupied.add(box);
            }
            if (conflicts == 0) return List.copyOf(placed);
            if (conflicts < fewestConflicts) {
                best = List.copyOf(placed);
                fewestConflicts = conflicts;
            }
        }
        return best;
    }

    static PanelLayout.Bounds placeStatus(PanelLayout.Bounds anchor, List<PanelLayout.Bounds> placed,
                                         int width, int height, float minimumScale) {
        var obstacles = new ArrayList<>(placed);
        obstacles.add(new PanelLayout.Bounds(width / 2 - 12, height / 2 - 12, 24, 24, 1));
        if (obstacles.stream().noneMatch(other -> overlaps(anchor, other, 3))) return anchor;

        int baseline = anchor.y() + anchor.height();
        int bottom = Math.min(height, baseline + 4);
        float floor = Math.min(1, minimumScale / anchor.scale());
        // Keep the meters on the hotbar baseline whenever there is room on either side.
        for (int percent = 100; percent >= 0; percent -= 10) {
            float factor = Math.max(floor, percent / 100f);
            int w = Math.max(1, (int) Math.ceil(anchor.width() * factor));
            int h = Math.max(1, (int) Math.ceil(anchor.height() * factor));
            var target = new PanelLayout.Bounds(anchor.x() + (anchor.width() - w) / 2, baseline - h,
                    w, h, anchor.scale() * factor);
            var candidate = avoid(target, obstacles, width, bottom, target.y());
            if (obstacles.stream().noneMatch(other -> overlaps(candidate, other, 0))) return candidate;
            if (factor == floor) break;
        }
        return avoid(anchor, obstacles, width, bottom);
    }

    static ArrayList<PanelLayout.Bounds> playArea(int width,int height){
        var occupied=new ArrayList<PanelLayout.Bounds>();
        occupied.add(new PanelLayout.Bounds(width/2-12,height/2-12,24,24,1));
        occupied.add(new PanelLayout.Bounds(width/2-92,height-23,184,23,1));
        return occupied;
    }

    private static PanelLayout.Bounds shrink(PanelLayout.Bounds box, int width, int height, float factor) {
        int w = Math.max(1, (int) Math.ceil(box.width() * factor));
        int h = Math.max(1, (int) Math.ceil(box.height() * factor));
        int x = Math.round(box.x() * ((width - w) / (float) Math.max(1, width - box.width())));
        int y = Math.round(box.y() * ((height - h) / (float) Math.max(1, height - box.height())));
        return new PanelLayout.Bounds(x, y, w, h, box.scale() * factor);
    }

    public static PanelLayout.Bounds avoid(PanelLayout.Bounds target,List<PanelLayout.Bounds> occupied,int width,int height){
        return avoid(target,occupied,width,height,4);
    }

    private static PanelLayout.Bounds avoid(PanelLayout.Bounds target,List<PanelLayout.Bounds> occupied,int width,int height,int minY){
        if(occupied.stream().noneMatch(b->overlaps(target,b,3)))return target;
        for(int gap:new int[]{6,3,0}){
            var xs=new LinkedHashSet<Integer>();var ys=new LinkedHashSet<Integer>();xs.add(target.x());ys.add(target.y());xs.add(4);ys.add(4);xs.add(width-target.width()-4);ys.add(height-target.height()-4);
            for(var b:occupied){xs.add(b.x()-target.width()-gap);xs.add(b.x()+b.width()+gap);ys.add(b.y()-target.height()-gap);ys.add(b.y()+b.height()+gap);}
            PanelLayout.Bounds best=null;int score=Integer.MAX_VALUE;
            for(int x:xs)for(int y:ys){if(x<4||y<minY||x+target.width()>width-4||y+target.height()>height-4)continue;int distance=Math.abs(x-target.x())+Math.abs(y-target.y());if(distance>=score)continue;var candidate=new PanelLayout.Bounds(x,y,target.width(),target.height(),target.scale());boolean free=true;for(var b:occupied)if(overlaps(candidate,b,gap)){free=false;break;}if(free){best=candidate;score=distance;}}
            if(best!=null)return best;
        }
        return target;
    }
    public static boolean overlaps(PanelLayout.Bounds a,PanelLayout.Bounds b,int gap){return a.x()<b.x()+b.width()+gap&&a.x()+a.width()+gap>b.x()&&a.y()<b.y()+b.height()+gap&&a.y()+a.height()+gap>b.y();}
    private HudPacking(){}
}
