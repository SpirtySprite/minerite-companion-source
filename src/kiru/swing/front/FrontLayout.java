package kiru.swing.front;

import kiru.swing.ui.ClientSkin;

public record FrontLayout(int x,int y,int width,int row,int gap,int logoX,int logoY,int logoSize,
                          int dockX,int dockY,int dockSize,int edge) {
    public static FrontLayout fit(int screenWidth,int screenHeight,boolean pause) {
        int edge = Math.clamp(screenHeight / 20, 10, 22);
        int row = screenHeight < 320 ? 24 : 30;
        int button = Math.min(pause ? 132 : 120, (screenWidth - 3 * edge) / 2);
        int logo = screenHeight < 320 ? 32 : 46;
        int dock = screenHeight < 320 ? 24 : 29;
        int left=(screenWidth-button*2-ClientSkin.GAP)/2;
        int logoY=Math.max(edge+dock+2,(screenHeight-logo-row-35)/2-12);
        return new FrontLayout(left,logoY+logo+30,button,row,ClientSkin.GAP,
                (screenWidth-logo)/2,logoY,logo,(screenWidth-5*dock-4*ClientSkin.GAP)/2,
                screenHeight-dock-edge,dock,edge);
    }
    public int actionX(int index,int total){return x+index*(width+gap);}
    public int dockX(int index){return dockX+index*(dockSize+gap);}
}
