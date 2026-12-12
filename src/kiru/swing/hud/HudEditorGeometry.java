package kiru.swing.hud;

public record HudEditorGeometry(int x,int y,int width,int height) {
    record Resize(int x,int y,int width,int height,double scale){}

    enum Corner {
        TOP_LEFT(true,true), TOP_RIGHT(false,true), BOTTOM_LEFT(true,false), BOTTOM_RIGHT(false,false);
        final boolean left,top;
        Corner(boolean left,boolean top){this.left=left;this.top=top;}
        int x(PanelLayout.Bounds box){return left?box.x():box.x()+box.width();}
        int y(PanelLayout.Bounds box){return top?box.y():box.y()+box.height();}
        static Corner at(PanelLayout.Bounds box,double x,double y){
            boolean left=Math.abs(x-box.x())<=Math.abs(x-box.x()-box.width());
            boolean top=Math.abs(y-box.y())<=Math.abs(y-box.y()-box.height());
            var nearest=top?(left?TOP_LEFT:TOP_RIGHT):(left?BOTTOM_LEFT:BOTTOM_RIGHT);
            return Math.abs(x-nearest.x(box))<=4&&Math.abs(y-nearest.y(box))<=4?nearest:null;
        }
        Resize resize(PanelLayout.Bounds box,double dx,double dy,double startScale,double maxScale,int screenWidth,int screenHeight){
            if(left)dx=-dx;
            if(top)dy=-dy;
            double travel=dx*dx+dy*dy;
            // Weight the axis responses continuously as the pointer changes direction.
            double change=travel==0?0:(dx*dx*(dx/box.width())+dy*dy*(dy/box.height()))/travel;
            int right=box.x()+box.width(),bottom=box.y()+box.height();
            double roomX=(left?right:screenWidth-box.x())/(double)box.width();
            double roomY=(top?bottom:screenHeight-box.y())/(double)box.height();
            double limit=Math.min(maxScale,startScale*Math.min(roomX,roomY));
            double scale=Math.clamp(startScale*(1+change),PanelLayout.MIN_SCALE,Math.max(PanelLayout.MIN_SCALE,limit));
            double ratio=scale/startScale;
            int w=Math.max(1,(int)Math.round(box.width()*ratio)),h=Math.max(1,(int)Math.round(box.height()*ratio));
            return new Resize(left?right-w:box.x(),top?bottom-h:box.y(),w,h,scale);
        }
    }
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
