package kiru.swing.ui;


public final class HoldPreviewSession {
    public record Point(double x,double y){}
    private Object owner;private double x,y;private boolean blocked;
    public boolean active(Object screen){return owner!=null&&owner==screen;}
    public boolean active(){return owner!=null;}
    public boolean open(Object screen,double mx,double my,int sw,int sh){
        if(blocked||owner!=null||screen==null)return false;
        owner=screen;x=Math.clamp(mx/Math.max(1,sw),0,1);y=Math.clamp(my/Math.max(1,sh),0,1);return true;
    }
    public Point original(int sw,int sh){return new Point(x*sw,y*sh);}
    public Point release(Object screen,int sw,int sh,boolean restore){
        Point point=restore&&active(screen)?original(sw,sh):null;owner=null;return point;
    }
    public void dismiss(){blocked=true;}
    static boolean trigger(int key){
        return key==com.mojang.blaze3d.platform.InputConstants.KEY_LCONTROL
            || key==com.mojang.blaze3d.platform.InputConstants.KEY_RCONTROL;
    }
    boolean blocked(){return blocked;}
    public void modifierReleased(){blocked=false;}
}
