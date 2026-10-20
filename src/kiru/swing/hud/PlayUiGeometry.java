package kiru.swing.hud;

public final class PlayUiGeometry {
    public record Hotbar(int width,int height,int slot,int step,int start,int offhand,int attack){
        public int slotX(int index){return start+index*step;}
    }
    public static Hotbar hotbar(int size,int gap,boolean offhand,boolean left,boolean attack){
        int step=size+gap,body=9*size+8*gap,extra=offhand?size+gap+4:0,indicator=attack?9:0;
        int start=left?extra:indicator,off=left?0:start+body+gap+4;
        return new Hotbar(body+extra+indicator,size,size,step,start,off,left?start+body+3:0);
    }
    public record Tab(int x,int y,int width,int height,int columns,int rows,int rowWidth,int header,int footer){
        public int capacity(){return rows*columns;}
        public int rowX(int index){return x+12+(index/rows)*(rowWidth+8);}
        public int rowY(int index){return y+header+(index%rows)*26;}
    }
    public static Tab tab(int sw,int sh,int count,int header,int footer){
        int w=Math.min(720,sw-24),cols=Math.clamp(w/220,1,3);
        int maxRows=Math.max(1,(sh-32-header-footer)/26),rows=Math.max(1,Math.min(maxRows,(Math.max(1,count)+cols-1)/cols));
        int h=header+rows*26+footer;
        return new Tab((sw-w)/2,Math.max(8,(sh-h)/4),w,h,cols,rows,(w-24-(cols-1)*8)/cols,header,footer);
    }
    public static double animate(double position,int target,double elapsed,boolean enabled){
        return !enabled||!Double.isFinite(position)?target:position+(target-position)*(1-Math.exp(-Math.clamp(elapsed,0,.1)*20));
    }
}
