package kiru.swing.hud;
public final class StatusGeometry {
    public record Layout(int x,int y,int width,int height,int row,int extraRows){}
    public static Layout fit(int sw,int sh,int mainLeft,int bodyWidth,int hotbarTop,boolean full,int extraRows,int gap){
        int w=Math.clamp(bodyWidth,80,Math.max(80,sw-12)),row=full?24:15,h=(2+extraRows)*row+6;
        int x=Math.clamp(mainLeft,6,Math.max(6,sw-w-6)),y=Math.max(6,hotbarTop-gap-h);
        return new Layout(x,y,w,h,row,extraRows);
    }
    public static double fraction(double value,double maximum){return !Double.isFinite(value)||!Double.isFinite(maximum)||maximum<=0?0:Math.clamp(value/maximum,0,1);}
}
