package kiru.swing.front;

 
public final class FrontGeometry {
    public record Menu(int x,int y,int width,int height,boolean split,int controlsX,int controlsY,int controlsWidth,int primaryHeight,int rowHeight,int columns){
        public int buttonX(int index){return index==0?controlsX:controlsX+(index-1)%columns*(buttonWidth(index)+6);}
        public int buttonY(int index){return index==0?controlsY:controlsY+primaryHeight+8+(index-1)/columns*(rowHeight+6);}
        public int buttonWidth(int index){return index==0?controlsWidth:(controlsWidth-(columns-1)*6)/columns;}
        public int buttonHeight(int index){return index==0?primaryHeight:rowHeight;}
    }
    public static Menu menu(int sw,int sh,int count){
        var mode=kiru.swing.ui.UiOptions.current.layout;
        int w=Math.min(mode==kiru.swing.ui.UiOptions.Layout.FOCUS?540:mode==kiru.swing.ui.UiOptions.Layout.COMPACT?720:860,sw-32),h=Math.min(400,sh-44),x=(sw-w)/2,y=(sh-h)/2;
        boolean split=kiru.swing.ui.UiOptions.current.layout==kiru.swing.ui.UiOptions.Layout.STANDARD&&w>=620&&h>=340;
        int cx=split?x+w*53/100:x+12,cw=split?w*47/100-16:w-24;
        int cy=y+(split?77:52),primary=split?46:30,columns=!split&&count>9?3:2;
        int rows=Math.max(1,(Math.max(0,count-1)+columns-1)/columns);
        int rh=Math.min(38,Math.max(12,(y+h-(split?25:12)-cy-primary-8)/rows-6));
        return new Menu(x,y,w,h,split,cx,cy,cw,primary,rh,columns);
    }
    public record Browser(int x,int y,int width,int height,int listX,int listY,int listWidth,int detailX,int detailWidth,int rows,int rowHeight,int footerY){
        public boolean split(){return detailWidth>0;}
    }
    public static Browser browser(int sw,int sh){
        var mode=kiru.swing.ui.UiOptions.current.layout;
        int w=Math.min(mode==kiru.swing.ui.UiOptions.Layout.FOCUS?680:860,sw-28),h=Math.min(560,sh-28),x=(sw-w)/2,y=(sh-h)/2;
        int detail=0,lw=w-32;
        int footer=y+h-32,rowHeight=h<300?44:mode==kiru.swing.ui.UiOptions.Layout.COMPACT?60:74;
        int listTop=118;
        int rows=Math.max(1,(footer-(y+listTop)-23)/rowHeight);
        return new Browser(x,y,w,h,x+16,y+listTop,lw,x+w-detail-16,detail,rows,rowHeight,footer);
    }
}
