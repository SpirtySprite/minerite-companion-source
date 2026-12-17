package kiru.swing.alerts;
import java.util.List;
import kiru.swing.hud.UiTheme;
import kiru.swing.stats.StatsScreen;
import kiru.swing.modules.HubScreen;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
public final class OreAlertsScreen extends Screen {
 private EditBox search;
 private int x,y,w,h,cols,rows,cell,page,filter;private String query="";
 private final kiru.swing.ui.ListScroll listScroll=new kiru.swing.ui.ListScroll();private int scrollOffset;
 private final Screen parent;
 public interface Targets {
  String module();
  boolean selected(BlockCatalog.Entry ore);
  void select(List<BlockCatalog.Entry> ores,boolean value);
 }
 private final Targets targets;
 private boolean selected(BlockCatalog.Entry ore){return targets==null?OreAlerts.selected(ore):targets.selected(ore);}
 private boolean allowed(){return kiru.swing.modules.RemoteModules.allowed(targets==null?"alerts":targets.module());}
 private void select(List<BlockCatalog.Entry> ores,boolean value){
  if(!allowed())return;
  if(targets==null)OreAlerts.select(ores,value);
  else targets.select(ores,value);
 }
 private void toggle(BlockCatalog.Entry ore){select(List.of(ore),!selected(ore));}
 private void addAlerts(){
  if(targets==null||!allowed())return;
  var alerts=BlockCatalog.entries.stream().filter(OreAlerts::selected).filter(e->!selected(e)).toList();
  if(!alerts.isEmpty())select(alerts,true);
  query="";filter=3;webPage=page=0;listScroll.reset();
  if(search!=null)search.setValue("");
 }
 private String subtitle(){return targets==null?"Choisissez les minerais à signaler lorsqu’ils apparaissent.":"Seuls les minerais visibles sélectionnés ici seront visés. Les alertes restent indépendantes.";}
 public OreAlertsScreen(){this(null);}
 public OreAlertsScreen(Screen parent){this(parent,null);}
 public OreAlertsScreen(Screen parent,Targets targets){
  super(kiru.swing.i18n.FrenchUI.component(targets==null?"Ore alerts":"Minerais ciblés"));
  this.parent=parent;this.targets=targets;
 }
 @Override protected void init(){w=Math.min(740,width-20);h=Math.min(440,height-20);x=(width-w)/2;y=(height-h)/2;cols=Math.max(2,(w-28)/124);cell=(w-28)/cols;rows=Math.max(1,(h-146)/62);
  if(targets==null)button(OreAlerts.enabled()?"Alerts on":"Alerts off",x+w-100,y+13,84,()->{OreAlerts.toggleEnabled();rebuildWidgets();});
  else button("Ajouter mes alertes",x+w-132,y+13,116,()->{addAlerts();rebuildWidgets();});
  search=addRenderableWidget(new EditBox(font,x+14,y+50,w-190,22,kiru.swing.i18n.FrenchUI.component("Search ores")));search.setHint(kiru.swing.i18n.FrenchUI.component("Search ores"));search.setValue(query);search.setResponder(v->{query=v;page=0;listScroll.reset();});
  button(filterLabel(),x+w-168,y+50,84,()->{listScroll.reset();filter=(filter+1)%4;page=0;rebuildWidgets();});button("Refresh",x+w-78,y+50,64,()->{BlockCatalog.rebuild();page=0;});
  int size=(w-40)/3,footer=y+h-29;button("Select shown",x+14,footer,size,()->select(filtered(),true));button("Clear shown",x+20+size,footer,size,()->select(filtered(),false));button(targets==null?"Module hub":"Retour",x+26+size*2,footer,size,this::onClose);
  button("<",x+w-94,y+h-64,23,()->{listScroll.pageButton();page=Math.max(0,page-1);});button(">",x+w-37,y+h-64,23,()->{listScroll.pageButton();if((page+1)*rows*cols<filtered().size())page++;});kiru.swing.web.WebUi.attachPainted(this,this::webModel,this::webAction,(g,id,a,b,iconSize)->{var e=BlockCatalog.entries.stream().filter(v->v.key().equals(id)).findFirst().orElse(null);if(e==null)return;if(e.custom()&&e.iconModel()==null&&e.texture()!=null)g.blit(RenderPipelines.GUI_TEXTURED,e.texture(),a,b,0,0,iconSize,iconSize,16,16);else{g.pose().pushMatrix();try{g.pose().translate(a,b);g.pose().scale(iconSize/16f,iconSize/16f);g.item(BlockCatalog.icon(e),0,0);}finally{g.pose().popMatrix();}}});
 }
 private void button(String label,int a,int b,int size,Runnable action){addRenderableWidget(new StatsScreen.FlatButton(a,b,size,label,action));}
 private String filterLabel(){return new String[]{"All ores","Custom","Vanilla","Selected"}[filter];}
 private String lastSearch;
 private List<BlockCatalog.Entry> source, matching=List.of();
 private List<BlockCatalog.Entry> filtered(){
  if(source!=BlockCatalog.entries||!query.equals(lastSearch)){
   source=BlockCatalog.entries;lastSearch=query;
   matching=query.isBlank()?source:source.stream().filter(e->kiru.swing.modules.ModuleCatalog.matches(query,e.name(),e.model(),e.key())).toList();
  }
  if(filter==0)return matching;
  return matching.stream().filter(e->filter==1&&e.custom()||filter==2&&!e.custom()||filter==3&&selected(e)).toList();}
 @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){UiTheme.screen(g,x,y,w,h);UiTheme.menuTitle(g,font,getTitle().getString(),x+16,y+15,1.25f,UiTheme.TEXT);UiTheme.menuTitle(g,font,subtitle(),x+16,y+34,.8f,UiTheme.MUTED);var list=filtered();int per=cols*rows;page=Math.min(page,Math.max(0,(list.size()-1)/per));
  scrollOffset=listScroll.prepare(page,list.size(),cols,62,rows*62-6);g.enableScissor(x+14,y+85,x+14+cols*cell,y+85+rows*62-6);
  for(int index=Math.max(0,scrollOffset/62*cols);index<Math.min(list.size(),(scrollOffset/62+rows+2)*cols);index++){var e=list.get(index);int i=index,a=x+14+i%cols*cell,b=y+85+i/cols*62-scrollOffset;boolean chosen=selected(e),hover=mx>=a&&mx<a+cell-6&&my>=b&&my<b+55&&my>=y+85&&my<y+85+rows*62-6;UiTheme.surface(g,a,b,cell-6,55,chosen);
   if(e.custom()&&e.iconModel()==null&&e.texture()!=null)g.blit(RenderPipelines.GUI_TEXTURED,e.texture(),a+9,b+10,0,0,18,18,16,16);else g.item(BlockCatalog.icon(e),a+9,b+10);
   var lines=font.split(kiru.swing.i18n.FrenchUI.component(e.name()),(int)((cell-44)/.8));for(int line=0;line<Math.min(2,lines.size());line++){g.pose().pushMatrix();g.pose().translate(a+33,b+10+line*11);g.pose().scale(.8f,.8f);kiru.swing.i18n.FrenchUI.menu(g,font,lines.get(line),0,0,UiTheme.TEXT,false);g.pose().popMatrix();}
   UiTheme.menuTitle(g,font,chosen?"Selected":"Not selected",a+9,b+41,.7f,UiTheme.MUTED);UiTheme.rounded(g,a+cell-21,b+39,7,7,chosen?UiTheme.ACCENT:UiTheme.LINE);if(hover){kiru.swing.ui.TooltipPainter.item(BlockCatalog.icon(e));kiru.swing.ui.TooltipPainter.anchor(a,b,cell-6,55);g.setTooltipForNextFrame(kiru.swing.i18n.FrenchUI.component(e.name()+" / "+e.key()),mx,my);}
  }
  g.disableScissor();listScroll.bar(g,x+14+cols*cell-2,y+85,rows*62-6);
  if(list.isEmpty())kiru.swing.i18n.FrenchUI.menu(g,font,"No matching ores",x+20,y+98,UiTheme.MUTED,false);UiTheme.rule(g,x+14,y+h-74,w-28);String note=BlockCatalog.error.isEmpty()?list.size()+" ores / "+list.stream().filter(this::selected).count()+" selected":BlockCatalog.error;UiTheme.menuTitle(g,font,kiru.swing.i18n.FrenchUI.trim(font,note,(int)((w-130)/.8)),x+16,y+h-57,.8f,UiTheme.MUTED);UiTheme.menuTitle(g,font,(page+1)+" / "+Math.max(1,(list.size()+per-1)/per),x+w-68,y+h-57,.75f,UiTheme.MUTED);super.extractRenderState(g,mx,my,dt);
 }
 @Override public boolean keyPressed(net.minecraft.client.input.KeyEvent event){return kiru.swing.ui.NativeSearch.shortcut(this,event,search)||super.keyPressed(event);}
 @Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent e,boolean twice){if(super.mouseClicked(e,twice))return true;if(e.button()!=com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT||e.x()<x+14||e.x()>=x+14+cols*cell||e.y()<y+85||e.y()>=y+85+rows*62-6)return false;int row=(int)(e.y()-y-85+scrollOffset)/62,col=(int)(e.x()-x-14)/cell;if((e.y()-y-85+scrollOffset)%62>=55||(e.x()-x-14)%cell>=cell-6)return false;int index=row*cols+col;var list=filtered();if(index<list.size()){toggle(list.get(index));return true;}return false;}
 @Override public boolean mouseScrolled(double mx,double my,double dx,double dy){if(mx<x+14||mx>=x+14+cols*cell||my<y+85||my>=y+85+rows*62-6)return false;page=listScroll.wheel(dy);return true;}
 @Override public void onClose(){minecraft.gui.setScreen(parent==null?new HubScreen():parent);}
 @Override public boolean isPauseScreen(){return false;}

 private int webPage;
 private com.google.gson.JsonObject webModel(){var m=kiru.swing.web.WebCollection.page(targets==null?"Alertes de minerais":"Minerais ciblés",subtitle(),query);m.addProperty("grid",true);m.addProperty("blocked",!allowed());String[] names={"Tous","Personnalisés","Classiques","Sélectionnés"};for(int i=0;i<4;i++)kiru.swing.web.WebCollection.nav(m,"group:"+i,names[i],filter==i);var list=filtered();webPage=Math.clamp(webPage,0,Math.max(0,(list.size()-1)/60));for(var e:list.subList(Math.min(list.size(),webPage*60),Math.min(list.size(),(webPage+1)*60)))m.getAsJsonArray("entries").add(kiru.swing.web.WebCollection.entry("ore:"+e.key(),e.name(),selected(e)?"Sélectionné":"Non sélectionné","",e.key(),selected(e)));kiru.swing.web.WebCollection.footer(m,"back",targets==null?"Modules":"Retour");if(targets==null)kiru.swing.web.WebCollection.footer(m,"toggle",OreAlerts.enabled()?"Désactiver les alertes":"Activer les alertes");else kiru.swing.web.WebCollection.footer(m,"alerts","Ajouter mes alertes");kiru.swing.web.WebCollection.footer(m,"all","Sélectionner les résultats");kiru.swing.web.WebCollection.footer(m,"none","Effacer la sélection");kiru.swing.web.WebCollection.footer(m,"refresh","Actualiser");kiru.swing.web.WebCollection.footer(m,"previous","‹");kiru.swing.web.WebCollection.footer(m,"next","›");return m;}
 private void webAction(String id,String value){if(id.equals("back")){onClose();return;}if(id.equals("search")){query=value;webPage=0;return;}if(id.startsWith("group:")){filter=Math.clamp(Integer.parseInt(id.substring(6)),0,3);webPage=0;return;}if(!allowed())return;if(id.startsWith("ore:")){BlockCatalog.entries.stream().filter(e->e.key().equals(id.substring(4))).findFirst().ifPresent(this::toggle);return;}switch(id){case "toggle"->{if(targets==null)OreAlerts.toggleEnabled();}case "alerts"->addAlerts();case "all"->select(filtered(),true);case "none"->select(filtered(),false);case "refresh"->BlockCatalog.rebuild();case "previous"->webPage=Math.max(0,webPage-1);case "next"->webPage++;}}

}