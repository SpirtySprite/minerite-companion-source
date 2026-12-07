package kiru.swing.ui;
import java.util.LinkedHashMap;
import java.util.ArrayList;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;

public final class WidgetViewport {
    private final LinkedHashMap<AbstractWidget,Integer> widgets=new LinkedHashMap<>();
    private int x,y,width,height;
    public void clear(){widgets.clear();}
    public void add(AbstractWidget widget){widgets.put(widget,widget.getY());}
    public void move(int offset,int x,int y,int width,int height){this.x=x;this.y=y;this.width=width;this.height=height;for(var entry:widgets.entrySet()){var widget=entry.getKey();widget.setY(entry.getValue()-offset);widget.visible=widget.getY()<y+height&&widget.getY()+widget.getHeight()>y;if(!widget.visible)widget.setFocused(false);}}
    public void render(Screen screen,GuiGraphicsExtractor g,int mx,int my,float dt){for(var child:screen.children())if(child instanceof Renderable renderable){boolean clip=widgets.containsKey(child);if(clip)g.enableScissor(x,y,x+width,y+height);renderable.extractRenderState(g,mx,clip&&(my<y||my>=y+height)?-10000:my,dt);if(clip)g.disableScissor();}}
    public boolean click(MouseButtonEvent event,java.util.function.BooleanSupplier normal){
        if(event.x()>=x&&event.x()<x+width&&event.y()>=y&&event.y()<y+height)return normal.getAsBoolean();
        var shown=new ArrayList<AbstractWidget>();for(var widget:widgets.keySet())if(widget.visible){widget.visible=false;shown.add(widget);}try{return normal.getAsBoolean();}finally{shown.forEach(widget->widget.visible=true);}
    }
}
