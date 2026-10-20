package kiru.swing.front;

 
public record FrontLayout(int x,int y,int width,int row,int gap,int logoX,int logoY,int logoSize,int dockX,int dockY,int dockSize,int edge){
    public static FrontLayout fit(int sw,int sh,boolean pause){
        int edge=Math.clamp(Math.min(sw/35,sh/18),12,26),width=Math.min(pause?264:238,sw-48);
        int row=sh<320?26:30,gap=6,logo=32;
        int total=logo+35+row*3+gap*2;
        int top=Math.max(40,(sh-total)/2-5),y=top+logo+35;
        int dock=sh<320?25:30,dockY=sh-edge-dock-12;
        
        y=Math.min(y,dockY-16-(row*3+gap*2));
        return new FrontLayout((sw-width)/2,y,width,row,gap,(sw-logo)/2,Math.max(12,y-logo-30),logo,(sw-(dock*5+6*4))/2,dockY,dock,edge);
    }
    public int actionY(int index){return y+index*(row+gap);}
    public int dockX(int index){return dockX+index*(dockSize+6);}
}
