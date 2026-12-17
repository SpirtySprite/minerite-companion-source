package kiru.swing.menus;

import com.mojang.blaze3d.platform.InputConstants;
import kiru.swing.hud.UiTheme;
import kiru.swing.ui.ClientSkin;
import kiru.swing.ui.MenuTransitions;
import kiru.swing.ui.RpgSurfaces;
import kiru.swing.ui.ScrollChrome;
import kiru.swing.ui.SmoothScroll;
import kiru.swing.ui.UiOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.List;

/** Reads the native sell container. All inventory transfers stay with the container screen. */
final class SaleWorkspace {
    private final ChestMenu menu;
    private final int serverSlots;
    private int x,y,width,height,selected=-1,previousSlot=-1,wrappedWidth=-1,readerHeight;
    private final SmoothScroll scroll=new SmoothScroll();
    private int mouseX=Integer.MIN_VALUE,mouseY=Integer.MIN_VALUE;
    private boolean pinned,spaceHeld;
    private ItemStack displayed=ItemStack.EMPTY;
    private List<FormattedCharSequence> title=List.of(),details=List.of();
    private PurchaseRules.Prices prices=new PurchaseRules.Prices("","","");
    SaleWorkspace(ChestMenu menu){this.menu=menu;serverSlots=menu.getRowCount()*9;}
    void size(int screenWidth,int screenHeight){
        width=Math.min(454,screenWidth-12);height=Math.min(screenHeight-6,Math.max(201,menu.getRowCount()*18+126));
        x=(screenWidth-width)/2;y=(screenHeight-height)/2;
        // A resize can put the stationary pointer over a different native slot.
        mouseX=mouseY=Integer.MIN_VALUE;
    }
    int gridX(){return x+width-182;}
    int gridY(){return y+(height-(menu.getRowCount()*18+108))/2;}
    int sideX(){return x+10;}
    int sideWidth(){return width-198;}
    int buttonY(){return y+height-29;}
    boolean inside(double mx,double my){return mx>=x&&mx<x+width&&my>=y&&my<y+height;}
    boolean inReader(double mx,double my){return inside(mx,my)&&mx<gridX()-4;}
    private ItemStack stack(){return selected<0?ItemStack.EMPTY:menu.getSlot(selected).getItem();}
    boolean canPin(){return selected>=0&&(pinned||!stack().isEmpty());}
    String pinLabel(){return pinned?"Libérer la case":"Épingler la case";}
    void togglePin(){if(canPin())pinned=!pinned;}
    void release(int key){if(key==InputConstants.KEY_SPACE)spaceHeld=false;}
    boolean key(int key){
        if(key==InputConstants.KEY_SPACE){
            if(!spaceHeld){togglePin();spaceHeld=true;}
            return true;
        }
        if(key==InputConstants.KEY_HOME||key==InputConstants.KEY_END||key==InputConstants.KEY_PAGEUP||key==InputConstants.KEY_PAGEDOWN){
            double target=switch(key){
                case InputConstants.KEY_HOME->0;
                case InputConstants.KEY_END->scroll.max();
                case InputConstants.KEY_PAGEUP->scroll.target()-readerHeight;
                default->scroll.target()+readerHeight;
            };scroll.target(target,System.nanoTime());return true;
        }
        int step=switch(key){
            case InputConstants.KEY_LEFT,InputConstants.KEY_UP->-1;
            case InputConstants.KEY_RIGHT,InputConstants.KEY_DOWN->1;
            default->0;
        };
        if(step==0)return false;
        int i=selected<0?(step>0?0:menu.slots.size()-1):selected+step;
        for(;i>=0&&i<menu.slots.size();i+=step)if(menu.getSlot(i).hasItem()){
            selected=i;break;
        }
        return true;
    }
    void wheel(double dy){scroll.wheel(dy,11,System.nanoTime());}
    private void refresh(ItemStack stack,int width){
        if(previousSlot==selected&&wrappedWidth==width&&ItemStack.matches(stack,displayed))return;
        var mc=Minecraft.getInstance();
        if(previousSlot!=selected||stack.getItem()!=displayed.getItem()||!stack.getHoverName().equals(displayed.getHoverName()))scroll.snap(0);
        previousSlot=selected;wrappedWidth=width;displayed=stack.copy();
        title=mc.font.split(RpgSurfaces.clientComponent(stack.getHoverName()),width-32);
        var lore=stack.getOrDefault(DataComponents.LORE,ItemLore.EMPTY).lines().stream().map(Component::getString).toList();
        prices=PurchaseRules.prices(new PurchaseRules.Cell(selected,"",stack.getHoverName().getString(),lore),null);
        var lines=new ArrayList<FormattedCharSequence>();
        var tooltip=Screen.getTooltipFromItem(mc,stack);
        for(int i=title.size()>2?0:1;i<tooltip.size();i++)lines.addAll(mc.font.split(RpgSurfaces.clientComponent(tooltip.get(i)),width-6));
        details=lines;
    }
    void draw(GuiGraphicsExtractor g,int mx,int my){
        var ui=UiOptions.current;var mc=Minecraft.getInstance();
        MenuTransitions.bounds(x,y,width,height);
        g.fill(0,0,g.guiWidth(),g.guiHeight(),UiTheme.alpha(0xff000000,(float)ui.dim*.65f));
        boolean web=kiru.swing.web.WebContainers.draw(g,"sale","",x,y,width,height,gridX()-x-4,ui.accentColor(),1,menu,gridX(),gridY(),mx,my);
        if(!web)kiru.swing.ui.RpgSurfaces.window(g,x,y,width,height,ui.accentColor(),1);
        int gx=gridX(),gy=gridY(),occupied=0,under=-1;
        for(var slot:menu.slots){
            int sx=gx+slot.x,sy=gy+slot.y;
            if(slot.index<serverSlots&&slot.hasItem())occupied++;
            if(mx>=sx&&mx<sx+16&&my>=sy&&my<sy+16)under=slot.index;
        }
        if(!pinned&&(selected<0||mouseX!=Integer.MIN_VALUE&&(mouseX!=mx||mouseY!=my))&&under>=0&&menu.getSlot(under).hasItem())selected=under;
        if(selected<0&&occupied>0)for(int i=0;i<serverSlots;i++)if(menu.getSlot(i).hasItem()){selected=i;break;}
        mouseX=mx;mouseY=my;
        label(g,"Vente",gx+7,gy+1,60,1.22f,ui.text());
        label(g,occupied+" / "+serverSlots+" cases",gx+87,gy+2,83,.92f,ui.muted());
        label(g,"Inventaire",gx+7,gy+menu.getRowCount()*18+20,154,.96f,ui.text());
        for(var slot:menu.slots){
            int sx=gx+slot.x-1,sy=gy+slot.y-1;
            if(!web||slot.index==selected)kiru.swing.ui.RpgSurfaces.slot(g,sx,sy,18,slot.getItem(),slot.index==selected||slot.index==under,ui.accentColor());
        }
        int left=sideX(),w=sideWidth();
        if(!web)kiru.swing.ui.RpgSurfaces.landscape(g,left-6,y+2,w+10,height-4,.28f);
        g.fill(gridX()-4,y+9,gridX()-3,y+height-9,ui.line());
        label(g,pinned?"Case épinglée":"Fiche de case",left,y+11,w,1.08f,ui.text());
        var item=stack();
        if(item.isEmpty()){
            scroll.range(0,0);previousSlot=-1;
            label(g,selected<0?"Choisissez un objet":"Case vide",left,y+38,w,1.04f,ui.text());
            paragraph(g,"Survolez une pile ou utilisez les flèches pour lire sa fiche.",left,y+55,w);
            return;
        }
        refresh(item,w);
        int top=y+32;
        g.pose().pushMatrix();g.pose().translate(left,top);g.pose().scale(1.5f,1.5f);g.item(item,0,0);g.pose().popMatrix();
        for(int i=0;i<Math.min(2,title.size());i++)g.text(mc.font,title.get(i),left+30,top+i*11,ui.text(),false);
        String origin=selected<serverSlots?"Vente":"Inventaire";
        label(g,origin+"  ·  × "+item.getCount(),left,top+29,w,.93f,ui.muted());
        int priceY=top+47;
        if(!prices.unit().isEmpty())priceY=price(g,"Prix unitaire",prices.unit(),left,priceY,w);
        if(!prices.total().isEmpty())priceY=price(g,"Total annoncé",prices.total(),left,priceY,w);
        else if(!prices.quoted().isEmpty())priceY=price(g,"Prix annoncé",prices.quoted(),left,priceY,w);
        int body=priceY+7;
        g.fill(left,body-5,left+w,body-4,ui.line());
        readerHeight=Math.max(11,buttonY()-body-4);
        boolean atEnd=scroll.max()>0&&scroll.target()>=scroll.max();
        scroll.range(details.size()*11,readerHeight);
        if(atEnd&&scroll.target()<scroll.max())scroll.target(scroll.max(),System.nanoTime());
        int offset=(int)Math.round(ScrollChrome.step(scroll));
        if(details.isEmpty())label(g,"Aucune autre information",left,body,w,.9f,ui.muted());
        else{
            g.enableScissor(left,body,left+w-4,body+readerHeight);
            for(int i=offset/11;i<Math.min(details.size(),Math.ceilDiv(offset+readerHeight,11));i++)
                g.text(mc.font,details.get(i),left,body+i*11-offset,ui.muted(),false);
            g.disableScissor();
        }
        if(scroll.max()>0){
            int thumb=Math.max(4,readerHeight*readerHeight/(details.size()*11)),ty=body+(int)((readerHeight-thumb)*offset/scroll.max());
            g.fill(left+w-2,body,left+w,body+readerHeight,ui.line());g.fill(left+w-2,ty,left+w,ty+thumb,ui.accentColor());
        }
    }
    private int price(GuiGraphicsExtractor g,String heading,String value,int x,int y,int w){
        label(g,heading,x,y,w,.86f,UiOptions.current.muted());
        label(g,value,x,y+11,w,1.07f,UiOptions.current.text());
        return y+26;
    }
    private void paragraph(GuiGraphicsExtractor g,String text,int x,int y,int w){
        var mc=Minecraft.getInstance();
        for(var line:mc.font.split(RpgSurfaces.clientComponent(Component.literal(text)),w)){
            g.text(mc.font,line,x,y,UiOptions.current.muted(),false);y+=12;
        }
    }
    private void label(GuiGraphicsExtractor g,String text,int x,int y,int w,float scale,int color){
        RpgSurfaces.clientLabel(g,Component.literal(text),x,y,w,scale,color);
    }
}
