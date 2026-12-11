package kiru.swing.ui;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class ListScroll {
    public final SmoothScroll motion=new SmoothScroll();
    private int page=-1,stride=1,viewport=1,pageStep=1;
    public int prepare(int requested,int count,int columns,int rowStride,int height){
        stride=rowStride;viewport=Math.max(1,height);
        int visibleRows=Math.ceilDiv(viewport,stride);
        int totalRows=Math.ceilDiv(count,columns);
        pageStep=visibleRows*stride;
        // The viewport omits the gap below the last row. Use the same gap for content and viewport.
        int trailingGap=pageStep-viewport;
        motion.range(Math.max(0,totalRows*stride-trailingGap),viewport);
        if(page!=requested){motion.target(requested*(double)pageStep,System.nanoTime());page=requested;}
        return (int)Math.round(ScrollChrome.step(motion));
    }
    public int wheel(double delta){motion.wheel(delta,stride,System.nanoTime());return page=motion.max()>0&&motion.target()>=motion.max()?(int)Math.ceil(motion.max()/pageStep):(int)(motion.target()/pageStep);}
    public void reset(){motion.snap(0);page=0;}
    public void pageButton(){page=-1;}
    public void bar(GuiGraphicsExtractor g,int x,int y,int height){ScrollChrome.draw(g,motion,x,y,height);}
}
