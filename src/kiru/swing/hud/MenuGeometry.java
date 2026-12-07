package kiru.swing.hud;


public record MenuGeometry(int x, int y, int width, int height, int rail, int contentX, int contentY, int contentWidth, int contentHeight) {
    public static MenuGeometry fit(int sw, int sh) {
        return fit(sw,sh,false);
    }
    public static MenuGeometry fit(int sw,int sh,boolean preview){
        var mode=kiru.swing.ui.UiOptions.current.layout;
        if(mode!=kiru.swing.ui.UiOptions.Layout.RAIL){
            int mx=Math.clamp(sw/32,10,40),my=Math.clamp(sh/32,8,24);
            int w=Math.min(mode==kiru.swing.ui.UiOptions.Layout.FOCUS?600:812,sw-2*mx);
            int h=Math.min(500,sh-2*my),x=(sw-w)/2,y=(sh-h)/2;
            int rail=preview&&w>=550&&h>=330?130:0;
            int top=h<300?75:89;
            return new MenuGeometry(x,y,w,h,rail,x+rail+16,y+top,w-rail-32,h-top-46);
        }
        boolean focus=kiru.swing.ui.UiOptions.current.layout==kiru.swing.ui.UiOptions.Layout.FOCUS||kiru.swing.ui.UiOptions.current.layout==kiru.swing.ui.UiOptions.Layout.WIDE;
        int w = Math.min(focus?560:620, sw - 20), h = Math.min(408, sh - 20);
        int rail = !focus && w >= 480 && h >= 280 ? 144 : 0;
        int x = (sw - w) / 2, y = (sh - h) / 2;
        return new MenuGeometry(x,y,w,h,rail,x+rail+16,y+72,w-rail-32,h-118);
    }
    public MenuGeometry withoutTabs(){return new MenuGeometry(x,y,width,height,rail,contentX,contentY-20,contentWidth,contentHeight+20);}
    public MenuGeometry withToolbar(){return new MenuGeometry(x,y,width,height,rail,contentX,contentY+24,contentWidth,contentHeight-24);}
    private int step(){return kiru.swing.ui.UiOptions.current.layout==kiru.swing.ui.UiOptions.Layout.COMPACT?36:40;}
    public int rows() { return Math.max(1,1+(contentHeight-35)/step()); }
    public int rowY(int index) { return contentY + index * step(); }
}
