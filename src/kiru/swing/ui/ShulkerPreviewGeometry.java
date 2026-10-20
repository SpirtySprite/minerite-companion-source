package kiru.swing.ui;

 
public record ShulkerPreviewGeometry(int x,int y,int width,int height,int cell) {
    public static ShulkerPreviewGeometry fit(int sw,int sh,int sourceX,int sourceY){
        int cell=Math.max(6,Math.min(22,Math.min((sw-30)/9,(sh-66)/3)));
        int w=cell*9+18,h=cell*3+52;
        return new ShulkerPreviewGeometry(Math.clamp(sourceX+18,6,Math.max(6,sw-w-6)),Math.clamp(sourceY-20,6,Math.max(6,sh-h-6)),w,h,cell);
    }
    public int slotX(int slot){return x+9+slot%9*cell;}
    public int slotY(int slot){return y+29+slot/9*cell;}
    public int slot(double px,double py){
        int col=(int)Math.floor((px-x-9)/cell),row=(int)Math.floor((py-y-29)/cell);
        return col>=0&&col<9&&row>=0&&row<3?row*9+col:-1;
    }
    public double clampX(double px){return Math.clamp(px,x+2,x+width-3);}
    public double clampY(double py){return Math.clamp(py,y+2,y+height-3);}
}
