package kiru.swing.hud;

 
public record HudEditorGeometry(int x,int y,int width,int height){
    public static HudEditorGeometry fit(int width,int height,boolean top,boolean session){
        int h=session?132:110;
        return new HudEditorGeometry(8,top?8:height-h-8,Math.min(430,width-16),h);
    }
    public boolean contains(double mx,double my){return mx>=x&&my>=y&&mx<x+width&&my<y+height;}
}
