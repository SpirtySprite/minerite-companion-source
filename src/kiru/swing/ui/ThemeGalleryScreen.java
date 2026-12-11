package kiru.swing.ui;

import java.util.*;
import kiru.swing.hud.*;
import kiru.swing.front.FrontTheme;
import kiru.swing.stats.StatsScreen.FlatButton;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;


public final class ThemeGalleryScreen extends Screen {
    private static final String[] TABS={"Thèmes","Dispositions","Cartes","HUD"};
    private final Screen parent;
    private int x,y,w,h,columns,rows,page,tab;
    private final ListScroll scroll=new ListScroll();
    private final WidgetViewport viewport=new WidgetViewport();
    public ThemeGalleryScreen(Screen parent){this(parent,0);}
    public ThemeGalleryScreen(Screen parent,int tab){super(Component.literal("Atelier d’apparence"));this.parent=parent;this.tab=Math.clamp(tab,0,3);}
    private int count(){return tab==0?UiOptions.Theme.values().length:tab==1?UiOptions.Layout.values().length:SurfaceStyle.choices().size();}
    private String name(int index){
        if(tab==0){var palette=new UiOptions();palette.theme=UiOptions.Theme.values()[index];return palette.themeName();}
        return tab==1?UiOptions.layoutName(UiOptions.Layout.values()[index]):SurfaceStyle.choices().get(index).label();
    }
    private boolean selected(int index){return switch(tab){case 0->UiOptions.current.theme==UiOptions.Theme.values()[index];case 1->UiOptions.current.layout==UiOptions.Layout.values()[index];case 2->UiOptions.current.cardStyle==SurfaceStyle.choices().get(index);default->HudLayout.settings.style==SurfaceStyle.choices().get(index);};}
    private void apply(int index){
        if(tab==0){UiOptions.current.theme=UiOptions.Theme.values()[index];UiOptions.current.accent=UiOptions.current.defaultAccent();}
        else if(tab==1)UiOptions.current.layout=UiOptions.Layout.values()[index];
        else if(tab==2)UiOptions.current.cardStyle=SurfaceStyle.choices().get(index);
        else {HudLayout.settings.style=SurfaceStyle.choices().get(index);HudLayout.save();}
        InterfaceTheme.save();rebuildWidgets();
    }
    @Override protected void init(){
        var b=ThemeGalleryGeometry.fit(width,height);x=b.x();y=b.y();w=b.width();h=b.height();columns=b.columns();rows=b.rows();
        int capacity=columns*rows;page=Math.clamp(page,0,(count()-1)/capacity);viewport.clear();
        int tabW=(w-32)/4;
        for(int i=0;i<4;i++){int at=i;addRenderableWidget(new FlatButton(x+16+i*tabW,y+45,tabW-4,TABS[i],()->{tab=at;page=0;scroll.reset();rebuildWidgets();}));}
        for(int i=0;i<count();i++)viewport.add(addRenderableWidget(new PreviewCard(b.cardX(i),b.cardY(i),b.cardWidth(),i)));
        addRenderableWidget(new FlatButton(x+16,y+h-30,72,"Retour",this::onClose));
        if(count()>capacity){
            addRenderableWidget(new FlatButton(x+w-72,y+h-30,24,"<",()->{scroll.pageButton();page=Math.max(0,page-1);rebuildWidgets();}));
            addRenderableWidget(new FlatButton(x+w-40,y+h-30,24,">",()->{scroll.pageButton();page=Math.min((count()-1)/capacity,page+1);rebuildWidgets();}));
        }
        kiru.swing.web.WebUi.attach(this,this::webModel,(id,value)->{if(id.equals("back")){onClose();return;}if(id.startsWith("tab:")){int at=Integer.parseInt(id.substring(4));if(at>=0&&at<4){tab=at;rebuildWidgets();}}else if(id.startsWith("apply:")){int at=Integer.parseInt(id.substring(6));if(at>=0&&at<count())apply(at);}});
    }
    private com.google.gson.JsonObject webModel(){var model=kiru.swing.web.WebUi.page("gallery","Atelier d’apparence","Une interface qui vous ressemble");model.addProperty("galleryTab",tab);var nav=new com.google.gson.JsonArray();for(int i=0;i<TABS.length;i++)nav.add(kiru.swing.web.WebUi.object("id","tab:"+i,"label",TABS[i],"selected",tab==i));model.add("navigation",nav);var cards=new com.google.gson.JsonArray();for(int i=0;i<count();i++){var palette=new UiOptions();palette.theme=tab==0?UiOptions.Theme.values()[i]:UiOptions.current.theme;cards.add(kiru.swing.web.WebUi.object("id","apply:"+i,"label",name(i),"selected",selected(i),"background",String.format("#%06x",palette.tint(0xFF15171D)&0xFFFFFF),"ink",String.format("#%06x",palette.text()&0xFFFFFF),"accent",tab==0?palette.defaultAccent():UiOptions.current.accent,"style",tab>=2?SurfaceStyle.choices().get(i).name():"SOLID","mode",tab==1?UiOptions.Layout.values()[i].name():"STANDARD","help",tab==1?UiOptions.layoutHelp(UiOptions.Layout.values()[i]):""));}model.add("cards",cards);var footer=new com.google.gson.JsonArray();footer.add(kiru.swing.web.WebUi.object("id","back","label","Retour"));model.add("footer",footer);return model;}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
        UiTheme.screen(g,x,y,w,h);UiTheme.label(g,"Atelier d’apparence",x+16,y+13,w-32,1.25f,UiTheme.TEXT,true);
        String help=switch(tab){case 0->"Couleurs des menus · les raretés du serveur gardent leurs couleurs";case 1->"Huit façons d’organiser le hub de modules";case 2->"Surface des cartes · indépendante du thème et de la disposition";default->"Style global du HUD · chaque panneau peut avoir son propre style";};
        UiTheme.label(g,help,x+16,y+31,w-32,.8f,UiTheme.MUTED,false);
        int tabW=(w-32)/4;SelectionPill.draw(g,this,"tabs",x+16+tab*tabW,y+45,tabW-4,20);
        int offset=scroll.prepare(page,count(),columns,108,rows*108-12);
        viewport.move(offset,x+16,y+78,w-32,rows*108-12);viewport.render(this,g,mx,my,dt);scroll.bar(g,x+w-17,y+78,rows*108-12);
        String active=tab==0?UiOptions.current.themeName():tab==1?UiOptions.current.layoutName():tab==2?UiOptions.current.cardStyle.label():HudLayout.settings.style.label();
        UiTheme.label(g,"Actif : "+active,x+104,y+h-23,w-192,.8f,UiTheme.MUTED,false);
    }
    private final class PreviewCard extends Button {
        private final int index;
        PreviewCard(int x,int y,int w,int index){super(x,y,w,96,Component.literal(name(index)),b->apply(index),DEFAULT_NARRATION);this.index=index;
            setTooltip(Tooltip.create(Component.literal(tab==1?UiOptions.layoutHelp(UiOptions.Layout.values()[index]):tab==3&&SurfaceStyle.choices().get(index)==SurfaceStyle.TEXT?"Aucun fond, contour, carte interne ou barre décorative ; ombre portée sur le texte.":name(index))));}
        @Override protected void extractContents(GuiGraphicsExtractor g,int mx,int my,float dt){
            int x=getX(),y=getY(),w=getWidth();boolean active=selected(index);
            var palette=new UiOptions();palette.theme=tab==0?UiOptions.Theme.values()[index]:UiOptions.current.theme;palette.accent=tab==0?palette.defaultAccent():UiOptions.current.accent;
            UiTheme.roundedRaw(g,x,y,w,96,active?UiTheme.ACCENT:UiTheme.LINE);
            UiTheme.roundedRaw(g,x+1,y+1,w-2,94,palette.tint(0xFF15171D));
            FrontTheme.fit(g,name(index),x+10,y+9,w-34,.95f,palette.text(),true);
            if(active)UiTheme.icon(g,"check",x+w-22,y+9,12,palette.text());
            if(tab==1){drawLayout(g,x+10,y+31,w-20,55,UiOptions.Layout.values()[index]);return;}
            if(tab>=2){

                for(int i=0;i<5;i++)g.fill(x+10+i*(w-20)/5,y+31,x+10+(i+1)*(w-20)/5,y+86,palette.tint(i%2==0?0xFF24272E:0xFF1B1E24));
                SurfacePainter.draw(g,x+15,y+36,w-30,44,SurfaceStyle.choices().get(index),UiTheme.ACCENT,0,false,1);
            }else UiTheme.roundedRaw(g,x+10,y+31,w-20,55,palette.tint(0xFF262A32));
            FrontTheme.fit(g,tab==3?"Session de minage":"Objectifs de pioche",x+22,y+43,w-44,.85f,palette.text(),false);
            FrontTheme.fit(g,tab==3?"18,94k$   ·   12:34":"3 / 6 objectifs terminés",x+22,y+63,w-44,.85f,tab==0?palette.accentColor():UiTheme.MUTED,false);
        }
    }
    private static void drawLayout(GuiGraphicsExtractor g,int x,int y,int w,int h,UiOptions.Layout mode){
        var geometry=HubGeometry.fit(900,540,mode);
        if(geometry.index()){
            int bar=Math.min(w/6,24);
            for(int i=0;i<4;i++){int left=x+i*(bar+3);g.fill(left,y+2,left+bar,y+4,i==0?UiTheme.ACCENT:UiTheme.LINE);}
            for(int i=0;i<4;i++){
                int top=y+9+i*11;
                UiTheme.rounded(g,x,top,w,9,ClientSkin.PANEL);
                g.fill(x+4,top+3,x+w/2,top+4,UiTheme.MUTED);
                UiTheme.rounded(g,x+w-14,top+2,10,5,i%2==0?UiTheme.ACCENT:UiTheme.LINE);
            }
            return;
        }
        int rail=geometry.sidebar()>0?(mode==UiOptions.Layout.RAIL?9:24):0,detail=geometry.split()?25:0;
        if(rail>0)UiTheme.rounded(g,x,y,rail,h,0xFF353942);
        if(detail>0)UiTheme.rounded(g,x+w-detail,y,detail,h,0xFF353942);
        int cols=geometry.columns(),cw=(w-rail-detail-8)/cols;
        for(int i=0;i<cols*3;i++){int cx=x+rail+4+i%cols*cw,cy=y+i/cols*18;UiTheme.rounded(g,cx,cy,cw-3,15,0xFF292D35);g.fill(cx+4,cy+5,cx+Math.max(5,cw-7),cy+6,UiTheme.MUTED);}
    }
    @Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event,boolean twice){return viewport.click(event,()->super.mouseClicked(event,twice));}
    @Override public boolean mouseScrolled(double mx,double my,double dx,double dy){if(mx<x+16||mx>=x+w-16||my<y+78||my>=y+78+rows*108-12)return false;page=scroll.wheel(dy);return true;}
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
    @Override public boolean isPauseScreen(){return false;}
}
