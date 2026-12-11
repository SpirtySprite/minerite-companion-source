package kiru.swing.hud;

public record HudEditorGeometry(int x,int y,int width,int height) {
    public static HudEditorGeometry fit(int screenWidth,int screenHeight,boolean top,int requestedHeight) {
        int width=Math.min(380,screenWidth-16),height=Math.min(requestedHeight,screenHeight-16);
        return new HudEditorGeometry((screenWidth-width)/2,top?8:screenHeight-height-8,width,height);
    }
    public boolean contains(double mx,double my){return mx>=x&&my>=y&&mx<x+width&&my<y+height;}
}
