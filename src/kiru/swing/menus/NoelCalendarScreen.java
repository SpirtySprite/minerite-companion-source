package kiru.swing.menus;

import com.mojang.blaze3d.platform.InputConstants;
import kiru.swing.hud.UiTheme;
import kiru.swing.modules.NoelCalendar;
import kiru.swing.modules.NoelHolograms;
import kiru.swing.ui.ClientSkin;
import kiru.swing.ui.MenuTransitions;
import kiru.swing.ui.ModuleIdentity;
import kiru.swing.ui.RpgSurfaces;
import kiru.swing.ui.UiOptions;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;
import java.util.ArrayList;
import java.util.List;

/** The journal is local. Minecraft still renders and handles every slot in the open server chest. */
public final class NoelCalendarScreen extends ContainerScreen {
    private static final int COLUMNS=6;
    private int day, x, y, w, h, journalWidth, pad, cellHeight;
    private boolean original, heldViewKey;
    private long copiedUntil;
    private final String[] slotNames;
    private final int[] slotDays;
    private final Component[] numbers=new Component[24];
    private String wrappedCode;
    private List<Component> codeLines=List.of();

    public NoelCalendarScreen(ChestMenu menu, Inventory inventory, Component title){
        super(menu,inventory,title);
        slotNames=new String[menu.getRowCount()*9];
        slotDays=new int[slotNames.length];
        for(int i=0;i<24;i++)numbers[i]=RpgSurfaces.clientComponent(Component.literal(Integer.toString(i+1)));
        var known=NoelCalendar.codes();
        day=1;
        for(int i=1;i<=24;i++)if(known.get(i)!=null){day=i;break;}
    }

    public boolean journalVisible(){return !original&&NoelCalendar.openFor(menu.containerId)&&width>=310&&height>=228;}

    @Override protected void init(){
        super.init();
        w=Math.min(500,width-8);h=Math.min(height-8,Math.max(230,imageHeight+22));
        x=(width-w)/2;y=(height-h)/2;
        journalWidth=w-imageWidth-16;
        pad=journalWidth>=190?14:7;
        cellHeight=journalWidth>=190?24:20;
        wrappedCode=null;
        alignContainer();
    }

