package kiru.swing.menus;

import com.mojang.blaze3d.platform.InputConstants;
import kiru.swing.ui.RpgSurfaces;
import kiru.swing.ui.UiOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

final class PurchaseSheet {
    private record Action(int id,Runnable keyboard){}
    private final List<Action> actions=new ArrayList<>();
    private int focus=-1,page,pages=1,offset,maxOffset,held=-1;
    private boolean reading;
    private static final int TEXT=-2,PREVIOUS=-3,NEXT=-4,ORIGINAL=-5,CLOSE=-6;

    void render(ServerMenuView view,GuiGraphicsExtractor g,ChestMenu menu,PurchaseRules.Controls controls,
                int width,int height,int mx,int my,Runnable original,Runnable close){
        actions.clear();
        var product=controls.product();
        if(product==null&&controls.confirm()!=null&&!controls.confirm().item().contains("stained_glass"))product=controls.confirm();
        var confirm=controls.confirm()!=null?controls.confirm():controls.quantity()?product:null;
        var cancel=controls.cancel()!=null?controls.cancel():controls.extras().stream()
            .filter(cell->cell.item().equals("minecraft:arrow")||cell.item().equals("minecraft:barrier")).findFirst().orElse(null);
        var choices=new ArrayList<>(controls.amounts());
        for(var extra:controls.extras())if(extra!=cancel)choices.add(extra);
        Slot source=product==null?null:menu.getSlot(product.slot());
        if(source==null){reading=false;offset=0;}
        var stack=source==null?ItemStack.EMPTY:source.getItem().copy();
        var ui=UiOptions.current;
        int w=Math.min(410,width-12),h=Math.min(height-12,reading?223:choices.isEmpty()?163:199);
        int x=(width-w)/2,y=(height-h)/2,left=x+13,inner=w-26,footer=y+h-33;
        view.marketFrame(g,x,y,w,h);
        view.libraryLabel(g,controls.quantity()?"Choisir la quantité":"Récapitulatif",left,y+14,inner-111,1.22f,ui.text());
        control(view,g,ORIGINAL,x+w-107,y+8,67,22,"Vue originale",original,original,mx,my,false);
        control(view,g,CLOSE,x+w-35,y+8,22,22,"×",close,close,mx,my,false);

        view.libraryTile(g,left,y+37,inner,42,false,false);
        if(source==null)view.libraryLabel(g,"En attente de l’article…",left+9,y+52,inner-18,1,ui.muted());
        else{
            view.item(g,stack,left+8,y+44,1.7f);
            int textWidth=inner-112;
            var mc=Minecraft.getInstance();
            var lines=mc.font.split(RpgSurfaces.clientComponent(stack.getHoverName()),textWidth);
            if(lines.size()>2)view.styled(g,stack.getHoverName(),left+42,y+52,textWidth,1);
            else for(int i=0;i<lines.size();i++)g.text(mc.font,lines.get(i),left+42,y+(lines.size()==1?52:47)+i*11,ui.text(),false);
            control(view,g,TEXT,left+inner-66,y+47,59,21,reading?"‹ Résumé":"Détails",this::toggleText,this::toggleText,mx,my,false);
            if(mx>=left&&mx<left+inner-70&&my>=y+37&&my<y+79)g.setTooltipForNextFrame(mc.font,source.getItem(),mx,my);
        }
        int body=y+88;
        if(reading&&source!=null)drawText(g,stack,left,body,inner,footer-9-body);
        else{
            var prices=PurchaseRules.prices(product,confirm);
            String amount=PurchaseRules.quantityText(product);
            int columns=!prices.unit().isEmpty()&&(!prices.total().isEmpty()||!prices.quoted().isEmpty())?3:2;
            int col=inner/columns;
            fact(view,g,"Quantité",amount.isEmpty()?(stack.isEmpty()?"—":String.valueOf(stack.getCount())):amount,left,body,col);
            int px=left+col;
            if(!prices.unit().isEmpty()){
                fact(view,g,"Prix unitaire",prices.unit(),px,body,col);px+=col;
            }
            if(px<left+inner-col/2){
                String price=!prices.total().isEmpty()?prices.total():prices.quoted();
                fact(view,g,prices.total().isEmpty()?"Prix annoncé":"Total annoncé",price.isEmpty()?"Non indiqué":price,px,body,left+inner-px);
            }
            if(!choices.isEmpty()){
                boolean paging=choices.size()>Math.max(1,inner/55);
                int available=inner-(paging?49:0),capacity=Math.max(1,available/55);
                pages=(choices.size()+capacity-1)/capacity;page=Math.clamp(page,0,pages-1);
                int start=page*capacity,count=Math.min(capacity,choices.size()-start),gap=4;
                int buttonWidth=(available-(count-1)*gap)/count,top=footer-36;
                if(paging)view.libraryLabel(g,"Actions du serveur · "+(page+1)+" / "+pages,left,top-12,inner,.8f,ui.muted());
                for(int i=0;i<count;i++){
                    var cell=choices.get(start+i);
                    var slot=menu.getSlot(cell.slot());
                    serverButton(view,g,slot,source,stack,left+i*(buttonWidth+gap),top,buttonWidth,24,
                        cell.name().isBlank()?slot.getItem().getHoverName().getString():cell.name(),mx,my,false);
                }
                if(paging){
                    if(page>0)control(view,g,PREVIOUS,left+inner-45,top,21,24,"‹",()->movePage(-1),()->movePage(-1),mx,my,false);
                    if(page+1<pages)control(view,g,NEXT,left+inner-21,top,21,24,"›",()->movePage(1),()->movePage(1),mx,my,false);
                }
            }else{pages=1;page=0;}
        }
        g.fill(left,footer-5,left+inner,footer-4,ui.line());
        int bw=(inner-6)/2;
        if(cancel!=null)serverButton(view,g,menu.getSlot(cancel.slot()),null,ItemStack.EMPTY,left,footer,bw,23,controls.cancel()!=null?"Annuler":"Retour",mx,my,false);
        if(confirm!=null)serverButton(view,g,menu.getSlot(confirm.slot()),source,stack,left+inner-bw,footer,bw,23,controls.quantity()?"Acheter":"Confirmer l’achat",mx,my,true);
        if(focus!=-1&&actions.stream().noneMatch(a->a.id()==focus))focus=-1;
    }

