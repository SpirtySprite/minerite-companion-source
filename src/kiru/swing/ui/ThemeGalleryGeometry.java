package kiru.swing.ui;

public record ThemeGalleryGeometry(int x,int y,int width,int height,int columns,int rows,int cardWidth){
    public static ThemeGalleryGeometry fit(int sw,int sh){
        int w=Math.min(820,sw-24),h=Math.min(500,sh-24),columns=w>=720?3:w>=480?2:1,rows=Math.max(1,(h-120)/108);
        return new ThemeGalleryGeometry((sw-w)/2,(sh-h)/2,w,h,columns,rows,(w-32-(columns-1)*12)/columns);
    }
    public int capacity(){return columns*rows;}
    public int cardX(int index){return x+16+index%columns*(cardWidth+12);}
    public int cardY(int index){return y+78+index/columns*108;}
}