    private void alignContainer(){
        leftPos=journalVisible()?x+journalWidth+6:(width-imageWidth)/2;
        topPos=journalVisible()?y+(h-imageHeight)/2:(height-imageHeight)/2;
    }
    private int inner(){return journalWidth-2*pad;}
    private int columnEdge(int col){return x+pad+col*(inner()+3)/COLUMNS;}
    private int rowTop(int row){return y+57+row*(cellHeight+3);}
    private int cellWidth(int col){return columnEdge(col+1)-columnEdge(col)-3;}
    private static boolean inside(double mx,double my,int x,int y,int w,int h){
        return mx>=x&&mx<x+w&&my>=y&&my<y+h;
    }
    private int dayAt(double mx,double my){
        for(int i=0;i<24;i++){
            int col=i%COLUMNS;
            if(inside(mx,my,columnEdge(col),rowTop(i/COLUMNS),cellWidth(col),cellHeight))return i+1;
        }
        return 0;
    }
    private void select(int next){day=Math.clamp(next,1,24);copiedUntil=0;}
    private String code(){return NoelCalendar.codes().getOrDefault(day,"");}
    private void copy(){
        String text=code();
        if(!text.isEmpty()){
            minecraft.keyboardHandler.setClipboard(text);
            copiedUntil=System.nanoTime()+1_300_000_000L;
        }
    }
    private boolean viewButton(double mx,double my){
        return inside(mx,my,leftPos+imageWidth-33,topPos-1,27,15);
    }
    private void toggleView(){original=!original;alignContainer();}
    private void label(GuiGraphicsExtractor g,String text,int lx,int ly,int width,float scale,int color){
        RpgSurfaces.clientLabel(g,Component.literal(text),lx,ly,width,scale,color);
    }
    private void wrapCode(String value){
        if(value.equals(wrappedCode))return;
        wrappedCode=value;
        var lines=new ArrayList<Component>();
        String rest=value.isEmpty()?"À découvrir":value;
        while(!rest.isEmpty()){
            var line=RpgSurfaces.clientComponent(Component.literal(rest));
            int end=font.substrByWidth(line,inner()).getString().length();
            if(end>=rest.length()){lines.add(line);break;}
            end=Math.max(rest.offsetByCodePoints(0,1),end);
            int split=Math.max(rest.lastIndexOf('-',end-1),rest.lastIndexOf(' ',end-1));
            if(split>=0)end=split+1;
            lines.add(RpgSurfaces.clientComponent(Component.literal(rest.substring(0,end).stripTrailing())));
            rest=rest.substring(end).stripLeading();
        }
        codeLines=lines;
    }
    private int refreshSlotDays(int mx,int my){
        int hovered=0;
        for(int i=0;i<slotDays.length;i++){
            var slot=menu.getSlot(i);
            String name=slot.hasItem()?slot.getItem().getHoverName().getString():"";
            if(!name.equals(slotNames[i])){
                slotNames[i]=name;slotDays[i]=name.isEmpty()?0:NoelHolograms.day(name);
            }
            if(inside(mx,my,leftPos+slot.x,topPos+slot.y,16,16))hovered=slotDays[i];
        }
        return hovered;
    }

    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float dt){
        alignContainer();
        if(!journalVisible()){super.extractBackground(g,mx,my,dt);return;}
        var ui=UiOptions.current;
        MenuTransitions.bounds(x,y,w,h);
        g.fill(0,0,width,height,UiTheme.alpha(0xff000000,(float)ui.dim*.65f));
        boolean web=kiru.swing.web.WebContainers.draw(g,"calendar","",x,y,w,h,journalWidth,ui.accentColor(),1,null,0,0,0,0);
        if(!web)kiru.swing.ui.RpgSurfaces.window(g,x,y,w,h,ui.accentColor(),1);
        if(!web)kiru.swing.ui.RpgSurfaces.landscape(g,x+2,y+2,journalWidth-2,h-4,.48f);
        var known=NoelCalendar.codes();
        int count=0;for(int i=1;i<=24;i++)if(known.get(i)!=null&&!known.get(i).isBlank())count++;
        int left=x+pad,area=inner();
        boolean wide=journalWidth>=190;
        if(wide)ModuleIdentity.draw(g,"noel",left,y+11,21);
        int indent=wide?28:0;
        label(g,"Calendrier de Noël",left+indent,y+10,area-indent,wide?1.36f:1.13f,ui.text());
        label(g,count+" / 24 codes",left+indent,y+31,area-indent,.9f,ui.muted());
        UiTheme.roundedRaw(g,left,y+46,area,3,ui.line(),1);
        if(count>0)UiTheme.roundedRaw(g,left,y+46,area*count/24,3,ui.accentColor(),1);
        int hover=dayAt(mx,my),nativeHover=refreshSlotDays(mx,my);
        for(int i=0;i<24;i++){
            int n=i+1,col=i%COLUMNS,cx=columnEdge(col),cy=rowTop(i/COLUMNS),cw=cellWidth(col);
            boolean found=known.get(n)!=null&&!known.get(n).isBlank();
            int color=n==day||n==hover||n==nativeHover?ui.accentColor():ui.line();
            UiTheme.roundedRaw(g,cx,cy,cw,cellHeight,color,4);
            int fill=ui.tint(n==day?ClientSkin.LIBRARY_ACTIVE:ClientSkin.CANVAS);
            UiTheme.roundedRaw(g,cx+1,cy+1,cw-2,cellHeight-2,fill,3);
            var number=numbers[i];
            g.text(font,number,cx+(cw-font.width(number))/2,cy+(cellHeight-9)/2-1,found||n==day?ui.text():ui.muted(),false);
            if(found)g.fill(cx+cw/2-3,cy+cellHeight-4,cx+cw/2+3,cy+cellHeight-2,ui.accentColor());
        }
        String value=known.getOrDefault(day,"");
        int detail=rowTop(4)+4;
        boolean canCopy=!value.isEmpty();
        label(g,"Jour "+day,left,detail,area-(canCopy?49:0),1.04f,ui.text());
        if(canCopy){
            int bx=left+area-47;
            UiTheme.roundedRaw(g,bx,detail-3,47,16,inside(mx,my,bx,detail-3,47,16)?ui.line():ui.tint(ClientSkin.RAISED),4);
            label(g,System.nanoTime()<copiedUntil?"Copié":"Copier",bx+5,detail,39,.9f,ui.text());
        }
        wrapCode(value);
        for(int i=0;i<codeLines.size()&&detail+15+i*11+9<y+h;i++)
            g.text(font,codeLines.get(i),left,detail+15+i*11,canCopy?ui.text():ui.muted(),false);
        if(detail+15+codeLines.size()*11<y+h-22)
            label(g,wide?"Flèches · Choisir un jour":"← →  Choisir",left,y+h-16,area,.85f,ui.muted());
        if(canCopy&&inside(mx,my,left,detail+13,area,y+h-detail-13))
            g.setTooltipForNextFrame(Component.literal(value),mx,my);

        label(g,"Coffre du serveur",leftPos+7,topPos+2,imageWidth-43,1f,ui.text());
        if(inside(mx,my,leftPos+7,topPos,imageWidth-49,14))g.setTooltipForNextFrame(getTitle(),mx,my);
        UiTheme.roundedRaw(g,leftPos+imageWidth-33,topPos-1,27,15,ui.tint(ClientSkin.RAISED),4);
        label(g,"F6",leftPos+imageWidth-26,topPos+2,20,.88f,ui.muted());
        if(viewButton(mx,my))g.setTooltipForNextFrame(Component.literal("Vue originale · F6"),mx,my);
        label(g,"Inventaire",leftPos+7,topPos+menu.getRowCount()*18+20,145,.9f,ui.muted());
        for(var slot:menu.slots){
            int sx=leftPos+slot.x,sy=topPos+slot.y;
            boolean over=inside(mx,my,sx,sy,16,16);
            int slotDay=slot.index<slotDays.length?slotDays[slot.index]:0;
            boolean matching=slotDay!=0&&(slotDay==day||slotDay==hover);
            UiTheme.roundedRaw(g,sx-1,sy-1,18,18,over||matching?ui.accentColor():ui.line(),3);
            UiTheme.roundedRaw(g,sx,sy,16,16,ui.tint(matching?ClientSkin.LIBRARY_ACTIVE:slot.hasItem()?ClientSkin.RAISED:ClientSkin.PANEL),2);
        }
    }
    @Override protected void extractLabels(GuiGraphicsExtractor g,int mx,int my){
        if(!journalVisible())super.extractLabels(g,mx,my);
    }
    @Override protected boolean hasClickedOutside(double mx,double my,int left,int top){
        return journalVisible()?!inside(mx,my,x,y,w,h):super.hasClickedOutside(mx,my,left,top);
    }
    @Override public boolean mouseClicked(MouseButtonEvent event,boolean twice){
        if(journalVisible()&&!((StyledMenuAccess)(Object)this).kiru$styledActive()){
            double mx=event.x(),my=event.y();
            if(event.button()==0&&viewButton(mx,my)){toggleView();return true;}
            if(inside(mx,my,x,y,journalWidth,h)){
                if(event.button()==0){
                    int next=dayAt(mx,my);
                    if(next!=0){
                        select(next);
                        kiru.swing.modules.NoelRedeem.select(menu,next);
                    }
                    else if(inside(mx,my,x+pad+inner()-47,rowTop(4)+1,47,16))copy();
                }
                return true;
            }
        }
        return super.mouseClicked(event,twice);
    }
    @Override public boolean keyPressed(KeyEvent event){
        if(NoelCalendar.openFor(menu.containerId)&&!((StyledMenuAccess)(Object)this).kiru$styledActive()){
            if(event.key()==InputConstants.KEY_F6){
                if(!heldViewKey)toggleView();
                heldViewKey=true;return true;
            }
            if(journalVisible()){
                if(event.hasControlDown()&&event.key()==InputConstants.KEY_C){copy();return true;}
                var options=minecraft.options;
                if(options.keyInventory.matches(event)||options.keySwapOffhand.matches(event)||options.keyDrop.matches(event)
                    ||options.keyPickItem.matches(event))return super.keyPressed(event);
                for(var key:options.keyHotbarSlots)if(key.matches(event))return super.keyPressed(event);
                switch(event.key()){
                    case InputConstants.KEY_LEFT -> select(day-1);
                    case InputConstants.KEY_RIGHT -> select(day+1);
                    case InputConstants.KEY_UP -> select(day-COLUMNS);
                    case InputConstants.KEY_DOWN -> select(day+COLUMNS);
                    case InputConstants.KEY_HOME -> select(1);
                    case InputConstants.KEY_END -> select(24);
                    default -> {return super.keyPressed(event);}
                }
                return true;
            }
        }
        return super.keyPressed(event);
    }
    @Override public boolean keyReleased(KeyEvent event){
        if(event.key()==InputConstants.KEY_F6)heldViewKey=false;
        return super.keyReleased(event);
    }
}