    private void fact(ServerMenuView view,GuiGraphicsExtractor g,String title,String value,int x,int y,int w){
        view.libraryLabel(g,title,x,y,w-5,.88f,UiOptions.current.muted());
        view.libraryLabel(g,value,x,y+14,w-5,1.15f,UiOptions.current.text());
    }
    private void serverButton(ServerMenuView view,GuiGraphicsExtractor g,Slot slot,Slot source,ItemStack displayed,
                              int x,int y,int w,int h,String label,int mx,int my,boolean primary){
        var expected=slot.getItem().copy();
        control(view,g,slot.index,x,y,w,h,label,()->view.checkoutAction(slot,expected,source,displayed,false),
            ()->view.checkoutAction(slot,expected,source,displayed,true),mx,my,primary);
        if(mx>=x&&mx<x+w&&my>=y&&my<y+h)g.setTooltipForNextFrame(Minecraft.getInstance().font,slot.getItem(),mx,my);
    }
    private void control(ServerMenuView view,GuiGraphicsExtractor g,int id,int x,int y,int w,int h,String label,
                         Runnable mouse,Runnable keyboard,int mx,int my,boolean primary){
        actions.add(new Action(id,keyboard));
        view.button(g,x,y,w,h,label,mouse,mx,my,primary);
        if(focus==id)g.fill(x+4,y+h-2,x+w-4,y+h-1,UiOptions.current.accentColor());
    }
    private void drawText(GuiGraphicsExtractor g,ItemStack stack,int x,int y,int w,int h){
        var mc=Minecraft.getInstance();
        var lines=new ArrayList<FormattedCharSequence>();
        for(var line:Screen.getTooltipFromItem(mc,stack))lines.addAll(mc.font.split(RpgSurfaces.clientComponent(line),w-9));
        int visible=Math.max(1,h/12);maxOffset=Math.max(0,lines.size()-visible);offset=Math.clamp(offset,0,maxOffset);
        for(int i=offset;i<Math.min(lines.size(),offset+visible);i++)g.text(mc.font,lines.get(i),x,y+(i-offset)*12,UiOptions.current.text(),false);
        if(maxOffset>0){
            int thumb=Math.max(5,h*visible/lines.size()),top=y+(h-thumb)*offset/maxOffset;
            g.fill(x+w-3,y,x+w-1,y+h,UiOptions.current.line());g.fill(x+w-3,top,x+w-1,top+thumb,UiOptions.current.accentColor());
        }
    }
    private void toggleText(){reading=!reading;offset=0;focus=TEXT;actions.clear();}
    private void movePage(int delta){page=Math.clamp(page+delta,0,pages-1);focus=-1;actions.clear();}
    void scroll(double amount){
        if(amount==0)return;
        if(reading)offset=Math.clamp(offset+(amount>0?-2:2),0,maxOffset);
        else if(pages>1)movePage(amount>0?-1:1);
    }
    boolean key(int key){
        if(reading&&key==InputConstants.KEY_ESCAPE){toggleText();return true;}
        if(reading&&(key==InputConstants.KEY_HOME||key==InputConstants.KEY_END)){offset=key==InputConstants.KEY_END?maxOffset:0;return true;}
        if(reading&&(key==InputConstants.KEY_UP||key==InputConstants.KEY_DOWN)){scroll(key==InputConstants.KEY_UP?1:-1);return true;}
        if(!reading&&(key==InputConstants.KEY_PAGEUP||key==InputConstants.KEY_PAGEDOWN)){movePage(key==InputConstants.KEY_PAGEUP?-1:1);return true;}
        if(key==InputConstants.KEY_RETURN||key==InputConstants.KEY_NUMPADENTER||key==InputConstants.KEY_SPACE){
            if(held==-1){held=key;actions.stream().filter(a->a.id()==focus).findFirst().ifPresent(a->a.keyboard().run());}
            return true;
        }
        boolean reverse=key==InputConstants.KEY_LEFT||key==InputConstants.KEY_UP;
        if(!reverse&&key!=InputConstants.KEY_TAB&&key!=InputConstants.KEY_RIGHT&&key!=InputConstants.KEY_DOWN)return false;
        if(!actions.isEmpty()){
            int i=0;while(i<actions.size()&&actions.get(i).id()!=focus)i++;
            focus=actions.get(i==actions.size()?(reverse?actions.size()-1:0):Math.floorMod(i+(reverse?-1:1),actions.size())).id();
        }
        return true;
    }
    void release(int key){if(held==key)held=-1;}
}
