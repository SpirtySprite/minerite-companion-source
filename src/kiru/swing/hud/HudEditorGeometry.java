package kiru.swing.hud;

public record HudEditorGeometry(int x,int y,int width,int height) {
    public static HudEditorGeometry fit(int screenWidth,int screenHeight,boolean top,int requestedHeight) {
        int width=Math.min(380,screenWidth-16),height=Math.min(requestedHeight,screenHeight-16);
        return new HudEditorGeometry((screenWidth-width)/2,top?8:screenHeight-height-8,width,height);
    }
    /** Keep editing tools on the preferred edge when either side of the panel is free. */
    public static HudEditorGeometry beside(int screenWidth,int screenHeight,boolean top,int requestedHeight,PanelLayout.Bounds box){
        int room=screenWidth-16;
        int left=box==null?room:box.x()-12;
        int right=box==null?0:screenWidth-box.x()-box.width()-12;
        int width=Math.min(room,Math.clamp((screenWidth-24)/2,246,320));
        if(Math.max(left,right)<width)width=Math.min(room,246);
        int height=Math.min(requestedHeight,screenHeight-16);
        int x=left>=right?8:screenWidth-width-8;
        int y=top?8:screenHeight-height-8;
        return new HudEditorGeometry(x,y,width,height);
    }
    public boolean contains(double mx,double my){return mx>=x&&my>=y&&mx<x+width&&my<y+height;}
}
