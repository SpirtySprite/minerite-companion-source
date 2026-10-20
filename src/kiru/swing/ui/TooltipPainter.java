package kiru.swing.ui;
import java.util.List;
import kiru.swing.hud.UiTheme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.world.item.ItemStack;

 
public final class TooltipPainter {
    private static ItemStack item=ItemStack.EMPTY;private static long changed,lastSeen;private static String previous="";
    public static float alpha=1;
    private static TooltipGeometry.Rect anchor;
    public static void anchor(int x,int y,int width,int height){anchor=new TooltipGeometry.Rect(x,y,width,height);}
    public static void item(ItemStack stack){item=stack==null?ItemStack.EMPTY:stack;}
     
    public static ItemStack contentItem(ItemStack candidate,boolean inWorld){return !inWorld||candidate==null||candidate.isEmpty()?ItemStack.EMPTY:candidate;}
    public static String itemLabel(ItemStack stack){return stack==null||stack.isEmpty()?"":stack.getHoverName().getString();}
    public static void resetItem(){item=ItemStack.EMPTY;anchor=null;}
    public static boolean draw(GuiGraphicsExtractor g,Font font,List<ClientTooltipComponent> lines,int mx,int my){
        var mc=Minecraft.getInstance();var screen=mc.gui.screen();
        if(!UiOptions.current.styledTooltips||screen==null||screen instanceof net.minecraft.client.gui.screens.ChatScreen||lines.isEmpty())return false;
        int contentWidth=lines.stream().mapToInt(line->line.getWidth(font)).max().orElse(0),contentHeight=lines.stream().mapToInt(line->line.getHeight(font)+3).sum()+3;
        var contentItem=contentItem(item,mc.level!=null);
        int icon=contentItem.isEmpty()?0:25,rawWidth=contentWidth+20+icon,rawHeight=Math.max(contentHeight+16,icon>0?38:0);
        float scale=Math.min(1,Math.min((g.guiWidth()-12f)/rawWidth,(g.guiHeight()-12f)/rawHeight));
        int width=(int)Math.ceil(rawWidth*scale),height=(int)Math.ceil(rawHeight*scale);
        var source=new TooltipGeometry.Rect(mx-2,my-2,4,4);String key=System.identityHashCode(screen)+":"+contentWidth+":"+contentHeight+":"+itemLabel(contentItem);
        for(var child:screen.children())if(child instanceof AbstractWidget widget&&widget.isMouseOver(mx,my)){source=new TooltipGeometry.Rect(widget.getX(),widget.getY(),widget.getWidth(),widget.getHeight());key+="/"+widget.getMessage().getString();break;}
        if(mx<0&&screen.getFocused() instanceof AbstractWidget widget)source=new TooltipGeometry.Rect(widget.getX(),widget.getY(),widget.getWidth(),widget.getHeight());
        if(screen instanceof TooltipSource nativeSource&&nativeSource.companion$tooltipSource()!=null)source=nativeSource.companion$tooltipSource();
        if(anchor!=null)source=anchor;
        var box=TooltipGeometry.place(g.guiWidth(),g.guiHeight(),width,height,mx,my,source);
        long now=System.nanoTime();if(!key.equals(previous)||now-lastSeen>100_000_000L){previous=key;changed=now;}lastSeen=now;
        float opacity=UiOptions.current.animations&&UiOptions.current.controlAnimations?(float)MotionCurve.ease((now-changed)/110_000_000.0):1;
        alpha=Math.max(1/255f,opacity);
        g.nextStratum();g.pose().pushMatrix();
        try{
            if(ShulkerPreview.active(screen))g.pose().identity();
            g.pose().translate(box.x(),box.y());g.pose().scale(scale,scale);
            UiTheme.shadow(g,0,0,rawWidth,rawHeight,opacity);UiTheme.rounded(g,0,0,rawWidth,rawHeight,UiTheme.alpha(UiTheme.LINE,opacity));UiTheme.rounded(g,1,1,rawWidth-2,rawHeight-2,UiTheme.alpha(0xFF171B22,opacity));
            if(icon>0){UiTheme.rounded(g,7,8,22,22,UiTheme.alpha(0xFF252B34,opacity));g.item(contentItem,10,11);}
            int y=9;
            for(int i=0;i<lines.size();i++){var line=lines.get(i);line.extractText(g,font,10+icon,y);line.extractImage(font,10+icon,y,contentWidth,contentHeight,g);y+=line.getHeight(font)+3;if(i==0&&lines.size()>1){g.fill(10+icon,y-1,rawWidth-10,y,UiTheme.alpha(UiTheme.LINE,opacity*.6f));y+=3;}}
        }finally{alpha=1;g.pose().popMatrix();}
        return true;
    }
}
