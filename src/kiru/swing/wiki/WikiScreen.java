package kiru.swing.wiki;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import kiru.swing.hud.UiTheme;
import kiru.swing.stats.StatsScreen.FlatButton;
import kiru.swing.ui.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.input.*;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;


public final class WikiScreen extends Screen {
    private static final String[] CATEGORIES={"tous","pioches","prestiges","minerais","recettes","favoris"};
    private static final String[] LABELS={"Tout","Pioches","Prestiges","Minerais","Recettes","Favoris"};
    private static final String[] WORLDS={"","overworld","nether","end","heavens"};
    private final Screen parent;
    private final WikiCatalog catalog=WikiLibrary.catalog();
    private WikiGeometry box;
    private String query="",category="tous",world="",selected="",paragraphKey="";
    private boolean reading;
    private List<WikiCatalog.Entry> results=List.of();
    private final SmoothScroll list=new SmoothScroll(),detail=new SmoothScroll();
    private final Deque<String> history=new ArrayDeque<>();
    private EditBox search;
    private FlatButton bookmark,calculator,worldButton;
    private record Line(FormattedCharSequence text,int y,int colour,String target){}
    private final List<Line> paragraphs=new ArrayList<>();
    private record Link(int y,int height,String target){}
    private final List<Link> links=new ArrayList<>();
    private int listOffset,detailOffset,detailX,detailWidth,bodyY,bodyHeight,contentHeight;
    public WikiScreen(Screen parent){super(Component.literal("Wiki Minerite"));this.parent=parent;}
    @Override protected void init(){
        box=WikiGeometry.fit(width,height);var b=box;
        int tabW=(b.width()-24)/6;
        for(int i=0;i<CATEGORIES.length;i++){
            String id=CATEGORIES[i];
            var tab=new FlatButton(b.x()+12+i*tabW,b.y()+49,tabW-3,LABELS[i],()->{
                category=id;world="";reading=false;history.clear();list.snap(0);refresh();rebuildWidgets();
            });
            tab.setTooltip(Tooltip.create(Component.literal(LABELS[i])));addRenderableWidget(tab);
        }
        int filterW=category.equals("minerais")?88:0;
        search=addRenderableWidget(new EditBox(font,b.x()+16,b.y()+81,b.width()-36-filterW,17,Component.literal("Rechercher dans le wiki")));
        search.setBordered(false);search.setTextShadow(false);search.setTextColor(UiTheme.TEXT);
        search.setMaxLength(100);search.setHint(Component.literal("Rechercher une pioche, un matériau, un bonus…"));
        search.setValue(query);search.setResponder(value->{query=value;list.snap(0);reading=false;refresh();});
        if(filterW>0)worldButton=addRenderableWidget(new FlatButton(b.x()+b.width()-100,b.y()+78,88,world.isEmpty()?"Tous les mondes":worldLabel(),()->{
            world=WORLDS[(Arrays.asList(WORLDS).indexOf(world)+1)%WORLDS.length];list.snap(0);refresh();worldButton.setMessage(Component.literal(world.isEmpty()?"Tous les mondes":worldLabel()));
        }));
        addRenderableWidget(new FlatButton(b.x()+b.width()-80,b.y()+14,68,"Retour",this::onClose));
        addRenderableWidget(new FlatButton(b.x()+b.width()-80,b.y()+b.height()-29,68,"Source",()->{
            var entry=catalog.entry(selected);kiru.swing.compat.MinecraftAccess.confirmLink(this,entry!=null&&(b.split()||reading)?entry.source():catalog.source);
        }));
        addRenderableWidget(new FlatButton(b.x()+12,b.y()+b.height()-29,68,"Précédent",this::back));
        refresh();
        detailX=b.split()?b.detailX():b.listX();detailWidth=b.split()?b.detailWidth():b.listWidth();
        int actionY=b.listY()+(b.listHeight()<120?22:52);
        bookmark=addRenderableWidget(new FlatButton(detailX+10,actionY,92,"Enregistrer",()->{
            WikiLibrary.toggle(selected);refresh();
        }));
        calculator=addRenderableWidget(new FlatButton(detailX+108,actionY,Math.max(65,detailWidth-118),"Calculateur",()->{
            var entry=catalog.entry(selected);if(entry!=null&&!entry.calculator().isEmpty())minecraft.gui.setScreen(new kiru.swing.craft.CraftScreen(entry.calculator(),this));
        }));
        updateActions();
        kiru.swing.web.WebUi.attachPainted(this,this::webModel,this::webAction,(g,id,x,y,size)->{var entry=catalog.entry(id);if(entry!=null)WikiIcons.draw(g,entry,x,y,size);});
    }
    private com.google.gson.JsonObject webModel(){
        var model=kiru.swing.web.WebUi.page("library","Wiki Minerite","Pioches, prestiges et ressources");model.addProperty("query",query);var nav=new com.google.gson.JsonArray();for(int i=0;i<CATEGORIES.length;i++)nav.add(kiru.swing.web.WebUi.object("id","category:"+CATEGORIES[i],"label",LABELS[i],"selected",category.equals(CATEGORIES[i])));model.add("navigation",nav);var cards=new com.google.gson.JsonArray();for(var entry:results)cards.add(kiru.swing.web.WebUi.object("id",entry.id(),"icon",entry.id(),"label",entry.title(),"help",entry.subtitle(),"selected",selected.equals(entry.id())));model.add("cards",cards);
        var entry=catalog.entry(selected);var sections=new com.google.gson.JsonArray();if(entry!=null){model.addProperty("detailTitle",entry.title());model.addProperty("detailSubtitle",entry.subtitle());for(var section:entry.sections()){var lines=new com.google.gson.JsonArray();for(String line:section.lines()){var ref=catalog.reference(line);lines.add(kiru.swing.web.WebUi.object("label",line,"id",ref==null||ref.id().equals(selected)?"":"entry:"+ref.id()));}sections.add(kiru.swing.web.WebUi.object("title",section.title(),"lines",lines));}}model.add("sections",sections);
        var footer=new com.google.gson.JsonArray();footer.add(kiru.swing.web.WebUi.object("id","back","label","Retour"));footer.add(kiru.swing.web.WebUi.object("id","source","label","Source"));footer.add(kiru.swing.web.WebUi.object("id","bookmark","label",WikiLibrary.favourites().contains(selected)?"Enregistré":"Enregistrer","disabled",entry==null));footer.add(kiru.swing.web.WebUi.object("id","calculator","label","Calculateur","disabled",entry==null||entry.calculator().isEmpty()||minecraft.player==null));if(category.equals("minerais"))footer.add(kiru.swing.web.WebUi.object("id","world","label",world.isEmpty()?"Tous les mondes":worldLabel()));model.add("footer",footer);model.addProperty("status",catalog.sourceName);return model;
    }
    private void webAction(String id,String value){
        if(id.equals("search")){query=value.substring(0,Math.min(100,value.length()));reading=false;refresh();return;}if(id.startsWith("category:")){String next=id.substring(9);if(Arrays.asList(CATEGORIES).contains(next)){category=next;world="";reading=false;refresh();}return;}if(id.startsWith("entry:")){open(id.substring(6),true);return;}
        switch(id){case "back"->onClose();case "source"->{var entry=catalog.entry(selected);kiru.swing.compat.MinecraftAccess.confirmLink(this,entry==null?catalog.source:entry.source());}case "bookmark"->{if(catalog.entry(selected)!=null){WikiLibrary.toggle(selected);refresh();}}case "calculator"->{var entry=catalog.entry(selected);if(entry!=null&&!entry.calculator().isEmpty()&&minecraft.player!=null)minecraft.gui.setScreen(new kiru.swing.craft.CraftScreen(entry.calculator(),this));}case "world"->{world=WORLDS[(Arrays.asList(WORLDS).indexOf(world)+1)%WORLDS.length];refresh();}default->{}}
    }
    private String worldLabel(){return world.equals("end")?"L’End":world.substring(0,1).toUpperCase(Locale.FRANCE)+world.substring(1);}
    private void refresh(){
        results=catalog.search(query,category,world,WikiLibrary.favourites());
        if(results.stream().noneMatch(e->e.id().equals(selected))&&!reading){selected=results.isEmpty()?"":results.getFirst().id();paragraphKey="";detail.snap(0);}
        updateActions();
    }
    private void updateActions(){
        if(bookmark==null)return;
        var entry=catalog.entry(selected);boolean visible=(box.split()||reading)&&entry!=null;
        bookmark.visible=bookmark.active=visible;
        bookmark.setMessage(Component.literal(WikiLibrary.favourites().contains(selected)?"Enregistré":"Enregistrer"));
        calculator.visible=visible&&!entry.calculator().isEmpty();
        calculator.active=calculator.visible&&minecraft.player!=null;
        calculator.setTooltip(Tooltip.create(Component.literal(minecraft.player==null?"Rejoignez un monde pour utiliser vos stockages.":"Choisir cette recette dans le calculateur ; épinglage manuel.")));
    }
    private void open(String id,boolean linked){
        if(catalog.entry(id)==null)return;
        if(linked&&!selected.isEmpty())history.push(selected);
        selected=id;reading=true;paragraphKey="";detail.snap(0);updateActions();
    }
    private void back(){
        if(!history.isEmpty()){open(history.pop(),false);return;}
        if(reading){reading=false;paragraphKey="";refresh();return;}
        minecraft.gui.setScreen(parent);
    }
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
    @Override public boolean isPauseScreen(){return false;}
    @Override public boolean keyPressed(KeyEvent event){
        if(kiru.swing.ui.NativeSearch.shortcut(this,event,search))return true;
        if(event.key()==com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE){if(search.isFocused()&&!query.isEmpty()){search.setValue("");return true;}back();return true;}
        return super.keyPressed(event);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
        var b=box;UiTheme.screen(g,b.x(),b.y(),b.width(),b.height());
        UiTheme.label(g,"Wiki Minerite",b.x()+16,b.y()+14,b.width()-110,1.15f,UiTheme.TEXT,true);
        UiTheme.label(g,"Pioches, prestiges et ressources",b.x()+16,b.y()+33,b.width()-35,.75f,UiTheme.MUTED,false);
        int index=Arrays.asList(CATEGORIES).indexOf(category),tabW=(b.width()-24)/6;
        UiTheme.rounded(g,b.x()+17+index*tabW,b.y()+71,tabW-13,2,UiTheme.ACCENT);
        UiTheme.rounded(g,b.x()+12,b.y()+78,b.width()-24-(category.equals("minerais")?88:0),23,0xFF20242A);
        updateActions();
        if(b.split()||!reading)renderList(g,mx,my);
        if(b.split()||reading)renderDetails(g,mx,my);
        String date=DateTimeFormatter.ofPattern("dd/MM/yyyy").withZone(ZoneId.of("Europe/Paris")).format(Instant.parse(catalog.retrieved));
        String source=WikiLibrary.error.isEmpty()?catalog.sourceName+" · Relevé du "+date+" · Hors ligne":WikiLibrary.error;
        UiTheme.label(g,source,b.x()+88,b.y()+b.height()-22,b.width()-177,.85f,UiTheme.MUTED,false);
        super.extractRenderState(g,mx,my,dt);
    }
    private void renderList(GuiGraphicsExtractor g,int mx,int my){
        var b=box;list.range(results.size()*43,b.listHeight());listOffset=(int)Math.round(ScrollChrome.step(list));
        g.enableScissor(b.listX(),b.listY(),b.listX()+b.listWidth(),b.listY()+b.listHeight());
        try{
            if(results.isEmpty())UiTheme.label(g,category.equals("favoris")?"Aucune fiche enregistrée":"Aucun résultat",b.listX()+8,b.listY()+12,b.listWidth()-16,.85f,UiTheme.MUTED,false);
            for(int i=Math.max(0,listOffset/43);i<Math.min(results.size(),(listOffset+b.listHeight())/43+2);i++){
                var entry=results.get(i);int y=b.listY()+i*43-listOffset;
                boolean hover=inside(mx,my,b.listX(),Math.max(y,b.listY()),b.listWidth(),Math.min(y+39,b.listY()+b.listHeight())-Math.max(y,b.listY()));
                UiTheme.card(g,b.listX(),y,b.listWidth()-5,39,hover?1:0,entry.id().equals(selected),UiTheme.ACCENT);
                if(entry.id().equals(selected))UiTheme.rounded(g,b.listX()+1,y+9,2,20,UiTheme.ACCENT);
                WikiIcons.draw(g,entry,b.listX()+8,y+7,24);
                UiTheme.label(g,entry.title(),b.listX()+39,y+7,b.listWidth()-50,.87f,UiTheme.TEXT,false);
                UiTheme.label(g,entry.subtitle(),b.listX()+39,y+23,b.listWidth()-50,.68f,UiTheme.MUTED,false);
                if(hover)g.setTooltipForNextFrame(Component.literal(entry.title()+"\n"+entry.subtitle()),mx,my);
            }
        }finally{g.disableScissor();}
        ScrollChrome.draw(g,list,b.listX()+b.listWidth()-2,b.listY(),b.listHeight());
    }
    private void renderDetails(GuiGraphicsExtractor g,int mx,int my){
        var entry=catalog.entry(selected);if(entry==null)return;var b=box;
        UiTheme.rounded(g,detailX,b.listY(),detailWidth,b.listHeight(),0xFF191D23);
        if(b.listHeight()>=120){
            WikiIcons.draw(g,entry,detailX+10,b.listY()+6,38);
            UiTheme.label(g,entry.title(),detailX+58,b.listY()+11,detailWidth-68,1,UiTheme.TEXT,true);
            UiTheme.label(g,entry.subtitle(),detailX+58,b.listY()+29,detailWidth-68,.73f,UiTheme.MUTED,false);
        }else UiTheme.label(g,entry.title(),detailX+10,b.listY()+8,detailWidth-20,1,UiTheme.TEXT,true);
        int header=b.listHeight()<120?48:82;
        bodyY=b.listY()+header;bodyHeight=Math.max(1,b.listHeight()-header-6);
        String key=selected+":"+detailWidth;
        if(!paragraphKey.equals(key)){paragraphKey=key;buildParagraphs(entry);}
        detail.range(contentHeight,bodyHeight);detailOffset=(int)Math.round(ScrollChrome.step(detail));
        g.enableScissor(detailX+7,bodyY,detailX+detailWidth-7,bodyY+bodyHeight);
        try{
            for(var line:paragraphs){int y=bodyY+line.y-detailOffset;if(y+font.lineHeight< bodyY||y>=bodyY+bodyHeight)continue;
                g.text(font,line.text,detailX+12,y,line.target.isEmpty()?line.colour:UiTheme.GOLD,false);
            }
            for(var link:links){int y=bodyY+link.y-detailOffset;
                if(inside(mx,my,detailX+9,Math.max(y,bodyY),detailWidth-18,Math.min(y+link.height,bodyY+bodyHeight)-Math.max(y,bodyY))){
                    var target=catalog.entry(link.target);g.setTooltipForNextFrame(Component.literal("Ouvrir : "+target.title()),mx,my);
                }
            }
        }finally{g.disableScissor();}
        ScrollChrome.draw(g,detail,detailX+detailWidth-4,bodyY,bodyHeight);
    }
    private void buildParagraphs(WikiCatalog.Entry entry){
        paragraphs.clear();links.clear();contentHeight=0;
        for(var section:entry.sections()){
            addText(section.title(),UiTheme.MUTED,"");contentHeight+=5;
            for(String fact:section.lines()){
                var reference=catalog.reference(fact);String target=reference==null||reference.id().equals(selected)?"":reference.id();int start=contentHeight;
                addText(fact,UiTheme.TEXT,target);
                if(!target.isEmpty())links.add(new Link(start,contentHeight-start,target));
                contentHeight+=7;
            }
            contentHeight+=10;
        }
        if(entry.target()!=null){
            var next=catalog.entries.stream().filter(e->e.category().equals("pioches")&&e.title().equals("Pioche "+entry.target())).findFirst().orElse(null);
            if(next!=null){int y=contentHeight;addText("Étape suivante : "+next.title(),UiTheme.GOLD,next.id());links.add(new Link(y,contentHeight-y,next.id()));contentHeight+=12;}
        }
        if(!entry.calculator().isEmpty())addText("Le calculateur peut épingler les matériaux de cette recette.",UiTheme.MUTED,"");
        addText("Données du wiki · Les valeurs du serveur font foi.",UiTheme.MUTED,"");
    }
    private void addText(String text,int colour,String target){
        for(var part:font.split(kiru.swing.front.FrontTheme.type(text,false),detailWidth-28)){paragraphs.add(new Line(part,contentHeight,colour,target));contentHeight+=font.lineHeight+4;}
    }
    @Override public boolean mouseClicked(MouseButtonEvent event,boolean twice){
        if(super.mouseClicked(event,twice))return true;
        if(event.button()!=com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT)return false;var b=box;
        if((b.split()||!reading)&&inside(event.x(),event.y(),b.listX(),b.listY(),b.listWidth(),b.listHeight())){
            int i=(int)(event.y()-b.listY()+listOffset)/43;
            if(i>=0&&i<results.size()){history.clear();open(results.get(i).id(),false);}return true;
        }
        if((b.split()||reading)&&inside(event.x(),event.y(),detailX,bodyY,detailWidth,bodyHeight)){
            int y=(int)event.y()-bodyY+detailOffset;
            for(var link:links)if(y>=link.y&&y<link.y+link.height){open(link.target,true);return true;}
        }
        return false;
    }
    @Override public boolean mouseScrolled(double mx,double my,double dx,double dy){
        var b=box;
        if((b.split()||!reading)&&inside(mx,my,b.listX(),b.listY(),b.listWidth(),b.listHeight())){list.wheel(dy,22,System.nanoTime());return true;}
        if((b.split()||reading)&&inside(mx,my,detailX,bodyY,detailWidth,bodyHeight)){detail.wheel(dy,18,System.nanoTime());return true;}
        return super.mouseScrolled(mx,my,dx,dy);
    }
    private static boolean inside(double mx,double my,int x,int y,int w,int h){return h>0&&mx>=x&&mx<x+w&&my>=y&&my<y+h;}
}
