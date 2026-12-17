package kiru.swing.menus;

import com.mojang.blaze3d.platform.InputConstants;
import kiru.swing.hud.UiTheme;
import kiru.swing.i18n.FrenchItemNames;
import kiru.swing.ui.ClientSkin;
import kiru.swing.ui.MenuTransitions;
import kiru.swing.ui.ModuleIdentity;
import kiru.swing.ui.RpgSurfaces;
import kiru.swing.ui.UiOptions;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.util.FormattedCharSequence;
import java.util.ArrayList;
import java.util.List;

public class RpgStorageScreen<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> {
    private final int rows,accent;
    private final String label;
    private final StorageFinder finder;
    private EditBox search;
    private int x,y,w,h,lastX=Integer.MIN_VALUE,lastY;
    private boolean heldReturn;
    private final ItemStack containerIcon;
    private ItemLore shownLore;
    private String loreQuery;
    private List<FormattedCharSequence> loreLines=List.of();

    public RpgStorageScreen(T menu,Inventory inventory,Component title,int rows,int accent,String label){
        this(menu,inventory,title,rows,accent,label,true);
    }
    protected RpgStorageScreen(T menu,Inventory inventory,Component title,int rows,int accent,String label,boolean findItems){
        super(menu,inventory,title,176,rows*18+114);
        this.rows=rows;this.accent=accent;
        this.label=switch(label){
            case "Ender Chest" -> "Coffre de l’Ender";
            case "Shulker Box" -> "Boîte de Shulker";
            default -> label;
        };
        finder=findItems?new StorageFinder(rows*9):null;
        containerIcon=(menu instanceof ShulkerBoxMenu?Items.SHULKER_BOX:Items.ENDER_CHEST).getDefaultInstance();
    }
    private boolean browserLeft(){return w>=395;}
    private int side(){return browserLeft()?x+10:x+190;}
    private int inner(){return w-201;}
    private int footer(){return y+h-29;}
    private static boolean inside(double mx,double my,int x,int y,int w,int h){
        return mx>=x&&mx<x+w&&my>=y&&my<y+h;
    }
    @Override protected void rebuildWidgets(){
        boolean focused=search!=null&&search.isFocused();
        super.rebuildWidgets();
        if(focused)setFocused(search);
    }
    @Override protected void init(){
        super.init();
        if(finder==null)return;
        w=Math.min(454,width-12);h=Math.min(height-6,Math.max(202,imageHeight+22));
        x=(width-w)/2;y=(height-h)/2;
        leftPos=browserLeft()?x+w-181:x+5;topPos=y+(h-imageHeight)/2;
        lastX=Integer.MIN_VALUE;shownLore=null;
        if(search==null){
            search=new EditBox(font,0,0,100,14,Component.literal("Chercher dans le stockage"));
            search.setResponder(query -> finder.update(menu,query));
            search.setMaxLength(80);search.setBordered(false);search.setTextShadow(false);
            search.setHint(RpgSurfaces.clientComponent(Component.literal("Rechercher…")));
            search.addFormatter((value,index)->RpgSurfaces.clientComponent(Component.literal(value)).getVisualOrderText());
        }
        search.setX(side()+21);search.setY(y+20);search.setWidth(inner()-40);
        search.setTextColor(UiOptions.current.text());
        addRenderableWidget(search);
    }
    private void updateLore(ItemStack stack){
        var lore=stack.getOrDefault(DataComponents.LORE,ItemLore.EMPTY);
        if(lore.equals(shownLore)&&finder.query().equals(loreQuery))return;
        shownLore=lore;loreQuery=finder.query();
        var matching=new ArrayList<Component>();var rest=new ArrayList<Component>();
        for(var line:lore.lines()){
            String text=line.getString();
            if(!text.isBlank())(finder.matchingLine(text)?matching:rest).add(line);
        }
        matching.addAll(rest);
        var lines=new ArrayList<FormattedCharSequence>();
        for(var line:matching)lines.addAll(font.split(RpgSurfaces.clientComponent(line),inner()-16));
        loreLines=lines;
    }
    private void label(GuiGraphicsExtractor g,String text,int lx,int ly,int size,float scale,int color){
        RpgSurfaces.clientLabel(g,Component.literal(text),lx,ly,size,scale,color);
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float dt){
        var ui=UiOptions.current;
        finder.update(menu,search.getValue());
        MenuTransitions.bounds(x,y,w,h);
        g.fill(0,0,width,height,UiTheme.alpha(0xff000000,(float)ui.dim*.65f));
        boolean web=kiru.swing.web.WebContainers.draw(g,browserLeft()?"finder":"storage","",x,y,w,h,browserLeft()?w-186:side()-x-6,accent,1,menu,leftPos,topPos,mx,my);
        if(!web)RpgSurfaces.window(g,x,y,w,h,ui.accentColor(),1);
        if(!web)RpgSurfaces.landscape(g,side()-6,y+2,inner()+12,h-4,.33f);
        int divider=browserLeft()?x+w-186:side()-7;
        g.fill(divider,y+2,divider+1,y+h-2,ui.line());
        int under=-1;
        for(var slot:menu.slots)if(inside(mx,my,leftPos+slot.x,topPos+slot.y,16,16)&&slot.hasItem()){under=slot.index;break;}
        if(!finder.searching()&&under>=0&&under<rows*9&&lastX!=Integer.MIN_VALUE&&(lastX!=mx||lastY!=my))finder.select(under);
        lastX=mx;lastY=my;
        for(var slot:menu.slots){
            int sx=leftPos+slot.x,sy=topPos+slot.y;
            boolean selected=slot.index==finder.selected(),match=finder.searching()&&finder.matches(slot.index);
            if(!web)RpgSurfaces.slot(g,sx-1,sy-1,18,slot.getItem(),selected||match||under==slot.index,accent);
            if(selected||match)g.fill(sx,sy+15,sx+16,sy+16,ui.accentColor());
        }
        drawFinder(g,mx,my,!finder.searching()&&under>=rows*9?under:finder.selected());
    }
    private void drawFinder(GuiGraphicsExtractor g,int mx,int my,int index){
        var ui=UiOptions.current;
        int sx=side(),sw=inner(),top=y+12;
        UiTheme.roundedRaw(g,sx,top,sw,22,search.isFocused()?ui.accentColor():ui.line(),5);
        UiTheme.roundedRaw(g,sx+1,top+1,sw-2,20,ui.tint(ClientSkin.CANVAS),4);
        ModuleIdentity.draw(g,"zoom",sx+5,top+5,12);
        if(inside(mx,my,sx,top,sw,22))g.setTooltipForNextFrame(Component.literal("Ctrl+F · Chercher par nom, identifiant ou description"),mx,my);
        if(!search.getValue().isEmpty())label(g,"×",sx+sw-15,top+5,13,1f,ui.muted());
        String stacks=finder.size()+(finder.size()==1?" pile":" piles");
        label(g,stacks+" · "+finder.quantity()+(finder.quantity()==1?" objet":" objets"),sx,y+42,sw,.93f,ui.muted());
        int cardY=y+60,cardH=footer()-cardY-7;
        UiTheme.roundedRaw(g,sx,cardY,sw,cardH,ui.tint(ClientSkin.CANVAS),6);
        if(index<0){
            if(!finder.searching())g.item(containerIcon,sx+8,cardY+9);
            label(g,finder.searching()?"Aucune pile trouvée":"Stockage vide",sx+8,cardY+(finder.searching()?12:34),sw-16,1f,ui.text());
        }else{
            var stack=menu.getSlot(index).getItem();
            boolean wide=sw>=175;
            int icon=wide?36:22,tx=wide?sx+icon+18:sx+7,ty=wide?cardY+11:cardY+33;
            UiTheme.roundedRaw(g,sx+6,cardY+6,icon+4,icon+4,ui.tint(ClientSkin.RAISED),5);
            g.pose().pushMatrix();g.pose().translate(sx+8,cardY+8);g.pose().scale(icon/16f,icon/16f);
            g.item(stack,0,0);g.pose().popMatrix();
            int textWidth=sx+sw-tx-6;
            var name=RpgSurfaces.clientComponent(stack.has(DataComponents.CUSTOM_NAME)?stack.getHoverName():FrenchItemNames.localize(stack.getHoverName()));
            var lines=font.split(name,textWidth);
            for(int i=0;i<Math.min(lines.size(),2);i++)g.text(font,lines.get(i),tx,ty+11*i,ui.text(),false);
            String position=index<rows*9?"Ligne "+(index/9+1)+" · Case "+(index%9+1):"Inventaire";
            int base=cardY+cardH;
            label(g,"× "+stack.getCount(),wide?tx:sx+icon+17,wide?Math.min(ty+24,base-25):cardY+13,wide?textWidth:sw-icon-23,.94f,ui.text());
            updateLore(stack);
            int loreY=wide?cardY+54:ty+11*Math.min(2,lines.size())+5;
            int visible=Math.max(0,(base-21-loreY)/11);
            if(visible>0&&!loreLines.isEmpty()){
                g.fill(sx+7,loreY-4,sx+sw-7,loreY-3,ui.line());
                for(int i=0;i<Math.min(visible,loreLines.size());i++)
                    g.text(font,loreLines.get(i),sx+7,loreY+i*11,ui.muted(),false);
            }
            label(g,position,sx+7,base-15,sw-14,.87f,ui.muted());
            if(inside(mx,my,sx+6,cardY+6,icon+4,icon+4))g.setTooltipForNextFrame(font,stack,mx,my);
        }
        if(finder.searching()&&finder.size()==0){
            UiTheme.roundedRaw(g,sx,footer(),sw,19,ui.tint(ClientSkin.RAISED),5);
            label(g,"Effacer la recherche",sx+6,footer()+5,sw-12,.87f,ui.text());
        }else{
            int countWidth=sw-52;
            var count=RpgSurfaces.clientComponent(Component.literal(finder.position()+" / "+finder.size()));
            g.text(font,count,sx+26+(countWidth-font.width(count))/2,footer()+5,ui.muted(),false);
            arrow(g,sx,"‹",mx,my);arrow(g,sx+sw-23,"›",mx,my);
        }
    }
    private void arrow(GuiGraphicsExtractor g,int bx,String text,int mx,int my){
        var ui=UiOptions.current;
        UiTheme.roundedRaw(g,bx,footer(),23,19,inside(mx,my,bx,footer(),23,19)?ui.line():ui.tint(ClientSkin.RAISED),5);
        label(g,text,bx+8,footer()+4,12,1f,finder.size()>1?ui.text():ui.muted());
        if(finder.size()>1&&inside(mx,my,bx,footer(),23,19))
            g.setTooltipForNextFrame(Component.literal(bx==side()?"Pile précédente · ↑ dans la recherche":"Pile suivante · ↓ dans la recherche"),mx,my);
    }
    @Override protected void extractLabels(GuiGraphicsExtractor g,int mx,int my){
        var ui=UiOptions.current;
        String count=finder.occupied()+" / "+(rows*9);
        int capacityWidth=font.width(RpgSurfaces.clientComponent(Component.literal(count)));
        g.pose().pushMatrix();g.pose().translate(8,0);g.pose().scale(.8f,.8f);g.item(containerIcon,0,0);g.pose().popMatrix();
        label(g,label,24,2,139-capacityWidth,1.04f,ui.text());
        label(g,count,170-capacityWidth,3,capacityWidth+1,1f,ui.muted());
        g.fill(8,15,170,16,ui.line());
        if(finder.occupied()>0)g.fill(8,15,8+162*finder.occupied()/(rows*9),16,accent);
        label(g,"Inventaire",8,rows*18+20,156,.95f,ui.muted());
    }
    @Override protected boolean hasClickedOutside(double mx,double my,int left,int top){
        return !inside(mx,my,x,y,w,h);
    }
    @Override public boolean mouseClicked(MouseButtonEvent e,boolean twice){
        if(finder!=null&&inside(e.x(),e.y(),side()-6,y,inner()+17,h)){
            if(e.button()!=0)return true;
            if(inside(e.x(),e.y(),side(),y+12,inner(),22)){
                setFocused(search);
                if(e.x()>=side()+inner()-19&&!search.getValue().isEmpty())search.setValue("");
                else search.mouseClicked(e,twice);
            }else if(inside(e.x(),e.y(),side(),footer(),inner(),19)){
                finder.update(menu,search.getValue());
                if(finder.searching()&&finder.size()==0){search.setValue("");setFocused(search);}
                else if(e.x()<side()+23)finder.move(-1);
                else if(e.x()>=side()+inner()-23)finder.move(1);
            }
            return true;
        }
        if(search!=null&&search.isFocused())setFocused(null);
        return super.mouseClicked(e,twice);
    }
    @Override public boolean keyPressed(KeyEvent e){
        if(finder!=null){
            if(e.hasControlDown()&&e.key()==InputConstants.KEY_F){finder.update(menu,search.getValue());setFocused(search);return true;}
            if(search.isFocused()){
                switch(e.key()){
                    case InputConstants.KEY_ESCAPE -> {if(search.getValue().isEmpty())setFocused(null);else search.setValue("");}
                    case InputConstants.KEY_UP,InputConstants.KEY_DOWN -> {finder.update(menu,search.getValue());finder.move(e.key()==InputConstants.KEY_UP?-1:1);}
                    case InputConstants.KEY_RETURN,InputConstants.KEY_NUMPADENTER -> {
                        if(!heldReturn){finder.update(menu,search.getValue());finder.move(e.hasShiftDown()?-1:1);heldReturn=true;}
                    }
                    default -> search.keyPressed(e);
                }
                return true;
            }
        }
        return super.keyPressed(e);
    }
    @Override public boolean keyReleased(KeyEvent e){
        if(e.key()==InputConstants.KEY_RETURN||e.key()==InputConstants.KEY_NUMPADENTER)heldReturn=false;
        return super.keyReleased(e);
    }
}
