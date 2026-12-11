package kiru.swing.stats;
import java.util.*;
import kiru.swing.hud.UiTheme;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
public final class DropRatesScreen extends Screen {
    private final kiru.swing.ui.ListScroll listScroll=new kiru.swing.ui.ListScroll();private final SessionBook.Session session;private final Screen parent;private int x,y,w,h,rows,page;
    public DropRatesScreen(SessionBook.Session session,Screen parent){super(kiru.swing.i18n.FrenchUI.component("Observed drop rates"));this.session=session;this.parent=parent;}
    private List<String> rarities(){var keys=new LinkedHashSet<String>();if(session!=null)keys.addAll(session.rarityDrops.keySet());keys.addAll(List.of("Legendary","Ultimate","Antique","Mythical","Ancestral"));return new ArrayList<>(keys);}
    @Override protected void init(){w=Math.min(640,width-20);h=Math.min(420,height-20);x=(width-w)/2;y=(height-h)/2;rows=Math.max(1,(h-130)/42);addRenderableWidget(new StatsScreen.FlatButton(x+14,y+h-30,100,"Back to session",this::onClose));addRenderableWidget(new StatsScreen.FlatButton(x+w-70,y+h-30,24,"<",()->{listScroll.pageButton();page=Math.max(0,page-1);}));addRenderableWidget(new StatsScreen.FlatButton(x+w-40,y+h-30,24,">",()->{listScroll.pageButton();if((page+1)*rows<rarities().size())page++;}));kiru.swing.web.WebUi.attach(this,this::webModel,(id,value)->{if(id.equals("back"))onClose();});}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){UiTheme.screen(g,x,y,w,h);UiTheme.label(g,"Taux de découverte",x+16,y+15,w-32,1.25f,UiTheme.TEXT,true);UiTheme.label(g,"Part des fragments reçus, multiplicateurs compris",x+16,y+36,w-32,.8f,UiTheme.MUTED,false);String blocks=session==null||!session.ratesTracked?"Not tracked in this session":session.observedBlocks+" observed block removals";UiTheme.menuTitle(g,font,blocks,x+16,y+53,.8f,UiTheme.MUTED);
        var list=rarities();page=Math.min(page,Math.max(0,(list.size()-1)/rows));int offset=listScroll.prepare(page,list.size(),1,42,rows*42-4);g.enableScissor(x+14,y+77,x+w-14,y+77+rows*42-4);for(int i=Math.max(0,offset/42);i<Math.min(list.size(),offset/42+rows+2);i++){String name=list.get(i);var rate=session==null?null:session.rarityDrops.get(name);int ry=y+77+i*42-offset;UiTheme.rounded(g,x+14,ry,w-28,38,kiru.swing.ui.ClientSkin.PANEL);int color=kiru.swing.modules.RarityRules.color(name.equals("Ultimate")?"ultime":name);kiru.swing.i18n.FrenchUI.menu(g,font,name,x+24,ry+7,color==0?UiTheme.TEXT:0xFF000000|color,false);
            String pct=session==null||!session.ratesTracked?"--":String.format(Locale.ROOT,"%.2f%%",rate==null?0:DropRates.percentage(session,rate));kiru.swing.i18n.FrenchUI.menu(g,font,pct,x+w-24-font.width(pct),ry+7,UiTheme.TEXT,false);
            String count=session==null||!session.ratesTracked?"Not recorded":(rate==null?0:rate.units)+" fragment items";UiTheme.label(g,count,x+24,ry+24,(w-60)/2,.75f,UiTheme.MUTED,false);String since=session==null||!session.ratesTracked?"No block history":DropRates.since(session,rate)+(rate==null?" since start":" blocks since find");UiTheme.label(g,since,x+w/2+6,ry+24,w/2-30,.75f,UiTheme.MUTED,false);
        }g.disableScissor();listScroll.bar(g,x+w-16,y+77,rows*42-4);super.extractRenderState(g,mx,my,dt);
    }
    @Override public boolean mouseScrolled(double mx,double my,double dx,double dy){if(mx<x+14||mx>x+w-14||my<y+77||my>=y+77+rows*42-4)return false;page=listScroll.wheel(dy);return true;}
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
    @Override public boolean isPauseScreen(){return false;}

    private com.google.gson.JsonObject webModel(){var m=kiru.swing.web.WebCollection.page("Taux de découverte","Part des fragments reçus, multiplicateurs compris.",null);for(String name:rarities()){var rate=session==null?null:session.rarityDrops.get(name);boolean tracked=session!=null&&session.ratesTracked;String pct=tracked?String.format(Locale.ROOT,"%.2f%%",rate==null?0:DropRates.percentage(session,rate)):"Non enregistré";var e=kiru.swing.web.WebCollection.entry("",name,tracked?(rate==null?0:rate.units)+" fragments · "+DropRates.since(session,rate)+" blocs depuis la découverte":"Aucun historique de blocs pour cette session",pct,"",false);m.getAsJsonArray("entries").add(e);}kiru.swing.web.WebCollection.footer(m,"back","Retour à la session");return m;}

}
