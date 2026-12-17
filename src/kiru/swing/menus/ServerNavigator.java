package kiru.swing.menus;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.function.Consumer;
import kiru.swing.ui.ModuleIdentity;
import kiru.swing.ui.RpgSurfaces;
import kiru.swing.ui.ScrollChrome;
import kiru.swing.ui.SmoothScroll;
import kiru.swing.ui.UiOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Navigation owns its query and selection independently of the catalogue behind it. */
final class ServerNavigator {
    enum Group {
        ALL("Tout"), MENU("Destinations"), SERVER("Actions serveur"), CLIENT("Vue locale");
        final String label;
        Group(String label){this.label=label;}
    }
    record Route(String label,String context,Slot slot,ItemStack expected,String command,Group group){
        String key(){return slot==null?command:"slot:"+slot.index;}
    }
    private List<Route> all=List.of(),shown=List.of();
    private Group group=Group.ALL;
    private record Place(String key,int index,double inset,boolean atEnd){}
    private final EnumMap<Group,Place> bookmarks=new EnumMap<>(Group.class);
    private String query="";
    private int index,rows=1;
    private int step=26,columns=1;
    private int lines(){return (shown.size()+columns-1)/columns;}
    void vertical(int direction){move(direction*columns);}
    private final SmoothScroll scroll=new SmoothScroll();
    final EditBox field;

    ServerNavigator(EditBox field){this.field=field;}

    void open(List<Route> routes,boolean refresh){
        if(refresh)update();
        Place previous=refresh?place():null;
        if(!refresh){
            bookmarks.clear();group=Group.ALL;query="";field.setValue("");
        }
        all=routes.stream().sorted(Comparator.comparing(Route::group)).toList();
        rebuild(previous);
        field.visible=field.active=true;
        if(!refresh)field.setFocused(true);
    }
    void close(){all=shown=List.of();field.visible=field.active=false;field.setFocused(false);}
    Route selected(){return shown.isEmpty()?null:shown.get(index);}
    void move(int delta){
        index=Math.clamp(index+delta,0,Math.max(0,shown.size()-1));
        reveal(false);
    }
    void page(int direction){
        scroll.target(scroll.target()+direction*rows*step,System.nanoTime());
        move(direction*rows*columns);
    }
    void wheel(double amount){
        if(amount==0||shown.isEmpty())return;
        scroll.wheel(amount,step,System.nanoTime());
        int first=(int)Math.ceil(scroll.target()/step);
        index=Math.clamp(index,first*columns,Math.min(shown.size()-1,(first+rows)*columns-1));
    }
    private void reveal(boolean snap){
        scroll.range(lines()*step,rows*step);
        double top=Math.clamp(scroll.target(),(index/columns-rows+1)*step,index/columns*step);
        if(snap)scroll.snap(top);
        else if(top!=scroll.target())scroll.target(top,System.nanoTime());
    }
    void cycle(int direction){var groups=Group.values();selectGroup(groups[Math.floorMod(group.ordinal()+direction,groups.length)]);}
    private Place place(){
        return selected()==null?null:new Place(selected().key(),index,index/columns*step-scroll.target(),scroll.max()>0&&scroll.target()>=scroll.max());
    }
    private void remember(){if(query.isEmpty()&&selected()!=null)bookmarks.put(group,place());}
    private void selectGroup(Group next){
        if(next==group)return;
        remember();group=next;rebuild(query.isEmpty()?bookmarks.get(group):null);field.setFocused(true);
    }
    void update(){
        String next=MenuRules.normalize(field.getValue());
        if(next.equals(query))return;
        remember();query=next;rebuild(query.isEmpty()?bookmarks.get(group):null);
    }
    private void rebuild(Place place){
        var terms=query.isEmpty()?List.<String>of():Arrays.asList(query.split("\\s+"));
        var matches=new ArrayList<Route>();
        int restored=-1;
        for(var route:all){
            if(group!=Group.ALL&&route.group()!=group)continue;
            String text=MenuRules.normalize(route.label()+" "+route.context()+" "+route.group().label+" "+route.group().name());
            if(!terms.stream().allMatch(text::contains))continue;
            if(place!=null&&route.key().equals(place.key()))restored=matches.size();
            matches.add(route);
        }
        shown=List.copyOf(matches);
        index=restored>=0?restored:Math.clamp(place==null?0:place.index(),0,Math.max(0,shown.size()-1));
        scroll.range(lines()*step,rows*step);
        scroll.snap(place==null?0:place.atEnd()?scroll.max():index/columns*step-place.inset());
        reveal(true);
    }
    void clearQuery(){field.setValue("");field.setFocused(true);update();}

