package kiru.swing.modules;
import java.util.List;
import java.util.Locale;
import kiru.swing.hud.UiTheme;
import kiru.swing.stats.StatsScreen;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
public final class AppearanceScreen extends Screen implements kiru.swing.web.WebUi.SurfaceHost,kiru.swing.web.WebUi.InputHost {
 private static final int ROW_STRIDE=46,TILE_HEIGHT=41;
 private static final java.util.List<String> GROUPS=java.util.List.of("All","Minerite","Skins","Astrea","Other","Imported");
 private static final java.util.List<String> GROUP_LABELS=java.util.List.of("Tous","Minerite","Skins","Astrea","Autres","Importés");
 private kiru.swing.ui.ListScroll.Position beforeSearch,pendingPosition;
 private int x,y,w,h,previewWidth,galleryX,galleryW,columns,rows,page,group;
 private final kiru.swing.ui.ListScroll listScroll=new kiru.swing.ui.ListScroll();private int scrollOffset;
 private final PreviewOrbit orbit=new PreviewOrbit(-49);private final PickaxeWebStage webStage=new PickaxeWebStage(orbit);private boolean previewDragging;
 private static String lastQuery="";private static int lastGroup,lastPage;
 private String query=lastQuery,status="";
 private final Screen parent;
 public AppearanceScreen(){this(null);}
 public AppearanceScreen(Screen parent){super(kiru.swing.i18n.FrenchUI.component("Pickaxe studio"));this.parent=parent;group=lastGroup;page=lastPage;}
 public AppearanceScreen(int tab){this();}
 private ModuleSettings.Appearance settings(){return ModuleSettings.data.appearance;}
 @Override protected void init(){
  if(columns>0&&pendingPosition==null)pendingPosition=listScroll.position();
  previewDragging=false;
  w=Math.min(820,width-20);h=Math.min(440,height-20);x=(width-w)/2;y=(height-h)/2;previewWidth=Math.max(88,w*31/100);galleryX=x+previewWidth+24;galleryW=w-previewWidth-40;columns=Math.max(1,galleryW/58);rows=Math.max(1,(h-148)/ROW_STRIDE);
  var search=addRenderableWidget(new EditBox(font,galleryX,y+49,Math.max(35,galleryW-82),22,kiru.swing.i18n.FrenchUI.component("Search models")));search.addFormatter((value,index)->kiru.swing.front.FrontTheme.type(value,false).getVisualOrderText());search.setTextShadow(false);search.setHint(kiru.swing.i18n.FrenchUI.component("Search models"));search.setValue(query);search.setResponder(this::setQuery);
  button(GROUP_LABELS.get(group),galleryX+galleryW-76,y+49,76,()->{changeGroup((group+1)%GROUPS.size());rebuildWidgets();});
  button("3D preview",x+20,y+59,previewWidth-16,()->minecraft.gui.setScreen(new PickaxePreviewScreen(this,orbit)));
  int size=(previewWidth-8)/3;for(int i=0;i<3;i++){int tab=i;button(new String[]{"Hand","Swing","Presets"}[i],x+12+i*(size+3),y+h-75,size,()->minecraft.gui.setScreen(new PickaxeSettingsScreen(new int[]{1,3,4}[tab])));}
  button("<",galleryX,y+h-69,24,()->{if(page>0){kiru.swing.ui.MenuTransitions.contentChanged(this);page--;}});button(">",galleryX+galleryW-24,y+h-69,24,()->{listScroll.pageButton();if((page+1)*rows*columns<filtered().size()){kiru.swing.ui.MenuTransitions.contentChanged(this);page++;}});
  int fw=(w-40)/5,fy=y+h-29;
  button("Native",x+12,fy,fw,()->{ModuleSettings.selectModel("");ModuleSettings.save();});button("Folder",x+16+fw,fy,fw,PickaxeLibrary::openImportsFolder);
  button("Reload",x+20+fw*2,fy,fw,this::reloadModels);
  button("Settings",x+24+fw*3,fy,fw,()->minecraft.gui.setScreen(new PickaxeSettingsScreen(0)));button("Module hub",x+28+fw*4,fy,fw,this::onClose);
  attachWeb();
 }
 private void reloadModels(){
  if(PickaxeLibrary.reloading)return;
  status="Chargement des modèles…";
  PickaxeLibrary.reloadImports(message->status=message);
 }
 private void changeGroup(int next){
  if(group==next)return;
  group=next;page=0;
  beforeSearch=null;pendingPosition=null;listScroll.reset();
 }
 private void setQuery(String value){
  if(query.equals(value))return;
  boolean leaving=!query.isBlank()&&value.isBlank();
  if(query.isBlank()&&!value.isBlank()){
   beforeSearch=listScroll.position();
  }
  query=value;page=0;
  listScroll.reset();pendingPosition=leaving?beforeSearch:null;
  if(leaving)beforeSearch=null;
 }
 private final kiru.swing.web.Locker locker=new kiru.swing.web.Locker();
 private final java.util.Map<String, ItemStack> icons=new java.util.HashMap<>();
 private List<PickaxeLibrary.Entry> lastEntries=List.of();
 private List<PickaxeLibrary.Entry> library=List.of();
 private final java.util.Map<String,PickaxeLibrary.Entry> byId=new java.util.HashMap<>();
 String previewModel(){return locker.hasSelection()?locker.selected():null;}
 private void attachWeb(){
  kiru.swing.web.WebUi.attach(this,this::webModel,this::webAction);
 }
 private com.google.gson.JsonObject webModel(){
  var entries=PickaxeLibrary.entries;
  if(lastEntries!=entries){
   lastEntries=entries;
   icons.clear();byId.clear();
   for(var e:entries)byId.put(e.id(),e);
   library=entries.stream().sorted(java.util.Comparator.comparing(e->!e.source().startsWith("kiru:pickaxes/"))).toList();
  }
  var items=library.stream().map(e->new kiru.swing.web.Locker.Item(e.id(),e.name(),
      GROUPS.indexOf(e.group())>0?GROUPS.indexOf(e.group()):4,e.id().equals(settings().model),e.source())).toList();
  var m=locker.page(true,GROUP_LABELS,items,group,query);
  m.addProperty("status",status);
  m.addProperty("total",m.getAsJsonArray("items").size());
  m.addProperty("hasPlayer",minecraft.player!=null);
  m.addProperty("enabled",settings().enabled);
  webStage.preview(previewModel());
  return m;
 }
 private void webAction(String id,String value){
  if(locker.action(id))return;
  if(id.startsWith("group:")){changeGroup(Math.clamp(Integer.parseInt(id.substring(6)),0,GROUPS.size()-1));return;}
  switch(id){
   case "equip"->{
    String candidate=locker.selected();
    if(byId.containsKey(candidate)){
     ModuleSettings.selectModel(candidate.equals(settings().model)?"":candidate);
     ModuleSettings.save();
    }
   }
   case "search"->setQuery(value);
   case "back"->onClose();
   case "native"->{ModuleSettings.selectModel("");ModuleSettings.save();}
   case "folder"->PickaxeLibrary.openImportsFolder();
   case "reload"->reloadModels();
   case "reset-view"->orbit.reset();
   case "enlarge"->minecraft.gui.setScreen(new PickaxePreviewScreen(this,orbit));
   case "hand"->minecraft.gui.setScreen(new PickaxeSettingsScreen(1));
   case "swing"->minecraft.gui.setScreen(new PickaxeSettingsScreen(3));
   case "presets"->minecraft.gui.setScreen(new PickaxeSettingsScreen(4));
   case "settings"->minecraft.gui.setScreen(new PickaxeSettingsScreen(0));
  }
 }
 @Override public void drawWebSurface(GuiGraphicsExtractor g,String id,int x,int y,int w,int h){
  if(id.equals("player")&&minecraft.player!=null&&!locker.isolated()){
   if(locker.hasSelection())webStage.draw(g,x,y,w,h);
   return;
  }
  var entry=byId.get(id.startsWith("card:")?id.substring(5):locker.selected());
  if(entry==null)return;
  String key=PrismPickaxes.name(net.minecraft.resources.Identifier.tryParse(entry.id()));
  if(key!=null){
   kiru.swing.web.Locker.art(g,key,x,y,w,h,true);
   return;
  }
  if(minecraft.level==null)return;
  var icon=icons.computeIfAbsent(entry.id(),k->PickaxeLibrary.icon(entry));
  int side=Math.min(w,h);
  g.pose().pushMatrix();
  try{
   g.pose().translate(x+(w-side)/2f,y+(h-side)/2f);
   g.pose().scale(side/16f,side/16f);
   g.item(icon,0,0);
  }finally{g.pose().popMatrix();}
 }
 @Override public boolean webMouse(int type,double x,double y,int button){return !locker.isolated()&&locker.hasSelection()&&webStage.mouse(type,x,y,button);}
 @Override public boolean webWheel(double x,double y,double dx,double dy){return !locker.isolated()&&locker.hasSelection()&&webStage.wheel(x,y,dy);}
 private void button(String name,int a,int b,int size,Runnable action){addRenderableWidget(new StatsScreen.FlatButton(a,b,size,name,action));}
 private String groupName(){return GROUPS.get(group);}
 private List<PickaxeLibrary.Entry> filtered(){String q=ToolModelDiscovery.search(query);return PickaxeLibrary.entries.stream().filter(e->group==0||e.group().equals(groupName())).filter(e->ToolModelDiscovery.search(e.name()+" "+e.id()+" "+e.source()).contains(q)).toList();}
 @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
  UiTheme.screen(g,x,y,w,h);UiTheme.menuTitle(g,font,"Pickaxe studio",x+16,y+15,1.25f,UiTheme.TEXT);UiTheme.menuTitle(g,font,PickaxeLibrary.entries.size()+" models / "+PickaxeLibrary.importedCount+" imported",x+16,y+34,.8f,UiTheme.MUTED);
  UiTheme.rounded(g,x+12,y+53,previewWidth,h-139,0xFF202020);var chosen=PickaxeLibrary.entries.stream().filter(e->e.id().equals(settings().model)).findFirst();
  int previewTop=y+(h>=300?104:80);
  if(h>=300){String name=chosen.map(PickaxeLibrary.Entry::name).orElse("Native pickaxe");var label=font.split(kiru.swing.i18n.FrenchUI.component(name),previewWidth-20);for(int i=0;i<Math.min(2,label.size());i++)kiru.swing.i18n.FrenchUI.menu(g,font,label.get(i),x+22,y+80+i*10,UiTheme.TEXT,false);}
  PlayerPickaxePreview.draw(g,x+16,previewTop,previewWidth-8,y+h-89-previewTop,orbit);
  if(minecraft.player==null){UiTheme.icon(g,"pickaxe",x+12+previewWidth/2-18,previewTop+12,36,UiTheme.MUTED);UiTheme.label(g,"Aperçu 3D en jeu",x+24,previewTop+62,previewWidth-24,.8f,UiTheme.MUTED,false);}
  if(previewContains(mx,my))g.setTooltipForNextFrame(kiru.swing.i18n.FrenchUI.component("Drag to rotate / Scroll to zoom / Double click to enlarge / Right click to reset"),mx,my);
  var list=filtered();int per=rows*columns;page=Math.min(page,Math.max(0,(list.size()-1)/per));int cell=galleryW/columns;scrollOffset=listScroll.prepare(page,list.size(),columns,ROW_STRIDE,rows*ROW_STRIDE-5);
  if(pendingPosition!=null){
   page=listScroll.restore(pendingPosition);pendingPosition=null;
   scrollOffset=(int)Math.round(listScroll.motion.position());
  }
  g.enableScissor(galleryX,y+81,galleryX+galleryW,y+81+rows*ROW_STRIDE-5);
  for(int index=Math.max(0,scrollOffset/ROW_STRIDE*columns);index<Math.min(list.size(),(scrollOffset/ROW_STRIDE+rows+2)*columns);index++){var e=list.get(index);int rel=index,a=galleryX+rel%columns*cell,b=y+81+rel/columns*ROW_STRIDE-scrollOffset;UiTheme.surface(g,a,b,cell-6,TILE_HEIGHT,e.id().equals(settings().model));g.pose().pushMatrix();try{g.pose().translate(a+(cell-6)/2f-12,b+2);g.pose().scale(1.5f,1.5f);if(minecraft.level==null)UiTheme.icon(g,"pickaxe",0,0,16,UiTheme.MUTED);else g.item(PickaxeLibrary.icon(e),0,0);}finally{g.pose().popMatrix();}UiTheme.menuTitle(g,font,kiru.swing.i18n.FrenchUI.trim(font,e.name(),(int)((cell-16)/.8)),a+5,b+29,.8f,UiTheme.TEXT);if(mx>=a&&mx<a+cell-6&&my>=b&&my<b+TILE_HEIGHT&&my>=y+81&&my<y+81+rows*ROW_STRIDE-5){kiru.swing.ui.TooltipPainter.item(PickaxeLibrary.icon(e));kiru.swing.ui.TooltipPainter.anchor(a,b,cell-6,TILE_HEIGHT);g.setTooltipForNextFrame(kiru.swing.i18n.FrenchUI.component(e.name()+" / "+e.group()),mx,my);}}
  g.disableScissor();listScroll.bar(g,galleryX+galleryW-2,y+81,rows*ROW_STRIDE-5);
  if(list.isEmpty())UiTheme.label(g,"Aucun modèle trouvé",galleryX+8,y+98,galleryW-16,.9f,UiTheme.MUTED,false);
  String pagination=(page+1)+" / "+Math.max(1,(list.size()+per-1)/per);g.centeredText(font,pagination,galleryX+galleryW/2,y+h-63,UiTheme.MUTED);UiTheme.rule(g,x+12,y+h-40,w-24);
  if(!status.isEmpty())UiTheme.menuTitle(g,font,kiru.swing.i18n.FrenchUI.trim(font,status,(int)((previewWidth-10)/.75)),x+16,y+h-48,.75f,UiTheme.MUTED);
  super.extractRenderState(g,mx,my,dt);
 }
 @Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent e,boolean twice){if(super.mouseClicked(e,twice))return true;if(previewContains(e.x(),e.y())){if(e.button()==com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT){orbit.reset();return true;}if(e.button()==com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT){if(twice)minecraft.gui.setScreen(new PickaxePreviewScreen(this,orbit));else previewDragging=true;return true;}}if(e.button()!=com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT)return false;int col=(int)(e.x()-galleryX)/(galleryW/columns),row=(int)(e.y()-y-81+scrollOffset)/ROW_STRIDE;if(e.x()>=galleryX&&e.x()<galleryX+galleryW&&e.y()>=y+81&&e.y()<y+81+rows*ROW_STRIDE-5&&row>=0){if((e.x()-galleryX)%(galleryW/columns)>=galleryW/columns-6||(e.y()-y-81+scrollOffset)%ROW_STRIDE>=TILE_HEIGHT)return false;int index=row*columns+col;var list=filtered();if(col<columns&&index<list.size()){ModuleSettings.selectModel(list.get(index).id());ModuleSettings.save();return true;}}return false;}
 private boolean previewContains(double mx,double my){return mx>=x+12&&mx<x+12+previewWidth&&my>=y+53&&my<y+h-86;}
 @Override public boolean mouseDragged(net.minecraft.client.input.MouseButtonEvent e,double dx,double dy){if(previewDragging){orbit.drag(dx,dy);return true;}return super.mouseDragged(e,dx,dy);}
 @Override public boolean mouseReleased(net.minecraft.client.input.MouseButtonEvent e){if(previewDragging){previewDragging=false;return true;}return super.mouseReleased(e);}
 @Override public boolean mouseScrolled(double mx,double my,double dx,double dy){if(previewContains(mx,my)){orbit.scroll(dy);return true;}if(mx<galleryX||mx>=galleryX+galleryW||my<y+81||my>=y+81+rows*ROW_STRIDE-5)return false;page=listScroll.wheel(dy);return true;}
 @Override public void removed(){lastQuery=query;lastGroup=group;lastPage=page;ModuleSettings.save();}
 @Override public void onClose(){minecraft.gui.setScreen(parent==null?new HubScreen():parent);}
 @Override public boolean isPauseScreen(){return false;}
}
