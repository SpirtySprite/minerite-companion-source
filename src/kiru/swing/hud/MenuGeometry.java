package kiru.swing.hud;

 
public record MenuGeometry(int x, int y, int width, int height, int rail, int contentX, int contentY, int contentWidth, int contentHeight) {
    public static MenuGeometry fit(int sw, int sh) {
        boolean focus=kiru.swing.ui.UiOptions.current.layout==kiru.swing.ui.UiOptions.Layout.FOCUS||kiru.swing.ui.UiOptions.current.layout==kiru.swing.ui.UiOptions.Layout.WIDE;
        int w = Math.min(focus?560:620, sw - 20), h = Math.min(408, sh - 20);
        int rail = !focus && w >= 480 && h >= 280 ? 144 : 0;
        int x = (sw - w) / 2, y = (sh - h) / 2;
        return new MenuGeometry(x,y,w,h,rail,x+rail+16,y+72,w-rail-32,h-118);
    }
    private int step(){return kiru.swing.ui.UiOptions.current.layout==kiru.swing.ui.UiOptions.Layout.COMPACT?36:40;}
    public int rows() { return Math.max(1, contentHeight / step()); }
    public int rowY(int index) { return contentY + index * step(); }
}
