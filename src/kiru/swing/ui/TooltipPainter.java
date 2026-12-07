package kiru.swing.ui;
import java.util.List;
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
        var contentItem=contentItem(item,mc.level!=null);
        var dossier=ItemDossier.create(font,lines,contentItem);
        int contentWidth=lines.stream().mapToInt(line->line.getWidth(font)).max().orElse(0),contentHeight=lines.stream().mapToInt(line->line.getHeight(font)+3).sum()+3;
        int inset=ClientSkin.PAD;
        int icon=contentItem.isEmpty()?0:16+ClientSkin.GAP;
        int rawWidth=dossier==null?contentWidth+2*inset+icon:dossier.layout.width();
        int rawHeight=dossier==null?2*inset+Math.max(contentHeight,icon>0?16:0):dossier.layout.height();
        int accent=RpgSurfaces.accent(contentItem);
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
            if(dossier!=null)dossier.draw(g,font,contentItem,accent,opacity);
            else{
                RpgSurfaces.frame(g,0,0,rawWidth,rawHeight,accent,opacity);
                if(icon>0)g.item(contentItem,inset,inset);
                int y=inset;
                for(var line:lines){
                    line.extractText(g,font,inset+icon,y);line.extractImage(font,inset+icon,y,contentWidth,contentHeight,g);
                    y+=line.getHeight(font)+3;
                }
            }
        }finally{alpha=1;g.pose().popMatrix();}
        return true;
    }
}