    void draw(ServerMenuView host,GuiGraphicsExtractor g,MenuRules.Layout layout,MenuRules.Kind kind,
              int mx,int my,float dt,Consumer<Route> follow){
        update();
        int w=layout.width();
        int nextColumns=w>=455&&layout.height()>=273?3:1;
        boolean changed=columns!=nextColumns;
        columns=nextColumns;
        step=columns==1?26:70;
        int h=Math.min(layout.height(),columns==1?131+step*Math.clamp(all.size(),2,9):layout.height());
        int x=(g.guiWidth()-w)/2,y=(g.guiHeight()-h)/2,left=x+14,inner=w-28;
        var ui=UiOptions.current;
        host.directoryFrame(g,x,y,w,h);
        ModuleIdentity.draw(g,"servermenus",left,y+13,19);
        host.libraryLabel(g,"Navigation serveur",left+25,y+13,inner-99,1.35f,ui.text());
        host.libraryLabel(g,kiru.swing.i18n.FrenchUI.text(kind.title),left+25,y+30,inner-99,.9f,ui.muted());
        host.button(g,x+w-79,y+12,65,21,"‹ Retour",host::closeNavigation,mx,my,false);
        int fieldWidth=inner-(field.getValue().isEmpty()?0:58);
        host.libraryTile(g,left,y+46,fieldWidth,22,false,field.isFocused());
        ModuleIdentity.draw(g,"zoom",left+6,y+51,12);
        field.setX(left+22);field.setY(y+53);field.setWidth(fieldWidth-29);field.setHeight(12);
        field.extractWidgetRenderState(g,mx,my,dt);
        if(field.isFocused()&&field.getValue().isEmpty())
            host.libraryLabel(g,"Rechercher un menu ou une action…",field.getX()+5,y+53,field.getWidth()-6,.95f,ui.muted());
        if(!field.getValue().isEmpty())host.button(g,left+inner-54,y+46,54,22,"Effacer",this::clearQuery,mx,my,false);
        drawTabs(host,g,left,y+74,inner,mx,my);
        int top=y+100;
        int fitRows=Math.max(1,(h-131)/step);
        if(changed||fitRows!=rows){
            boolean end=scroll.max()>0&&scroll.target()>=scroll.max();
            rows=fitRows;scroll.range(lines()*step,rows*step);
            if(end){scroll.snap(scroll.max());index=Math.max(index,shown.size()-rows*columns);}
            reveal(true);
        }
        int offset=(int)Math.round(ScrollChrome.step(scroll)),first=offset/step,bottom=top+rows*step;
        int rowWidth=inner-(lines()>rows?6:0);
        g.enableScissor(left,top,left+rowWidth,bottom);
        kiru.swing.web.WebContainers.clip(top,bottom);
        for(int i=first*columns;i<Math.min(shown.size(),(first+rows+1)*columns);i++){
            var route=shown.get(i);int ry=top+i/columns*step-offset,aside=Math.min(110,rowWidth/3);
            int hitTop=Math.max(ry,top),hitBottom=Math.min(ry+step-1,bottom);
            if(hitTop>=hitBottom)continue;
            if(columns>1){
                int cx=left+i%columns*(rowWidth+6)/columns,cw=(rowWidth+6)/columns-6;
                hitBottom=Math.min(hitBottom,ry+step-5);
                if(hitBottom<=hitTop)continue;
                boolean hover=mx>=cx&&mx<cx+cw&&my>=hitTop&&my<hitBottom;
                host.libraryTile(g,cx,ry,cw,step-5,i==index,hover);
                if(route.slot()!=null)host.item(g,route.expected(),cx+cw/2-10,ry+7,1.25f);
                else ModuleIdentity.draw(g,route.command().equals("@search")?"zoom":route.group()==Group.CLIENT?"overlay":"servermenus",cx+cw/2-10,ry+7,20);
                host.centeredCaption(g,route.label(),cx+5,ry+32,cw-10,1.06f,ui.text());
                g.fill(cx+1,ry+47,cx+cw-1,ry+48,ui.line());
                host.centeredCaption(g,route.context(),cx+5,ry+52,cw-10,.86f,hover||i==index?ui.accentColor():ui.muted());
                host.routeHit(cx,hitTop,cw,hitBottom-hitTop,()->follow.accept(route),route.slot());
                continue;
            }
            boolean over=mx>=left&&mx<left+rowWidth&&my>=hitTop&&my<hitBottom;
            if(i==index||over)host.libraryTile(g,left,ry,rowWidth,step-1,i==index,over);
            else if(i+1<shown.size())g.fill(left+27,ry+step-2,left+rowWidth,ry+step-1,ui.line());
            if(route.slot()!=null)host.item(g,route.expected(),left+6,ry+4,1f);
            else ModuleIdentity.draw(g,route.command().equals("@search")?"zoom":route.group()==Group.CLIENT?"overlay":"servermenus",left+7,ry+5,14);
            host.libraryLabel(g,route.label(),left+28,ry+8,rowWidth-aside-32,1f,ui.text());
            host.libraryLabel(g,route.context(),left+rowWidth-aside,ry+8,aside-4,.88f,ui.muted());
            host.routeHit(left,hitTop,rowWidth,hitBottom-hitTop,()->follow.accept(route),route.slot());
        }
        g.disableScissor();
        kiru.swing.web.WebContainers.clip(y,y+h);
        ScrollChrome.draw(g,scroll,left+inner-2,top,bottom-top);
        if(shown.isEmpty())host.libraryLabel(g,query.isEmpty()?"Aucune action dans cette rubrique":"Aucun résultat pour cette recherche",left+4,top+7,inner-8,1f,ui.muted());
        g.fill(left,y+h-30,left+inner,y+h-29,ui.line());
        String keys=w>=395?"↑ ↓ Choisir  ·  Entrée Ouvrir  ·  Alt + ← → Rubrique":"↑ ↓ Choisir  ·  Entrée Ouvrir";
        host.libraryLabel(g,keys,left,y+h-19,inner-(lines()>rows?104:60),.88f,ui.muted());
        if(lines()>rows){
            host.button(g,x+w-109,y+h-25,22,18,"‹",()->page(-1),mx,my,false);
            host.libraryLabel(g,(first*columns+1)+"–"+Math.min((first+rows)*columns,shown.size())+" / "+shown.size(),x+w-83,y+h-20,46,.86f,ui.text());
            host.button(g,x+w-36,y+h-25,22,18,"›",()->page(1),mx,my,false);
        }else host.libraryLabel(g,shown.size()+(shown.size()==1?" action":" actions"),left+inner-55,y+h-19,55,.88f,ui.muted());
    }

    private void drawTabs(ServerMenuView host,GuiGraphicsExtractor g,int left,int top,int width,int mx,int my){
        Group[] groups=Group.values();
        int[] labels=new int[groups.length];
        int remaining=width;
        var ui=UiOptions.current;
        for(int i=0;i<groups.length;i++){
            labels[i]=(int)Math.ceil(Minecraft.getInstance().font.width(RpgSurfaces.clientComponent(Component.literal(groups[i].label)))*.92);
            remaining-=labels[i];
        }
        int x=left;
        for(int i=0;i<groups.length;i++){
            Group tab=groups[i];
            int space=remaining/(groups.length-i),w=labels[i]+space-2;
            boolean over=mx>=x&&mx<x+w&&my>=top&&my<top+20;
            if(over||tab==group)host.libraryTile(g,x,top,w,20,tab==group,over);
            if(tab==group)g.fill(x+5,top+19,x+w-5,top+20,ui.accentColor());
            int inset=Math.max(2,(w-labels[i])/2);
            host.libraryLabel(g,tab.label,x+inset,top+6,w-inset,.92f,tab==group?ui.text():ui.muted());
            host.routeHit(x,top,w,20,()->selectGroup(tab),null);
            x+=w+2;remaining-=space;
        }
    }
}
