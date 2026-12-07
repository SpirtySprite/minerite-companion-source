package kiru.swing.stats;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import kiru.swing.hud.UiTheme;
import kiru.swing.hud.DropTitleRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
public final class StatsScreen extends Screen {
 private final kiru.swing.ui.ListScroll listScroll=new kiru.swing.ui.ListScroll();private int scrollOffset;
 private int view,page,x,y,w,h,rail,mainX,mainW,listTop,rows;private boolean recent;private SessionBook.Session selected;
 private final Screen parent;
 public StatsScreen(){this(null);}
 public StatsScreen(Screen parent){super(kiru.swing.i18n.FrenchUI.component("Mining sessions"));this.parent=parent;}
 @Override protected void init(){w=Math.min(760,width-20);h=Math.min(460,height-20);x=(width-w)/2;y=(height-h)/2;rail=w>=600&&h>=300?112:0;mainX=x+rail+16;mainW=w-rail-32;int body=y+(rail>0?68:77);listTop=view==1?body+20:body+(h<300?40:85);rows=Math.max(1,(y+h-87-listTop)/24);
  if(rail>0){addRenderableWidget(new kiru.swing.hud.SettingsScreen.Choice(x+12,y+72,rail-24,"Current",view==0,()->change(0)));addRenderableWidget(new kiru.swing.hud.SettingsScreen.Choice(x+12,y+103,rail-24,"History",view!=0,()->change(1)));}
  else{addRenderableWidget(new kiru.swing.hud.SettingsScreen.Choice(x+16,y+45,90,"Current",view==0,()->change(0)));addRenderableWidget(new kiru.swing.hud.SettingsScreen.Choice(x+112,y+45,90,"History",view!=0,()->change(1)));}
  int size=(mainW-12)/3,controls=y+h-57;
  if(view==0){button(MiningStats.book.active==null?"Start session":MiningStats.book.active.paused?"Resume":"Pause",mainX,controls,size,()->{MiningStats.pause();rebuildWidgets();});button("Save & new",mainX+size+6,controls,size,()->{MiningStats.reset();page=0;rebuildWidgets();});button(MiningStats.book.active==null||MiningStats.book.active.cumulativePayouts?"Income: total":"Income: each",mainX+(size+6)*2,controls,size,()->{MiningStats.togglePayoutMode();rebuildWidgets();});}
  if(view==2)button("Back to history",mainX,controls,120,()->change(1));
  if(view!=1)button(recent?"Recent first":"Most collected",h<300?x+w-96:mainX+mainW-102,h<300?y+45:listTop-24,h<300?82:102,()->{recent=!recent;page=0;rebuildWidgets();});
  if(h>=300){button("<",mainX+mainW-78,y+h-84,22,()->{listScroll.pageButton();page=Math.max(0,page-1);});button(">",mainX+mainW-22,y+h-84,22,()->{listScroll.pageButton();if((page+1)*rows<entryCount())page++;});}
  if(view!=1)button("Drop rates",x+w-94,y+h-29,78,()->minecraft.gui.setScreen(new DropRatesScreen(session(),this)));
  button("Module hub",x+16,y+h-29,94,this::onClose);button("HUD editor",x+116,y+h-29,86,()->minecraft.gui.setScreen(new kiru.swing.hud.HudEditor(kiru.swing.hud.HudLayout.Widget.SESSION,this)));
 kiru.swing.web.WebUi.attach(this,this::webModel,this::webAction,id->drops().stream().filter(d->(d.item+"|"+d.model).equals(id)).findFirst().map(MiningStats::icon).orElse(net.minecraft.world.item.ItemStack.EMPTY));}
 private void change(int target){if(view==target)return;listScroll.reset();view=target;page=0;rebuildWidgets();}
 private void button(String label,int a,int b,int size,Runnable run){var button=addRenderableWidget(new FlatButton(a,b,size,label,run));if(label.startsWith("Income:"))button.setTooltip(net.minecraft.client.gui.components.Tooltip.create(kiru.swing.i18n.FrenchUI.component("Total: increases in the server's running payout. Each: add every payout message.")));}
 private SessionBook.Session session(){return view==2?selected:MiningStats.book.active;}
 private List<SessionBook.Drop> drops(){var s=session();if(s==null)return List.of();Comparator<SessionBook.Drop> order=recent?Comparator.comparingLong(d->d.lastSeen):Comparator.comparingLong(d->d.count);return s.drops.values().stream().sorted(order.reversed().thenComparing(d->d.name)).toList();}
 private int entryCount(){return view==1?MiningStats.book.history.size():drops().size();}
 @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
  UiTheme.screen(g,x,y,w,h);UiTheme.menuTitle(g,font,"Mining sessions",x+16,y+15,1.25f,UiTheme.TEXT);String subtitle=view==1?MiningStats.book.history.size()+" saved sessions":view==2?date(selected.started):session()==null?"Your next run starts here":session().paused?"Recording paused":"Current session";UiTheme.menuTitle(g,font,subtitle,x+16,y+35,.8f,UiTheme.MUTED);
  if(rail>0){g.fill(x+rail,y+63,x+rail+1,y+h-42,UiTheme.LINE);UiTheme.menuTitle(g,font,"SESSIONS",x+16,y+57,.75f,UiTheme.MUTED);}
  int pages=Math.max(1,(entryCount()+rows-1)/rows);page=Math.min(page,pages-1);
  scrollOffset=listScroll.prepare(page,entryCount(),1,24,rows*24-2);
  if(view==1)history(g,mx,my);else details(g,mx,my);
  listScroll.bar(g,mainX+mainW-2,listTop,rows*24-2);
  UiTheme.rule(g,x+16,y+h-42,w-32);UiTheme.menuTitle(g,font,(page+1)+" / "+pages,mainX+mainW-51,y+h-77,.75f,UiTheme.MUTED);if(!MiningStats.saveError.isEmpty())UiTheme.menuTitle(g,font,kiru.swing.i18n.FrenchUI.trim(font,MiningStats.saveError,(int)((w-225)/.75)),x+214,y+h-22,.75f,UiTheme.GOLD);
  super.extractRenderState(g,mx,my,dt);
 }
 private void details(GuiGraphicsExtractor g,int mx,int my){var s=session();int body=y+(rail>0?68:77),cell=mainW/3;String[] labels={"Earned","Session time","Drops"};String[] values={s==null||s.payoutCount==0?"--":money(s.earnings)+"$",duration(s==null?0:s.elapsedMillis),count(s==null?0:s.totalDrops())};for(int i=0;i<3;i++){int a=mainX+i*cell;UiTheme.menuTitle(g,font,labels[i],a+4,body,.8f,UiTheme.MUTED);float scale=Math.min(h<300?1:1.3f,(cell-12f)/Math.max(1,font.width(values[i])));UiTheme.menuTitle(g,font,values[i],a+4,body+14,scale,UiTheme.TEXT);}
  UiTheme.menuTitle(g,font,"Collected items",mainX+4,listTop-15,.8f,UiTheme.MUTED);var list=drops();if(list.isEmpty()){kiru.swing.i18n.FrenchUI.menu(g,font,s!=null&&s.paused?"Resume to record more drops":"Mine to start collecting drops",mainX+6,listTop+9,UiTheme.MUTED,false);return;}
  g.enableScissor(mainX,listTop,mainX+mainW,listTop+rows*24-2);
  for(int i=Math.max(0,scrollOffset/24);i<Math.min(list.size(),scrollOffset/24+rows+2);i++){var d=list.get(i);int b=listTop+i*24-scrollOffset;boolean hover=mx>=mainX&&mx<mainX+mainW&&my>=b&&my<b+22&&my>=listTop&&my<listTop+rows*24-2;UiTheme.rounded(g,mainX,b,mainW,22,hover?0xFF303030:0xFF202020);g.item(MiningStats.icon(d),mainX+6,b+3);String amount=kiru.swing.hud.HudNumbers.compact(BigDecimal.valueOf(d.count));DropTitleRenderer.draw(g,font,d,mainX+30,b+7,mainW-font.width(amount)-48);kiru.swing.i18n.FrenchUI.menu(g,font,amount,mainX+mainW-10-font.width(amount),b+7,UiTheme.TEXT,false);if(hover)g.setTooltipForNextFrame(DropTitleRenderer.title(d).copy().append(" / "+count(d.count)),mx,my);}
  g.disableScissor();
 }
 private void history(GuiGraphicsExtractor g,int mx,int my){UiTheme.menuTitle(g,font,"Saved runs",mainX+4,listTop-15,.8f,UiTheme.MUTED);if(MiningStats.book.history.isEmpty())kiru.swing.i18n.FrenchUI.menu(g,font,"Saved sessions will appear here",mainX+6,listTop+9,UiTheme.MUTED,false);g.enableScissor(mainX,listTop,mainX+mainW,listTop+rows*24-2);for(int i=Math.max(0,scrollOffset/24);i<Math.min(MiningStats.book.history.size(),scrollOffset/24+rows+2);i++){var s=MiningStats.book.history.get(i);int b=listTop+i*24-scrollOffset;boolean hover=mx>=mainX&&mx<mainX+mainW&&my>=b&&my<b+22&&my>=listTop&&my<listTop+rows*24-2;UiTheme.rounded(g,mainX,b,mainW,22,hover?0xFF303030:0xFF202020);String earnings=money(s.earnings)+"$";kiru.swing.i18n.FrenchUI.menu(g,font,kiru.swing.i18n.FrenchUI.trim(font,date(s.started)+" / "+duration(s.elapsedMillis),mainW-font.width(earnings)-32),mainX+9,b+7,UiTheme.TEXT,false);kiru.swing.i18n.FrenchUI.menu(g,font,earnings,mainX+mainW-10-font.width(earnings),b+7,UiTheme.MUTED,false);if(hover)g.setTooltipForNextFrame(kiru.swing.i18n.FrenchUI.component(s.server+" / "+count(s.totalDrops())+" items / Click for drops"),mx,my);}g.disableScissor();}
 @Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent e,boolean twice){if(super.mouseClicked(e,twice))return true;if(view==1&&e.button()==com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT&&e.x()>=mainX&&e.x()<mainX+mainW&&e.y()>=listTop&&e.y()<listTop+rows*24-2){int row=(int)(e.y()-listTop+scrollOffset)/24;if((e.y()-listTop+scrollOffset)%24<22){int i=row;if(i<MiningStats.book.history.size()){selected=MiningStats.book.history.get(i);change(2);return true;}}}return false;}
 @Override public boolean mouseScrolled(double mx,double my,double dx,double dy){if(mx<mainX||mx>=mainX+mainW||my<listTop||my>=listTop+rows*24-2)return false;page=listScroll.wheel(dy);return true;}
 @Override public boolean keyPressed(net.minecraft.client.input.KeyEvent e){if(MiningStats.isOpenKey(e)){onClose();return true;}return super.keyPressed(e);}
 @Override public void onClose(){minecraft.gui.setScreen(parent==null?new kiru.swing.modules.HubScreen():parent);}
 @Override public boolean isPauseScreen(){return false;}
 @Override public void removed(){MiningStats.save();}
 public static String duration(long millis){long s=millis/1000;return String.format(Locale.ROOT,"%02d:%02d:%02d",s/3600,s/60%60,s%60);}
 private static String date(long millis){return DateTimeFormatter.ofPattern("dd MMM / HH:mm",Locale.FRANCE).withZone(ZoneId.systemDefault()).format(Instant.ofEpochMilli(millis));}
 private static String count(long n){return NumberFormat.getIntegerInstance(Locale.FRANCE).format(n);}
 private static String money(BigDecimal n){return kiru.swing.hud.HudNumbers.compact(n);}
    public static final class FlatButton extends Button {
        private float hover;
        private long lastDraw;
        public FlatButton(int x, int y, int width, String text, Runnable action) {
            super(x, y, width, 20, kiru.swing.i18n.FrenchUI.component(text), button -> {kiru.swing.ui.MenuTransitions.navigationButton(text);action.run();}, DEFAULT_NARRATION);
            String direction=switch(text){case "<","‹"->"Précédent";case ">","›"->"Suivant";default->"";};
            if(!direction.isEmpty())setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(direction)));
        }
        @Override protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
            long now = System.nanoTime();
            double dt = lastDraw == 0 ? 1.0 / 60 : Math.min(.1, (now - lastDraw) / 1e9); lastDraw = now;
            if((!kiru.swing.ui.UiOptions.current.animations||!kiru.swing.ui.UiOptions.current.controlAnimations))hover=isHoveredOrFocused()&&active?1:0;else hover += ((isHoveredOrFocused() && active ? 1 : 0) - hover) * (float) (1 - Math.exp(-dt * kiru.swing.ui.UiMotion.hoverRate()));
            kiru.swing.hud.UiTheme.button(g, getX(), getY(), getWidth(), getHeight(), hover, active);
            var font = Minecraft.getInstance().font;
            String label=getMessage().getString();
            float scale=Math.min(.95f,(getWidth()-12f)/Math.max(1,kiru.swing.front.FrontTheme.width(label,false)));
            kiru.swing.front.FrontTheme.text(g,label,getX()+(int)((getWidth()-kiru.swing.front.FrontTheme.width(label,false)*scale)/2),getY()+(getHeight()-9)/2,scale,!active?UiTheme.MUTED:UiTheme.TEXT,false);
            if(isFocused()){UiTheme.rounded(g,getX()+5,getY()+getHeight()-3,getWidth()-10,1,UiTheme.ACCENT);}
        }
    }

 private com.google.gson.JsonObject webModel(){var m=kiru.swing.web.WebCollection.page("Sessions de minage",view==1?"Vos sessions précédentes, conservées sur cet appareil.":view==2?"Session du "+date(selected.started):"Vos trouvailles et vos gains, réunis au même endroit.",null);kiru.swing.web.WebCollection.nav(m,"current","En cours",view==0);kiru.swing.web.WebCollection.nav(m,"history","Historique",view!=0);var metrics=new com.google.gson.JsonArray();var s=session();if(view!=1){metrics.add(kiru.swing.web.WebUi.object("label","Gains de la session","value",s==null||s.payoutCount==0?"0 $":money(s.earnings)+" $","help",s!=null&&s.paused?"Enregistrement en pause":"Données observées en jeu"));metrics.add(kiru.swing.web.WebUi.object("label","Durée","value",duration(s==null?0:s.elapsedMillis)));metrics.add(kiru.swing.web.WebUi.object("label","Objets obtenus","value",count(s==null?0:s.totalDrops())));m.add("metrics",metrics);for(var d:drops())m.getAsJsonArray("entries").add(kiru.swing.web.WebCollection.entry("",DropTitleRenderer.title(d).getString(),"Objet collecté",count(d.count),d.item+"|"+d.model,false));}else for(int i=0;i<MiningStats.book.history.size();i++){var run=MiningStats.book.history.get(i);m.getAsJsonArray("entries").add(kiru.swing.web.WebCollection.entry("session:"+i,date(run.started),duration(run.elapsedMillis)+" · "+count(run.totalDrops())+" objets",money(run.earnings)+" $","",false));}m.addProperty("empty",view==1?"Vos sessions terminées apparaîtront ici.":"Vos prochaines trouvailles apparaîtront ici.");kiru.swing.web.WebCollection.footer(m,"back","Modules");if(view==0){kiru.swing.web.WebCollection.footer(m,"pause",s==null?"Démarrer":s.paused?"Reprendre":"Mettre en pause");kiru.swing.web.WebCollection.footer(m,"new","Enregistrer et recommencer");kiru.swing.web.WebCollection.footer(m,"payout",s==null||s.cumulativePayouts?"Gains : total":"Gains : chaque versement");}if(view!=1){kiru.swing.web.WebCollection.footer(m,"sort",recent?"Plus récents":"Plus collectés");kiru.swing.web.WebCollection.footer(m,"rates","Taux de découverte");}kiru.swing.web.WebCollection.footer(m,"hud","Modifier le HUD");m.addProperty("status",MiningStats.saveError);return m;}
 private void webAction(String id,String value){switch(id){case "back"->onClose();case "current"->change(0);case "history"->change(1);case "pause"->MiningStats.pause();case "new"->MiningStats.reset();case "payout"->MiningStats.togglePayoutMode();case "sort"->recent=!recent;case "rates"->minecraft.gui.setScreen(new DropRatesScreen(session(),this));case "hud"->minecraft.gui.setScreen(new kiru.swing.hud.HudEditor(kiru.swing.hud.HudLayout.Widget.SESSION,this));default->{if(id.startsWith("session:")){int at=Integer.parseInt(id.substring(8));if(at>=0&&at<MiningStats.book.history.size()){selected=MiningStats.book.history.get(at);change(2);}}}}}

}
