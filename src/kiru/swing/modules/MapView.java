package kiru.swing.modules;

/** The HUD and the expanded map share the same world-to-screen transform. */
record MapView(int x,int y,int width,int height,double cx,double cz,int span){
    double scale(){return (double)Math.max(width,height)/span;}
    int sx(double world){return x+(int)Math.round(width*.5+(world-cx)*scale());}
    int sz(double world){return y+(int)Math.round(height*.5+(world-cz)*scale());}
    double wx(double pixel){return cx+(pixel-x-width*.5)/scale();}
    double wz(double pixel){return cz+(pixel-y-height*.5)/scale();}
    int chunkX(double pixel){return (int)Math.floor(wx(pixel))>>4;}
    int chunkZ(double pixel){return (int)Math.floor(wz(pixel))>>4;}
    boolean inside(double a,double b){return a>=x && b>=y && a<x+width && b<y+height;}
}
