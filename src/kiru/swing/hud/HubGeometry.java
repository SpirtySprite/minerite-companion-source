package kiru.swing.hud;

 
public record HubGeometry(int x, int y, int width, int height, int sidebar, int detailWidth,
        int contentX, int contentWidth, int columns, int rows, int cardWidth, int cardHeight) {
    public static HubGeometry fit(int screenWidth, int screenHeight) {
        var mode=kiru.swing.ui.UiOptions.current.layout;
        return fit(screenWidth,screenHeight,mode);
    }
    public static HubGeometry fit(int screenWidth,int screenHeight,kiru.swing.ui.UiOptions.Layout mode){
        int w = Math.min(mode==kiru.swing.ui.UiOptions.Layout.FOCUS?620:mode==kiru.swing.ui.UiOptions.Layout.WIDE?1100:900, screenWidth - 20), h = Math.min(540, screenHeight - 20);
        int x = (screenWidth - w) / 2, y = (screenHeight - h) / 2;
        int sidebar = mode!=kiru.swing.ui.UiOptions.Layout.FOCUS&&mode!=kiru.swing.ui.UiOptions.Layout.WIDE && w >= 600 && h >= 300 ? mode==kiru.swing.ui.UiOptions.Layout.RAIL?48:128 : 0;
        int detail = mode==kiru.swing.ui.UiOptions.Layout.INSPECTOR&&w>=720&&h>=320?210:0;
        int contentWidth = w - sidebar - detail - 24;
        int columns = mode==kiru.swing.ui.UiOptions.Layout.FOCUS||mode==kiru.swing.ui.UiOptions.Layout.LIST?1:
            (mode==kiru.swing.ui.UiOptions.Layout.COMPACT||mode==kiru.swing.ui.UiOptions.Layout.WIDE)&&contentWidth>=800?4:
            contentWidth>=(mode==kiru.swing.ui.UiOptions.Layout.GALLERY?600:570)?3:contentWidth>=300?2:1;
        int cardHeight = mode==kiru.swing.ui.UiOptions.Layout.GALLERY?112:mode==kiru.swing.ui.UiOptions.Layout.LIST?56:mode==kiru.swing.ui.UiOptions.Layout.COMPACT?64:h>=400?78:64;
        cardHeight=Math.min(cardHeight,h-105);
        int rows = Math.max(1, (h - 105) / (cardHeight + 7));
        return new HubGeometry(x, y, w, h, sidebar, detail, x + sidebar + 12, contentWidth,
                columns, rows, (contentWidth - (columns - 1) * 7) / columns, cardHeight);
    }
    public static boolean toggleContains(int x, int y, int width, double mouseX, double mouseY) {
        return mouseX >= x + width - 28 && mouseX < x + width - 4 && mouseY >= y + 4 && mouseY < y + 26;
    }
    public int capacity() { return columns * rows; }
    public int cardX(int index) { return contentX + index % columns * (cardWidth + 7); }
    public int cardY(int index) { return y + 74 + index / columns * (cardHeight + 7); }
    public int detailX() { return x + width - detailWidth; }
    public boolean split() { return detailWidth > 0; }
}
