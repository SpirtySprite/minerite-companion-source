package kiru.swing.ui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
 
public final class ListScroll {
    public final SmoothScroll motion=new SmoothScroll();
    private int page=-1,stride=1,viewport=1;
    public int prepare(int requested,int count,int columns,int rowStride,int height){
        stride=rowStride;viewport=Math.max(1,height);
        motion.range(Math.max(0,((count+columns-1)/columns)*rowStride-(rowStride>10?6:0)),viewport);
        if(page!=requested){motion.target(requested*(double)viewport,System.nanoTime());page=requested;}
        return (int)Math.round(ScrollChrome.step(motion));
    }
    public int wheel(double delta){motion.wheel(delta,stride,System.nanoTime());return page=(int)(motion.target()/viewport);}
    public void reset(){motion.snap(0);page=0;}
    public void pageButton(){page=-1;}
    public void bar(GuiGraphicsExtractor g,int x,int y,int height){ScrollChrome.draw(g,motion,x,y,height);}
}
