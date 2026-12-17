package kiru.swing.ui;
public final class HudSizeMotion {
    private final MotionCurve width,height;
    public HudSizeMotion(int w,int h){width=new MotionCurve(w);height=new MotionCurve(h);}
    public record Size(int width,int height){}
    private Size previous;
    public Size size(int w,int h,long now,boolean enabled){
        int x=Math.max(1,(int)Math.round(width.to(w,now,180,enabled)));
        int y=Math.max(1,(int)Math.round(height.to(h,now,180,enabled)));
        if(previous==null||x!=previous.width()||y!=previous.height())previous=new Size(x,y);
        return previous;
    }
}
