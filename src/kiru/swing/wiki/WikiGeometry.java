package kiru.swing.wiki;

public record WikiGeometry(int x,int y,int width,int height,int listX,int listY,int listWidth,int listHeight,int detailX,int detailWidth,boolean split){
    public static WikiGeometry fit(int width,int height){
        int w=Math.min(900,width-16),h=Math.min(540,height-16),x=(width-w)/2,y=(height-h)/2;
        boolean split=w>=540;int list=split?Math.clamp(w/3,180,270):w-24;
        return new WikiGeometry(x,y,w,h,x+12,y+108,list,h-151,x+list+26,w-list-40,split);
    }
}
