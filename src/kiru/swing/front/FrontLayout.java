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
        int left = Math.min(screenWidth / 13, 75);
        int logoY = Math.max(edge + dock + 5, screenHeight - edge * 2 - logo - 36 - row - 14 - dock);
        int y = logoY + logo + 36;
        return new FrontLayout(left,y,button,row,ClientSkin.GAP,
                left,logoY,logo,left,
                y + row + 14,dock,edge);
    }
    public int actionX(int index,int total){return x+index*(width+gap);}
    public int dockX(int index){return dockX+index*(dockSize+gap);}
}
