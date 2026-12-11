package kiru.swing.ui;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class ListScroll {
    public final SmoothScroll motion=new SmoothScroll();
    private int page=-1,stride=1,viewport=1,pageStep=1,columns=1;
    public record Position(int firstItem,double rowFraction,boolean atEnd){}
    public int prepare(int requested,int count,int columns,int rowStride,int height){
        this.columns=columns;stride=rowStride;viewport=Math.max(1,height);
        int visibleRows=Math.ceilDiv(viewport,stride);
        int totalRows=Math.ceilDiv(count,columns);
        pageStep=visibleRows*stride;
        // The viewport omits the gap below the last row. Use the same gap for content and viewport.
        int trailingGap=pageStep-viewport;
        motion.range(Math.max(0,totalRows*stride-trailingGap),viewport);
        if(page!=requested){motion.target(requested*(double)pageStep,System.nanoTime());page=requested;}
        return (int)Math.round(ScrollChrome.step(motion));
    }
    public Position position(){
        double row=motion.position()/stride;
        return new Position((int)row*columns,row-(int)row,motion.max()>0 && motion.target()>=motion.max());
    }
    /** Restore after prepare has measured the destination grid, including a change of GUI scale. */
    public int restore(Position position){
        double offset=(position.firstItem()/columns+position.rowFraction())*stride;
        motion.snap(position.atEnd()?motion.max():offset);
        return updatePage();
    }
    public int revealItem(int index){
        int top=(index/columns)*stride;
        double offset=Math.clamp(motion.target(),top+stride-pageStep,top);
        motion.target(offset,System.nanoTime());
        return updatePage();
    }
    private int updatePage(){return page=motion.max()>0&&motion.target()>=motion.max()?(int)Math.ceil(motion.max()/pageStep):(int)(motion.target()/pageStep);}
    public int wheel(double delta){motion.wheel(delta,stride,System.nanoTime());return updatePage();}
    public void reset(){motion.snap(0);page=0;}
    public void pageButton(){page=-1;}
    public void bar(GuiGraphicsExtractor g,int x,int y,int height){ScrollChrome.draw(g,motion,x,y,height);}
}
