package kiru.swing.update;

import java.util.*;
import kiru.swing.hud.UiTheme;
import kiru.swing.front.FrontTheme;
import kiru.swing.stats.StatsScreen.FlatButton;
import kiru.swing.ui.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

public final class PatchNotesScreen extends Screen {
    private record Line(FormattedCharSequence text,int gap,boolean heading){}
    private final Screen parent;private String channel="all",selected="";private int page,x,y,w,h,sidebar,detailX,detailWidth;
    private List<PatchNotesCatalog.Release> source=List.of(),filtered=List.of();private final List<Line> lines=new ArrayList<>();
    private final SmoothScroll scroll=new SmoothScroll();
    public PatchNotesScreen(Screen parent){super(Component.literal("Notes de version"));this.parent=parent;}
    @Override protected void init(){
        source=PatchNotesService.releases();filtered=PatchNotesCatalog.filter(source,channel);PatchNotesService.refresh();
        w=Math.min(820,width-24);h=Math.min(490,height-24);x=(width-w)/2;y=(height-h)/2;sidebar=w>=560?190:0;detailX=x+16+(sidebar>0?sidebar+12:0);detailWidth=w-32-(sidebar>0?sidebar+12:0);
        if(filtered.stream().noneMatch(r->r.version().equals(selected)))selected=filtered.isEmpty()?"":filtered.getFirst().version();
        String[] labels={"Toutes","Stables","Bêtas"},channels={"all","stable","beta"};
        for(int i=0;i<3;i++){String target=channels[i];addRenderableWidget(new FlatButton(x+16+i*84,y+48,78,labels[i],()->{channel=target;page=0;scroll.snap(0);rebuildWidgets();}));}
        int count=Math.max(1,(h-120)/46);page=Math.clamp(page,0,Math.max(0,(filtered.size()-1)/count));
        if(sidebar>0){
            for(int i=page*count;i<Math.min(filtered.size(),(page+1)*count);i++){var entry=filtered.get(i);addRenderableWidget(new VersionButton(x+16,y+82+(i-page*count)*46,sidebar,entry));}
            if(filtered.size()>count){addRenderableWidget(new FlatButton(x+16,y+h-30,28,"<",()->{page=Math.max(0,page-1);rebuildWidgets();}));addRenderableWidget(new FlatButton(x+50,y+h-30,28,">",()->{page=Math.min((filtered.size()-1)/count,page+1);rebuildWidgets();}));}
        }else{
            addRenderableWidget(new FlatButton(x+16,y+78,w-32,selected.isEmpty()?"Aucune version":selected+" · version suivante",()->{if(filtered.isEmpty())return;int index=0;for(int i=0;i<filtered.size();i++)if(filtered.get(i).version().equals(selected))index=i;selected=filtered.get((index+1)%filtered.size()).version();scroll.snap(0);rebuildWidgets();}));
        }
        addRenderableWidget(new FlatButton(x+w-88,y+h-30,72,"Retour",this::onClose));buildLines();
        kiru.swing.web.WebUi.attach(this,this::webModel,this::webAction);
    }
    private com.google.gson.JsonObject webModel(){
        var model=kiru.swing.web.WebUi.page("library","Notes de version","Les nouveautés de votre Companion");var nav=new com.google.gson.JsonArray();for(String[] option:new String[][]{{"all","Toutes"},{"stable","Stables"},{"beta","Bêtas"}})nav.add(kiru.swing.web.WebUi.object("id","channel:"+option[0],"label",option[1],"selected",channel.equals(option[0])));model.add("navigation",nav);var cards=new com.google.gson.JsonArray();for(var entry:filtered)cards.add(kiru.swing.web.WebUi.object("id",entry.version(),"label",entry.version(),"help",(entry.beta()?"Bêta":"Stable")+" · "+entry.date(),"selected",selected.equals(entry.version())));model.add("cards",cards);var sections=new com.google.gson.JsonArray();var entry=release();if(entry!=null){model.addProperty("detailTitle",entry.title());model.addProperty("detailSubtitle",entry.summary());for(var section:entry.sections()){var items=new com.google.gson.JsonArray();for(String item:section.items())items.add(kiru.swing.web.WebUi.object("label",item,"id",""));sections.add(kiru.swing.web.WebUi.object("title",section.title(),"lines",items));}}model.add("sections",sections);var footer=new com.google.gson.JsonArray();footer.add(kiru.swing.web.WebUi.object("id","back","label","Retour"));model.add("footer",footer);return model;
    }
    private void webAction(String id,String value){if(id.equals("back")){onClose();return;}if(id.startsWith("channel:")){String next=id.substring(8);if(java.util.Set.of("all","stable","beta").contains(next)){channel=next;rebuildWidgets();}return;}if(id.startsWith("entry:")){String version=id.substring(6);if(filtered.stream().anyMatch(r->r.version().equals(version)))selected=version;}}
    private PatchNotesCatalog.Release release(){return filtered.stream().filter(r->r.version().equals(selected)).findFirst().orElse(null);}
    private void wrap(String text,boolean heading){for(var line:font.split(FrontTheme.type(text,heading),detailWidth-24))lines.add(new Line(line,heading?20:15,heading));}
    private void buildLines(){
        lines.clear();var entry=release();if(entry==null)return;
        wrap(entry.summary(),false);lines.add(new Line(FormattedCharSequence.EMPTY,12,false));
        for(var section:entry.sections()){wrap(section.title(),true);for(String item:section.items())wrap("• "+item,false);lines.add(new Line(FormattedCharSequence.EMPTY,10,false));}
    }
    @Override public void tick(){if(source!=PatchNotesService.releases())rebuildWidgets();}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
        UiTheme.screen(g,x,y,w,h);UiTheme.label(g,"Notes de version",x+16,y+15,w-32,1.3f,UiTheme.TEXT,true);
        UiTheme.rounded(g,x+16+(channel.equals("all")?0:channel.equals("stable")?84:168),y+71,78,2,UiTheme.ACCENT);
        var entry=release();int top=y+(sidebar>0?82:106);
        if(entry==null){UiTheme.label(g,channel.equals("stable")?"Aucune version stable publiée pour le moment.":"Aucune note de version disponible.",detailX,top+20,detailWidth,.95f,UiTheme.MUTED,false);}
        else{
            UiTheme.label(g,entry.version()+"  ·  "+(entry.beta()?"BÊTA":"STABLE")+"  ·  "+entry.date(),detailX,top,detailWidth,.85f,entry.beta()?0xFFD8B274:UiTheme.ACCENT,false);
            UiTheme.label(g,entry.title(),detailX,top+22,detailWidth,1.12f,UiTheme.TEXT,true);UiTheme.rule(g,detailX,top+46,detailWidth);
            int bodyY=top+61,bodyHeight=Math.max(20,y+h-44-bodyY),total=lines.stream().mapToInt(Line::gap).sum();scroll.range(total,bodyHeight);int offset=(int)ScrollChrome.step(scroll);
            g.enableScissor(detailX,bodyY,detailX+detailWidth,bodyY+bodyHeight);int cursor=bodyY-offset;
            for(var line:lines){if(cursor+line.gap>bodyY&&cursor<bodyY+bodyHeight)g.text(font,line.text,detailX+4,cursor,line.heading?UiTheme.TEXT:UiTheme.MUTED,false);cursor+=line.gap;}
            g.disableScissor();ScrollChrome.draw(g,scroll,detailX+detailWidth-3,bodyY,bodyHeight);
        }
        super.extractRenderState(g,mx,my,dt);
    }
    @Override public boolean mouseScrolled(double mx,double my,double dx,double dy){return mx>=detailX&&mx<detailX+detailWidth&&my>=y+82&&my<y+h-38&&scroll.wheel(dy,42,System.nanoTime());}
    private final class VersionButton extends Button {
        private final PatchNotesCatalog.Release entry;
        VersionButton(int x,int y,int w,PatchNotesCatalog.Release entry){super(x,y,w,40,Component.literal(entry.version()),b->{selected=entry.version();scroll.snap(0);rebuildWidgets();},DEFAULT_NARRATION);this.entry=entry;}
        @Override protected void extractContents(GuiGraphicsExtractor g,int mx,int my,float dt){
            UiTheme.card(g,getX(),getY(),getWidth(),40,isHoveredOrFocused()?1:0,selected.equals(entry.version()),UiTheme.ACCENT);
            UiTheme.label(g,entry.version(),getX()+10,getY()+7,getWidth()-20,.95f,UiTheme.TEXT,true);
            UiTheme.label(g,(entry.beta()?"Bêta":"Stable")+" · "+entry.date(),getX()+10,getY()+25,getWidth()-20,.8f,UiTheme.MUTED,false);
        }
    }
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
    @Override public boolean isPauseScreen(){return false;}
}
