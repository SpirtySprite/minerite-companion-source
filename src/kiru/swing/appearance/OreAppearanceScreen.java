package kiru.swing.appearance;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import kiru.swing.alerts.BlockCatalog;
import kiru.swing.hud.UiTheme;
import kiru.swing.stats.StatsScreen;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
public final class OreAppearanceScreen extends Screen {
 public record Row(String key,String name,ItemStack original,int group,Identifier texture){}
 final OreAppearanceData draft=OreAppearances.draft();private final List<Row> rows=new ArrayList<>();private String selected="",query="",message="Choose a block to edit its world texture and inventory icon";private int x,y,w,h,cols,cell,gridRows,page,filter;
 private final kiru.swing.ui.ListScroll listScroll=new kiru.swing.ui.ListScroll();private int scrollOffset;private EditBox search;
 private final Screen parent;
 public OreAppearanceScreen(){this(null);}
 public OreAppearanceScreen(Screen parent){super(kiru.swing.i18n.FrenchUI.component("Ore textures"));this.parent=parent;
        if(net.minecraft.client.Minecraft.getInstance().level==null)return;
        BlockCatalog.ensureCurrent();
        var found = new LinkedHashMap<String, Row>();
        for (var entry : BlockCatalog.entries) {
            found.put(entry.key(), new Row(entry.key(), entry.name(), BlockCatalog.icon(entry), entry.custom() ? 1 : 2, originalTexture(entry)));
        }
        for (String block : List.of("stone", "deepslate", "granite", "diorite", "andesite", "tuff", "calcite", "cobblestone", "cobbled_deepslate", "smooth_basalt", "blackstone", "netherrack", "end_stone")) {
            var value = BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace(block));
            String key = "block:minecraft:" + block;
            found.putIfAbsent(key, new Row(key, kiru.swing.i18n.FrenchItemNames.localize(value.getName()).getString(), new ItemStack(value.asItem()), 3, Identifier.withDefaultNamespace("textures/block/" + block + ".png")));
        }
        rows.addAll(found.values()); if (!rows.isEmpty()) { selected = rows.getFirst().key(); }
 }
 @Override protected void init(){w=Math.min(760,width-20);h=Math.min(440,height-20);x=(width-w)/2;y=(height-h)/2;cols=Math.max(2,(w-28)/130);cell=(w-28)/cols;gridRows=Math.max(1,(h-148)/65);
  search=addRenderableWidget(new EditBox(font,x+14,y+52,w-126,22,kiru.swing.i18n.FrenchUI.component("Search blocks")));search.addFormatter((value,index)->kiru.swing.front.FrontTheme.type(value,false).getVisualOrderText());search.setTextShadow(false);search.setHint(kiru.swing.i18n.FrenchUI.component("Search blocks"));search.setValue(query);search.setResponder(v->{query=v;page=0;listScroll.reset();});button(groupLabel(),x+w-106,y+52,92,()->{listScroll.reset();filter=(filter+1)%5;page=0;rebuildWidgets();});
  int size=(w-40)/3;button("Apply changes",x+14,y+h-29,size,()->{draft.enabled=true;message="Reloading resources...";OreAppearances.apply(draft,v->message=v);});button("Reset all",x+20+size,y+h-29,size,()->{draft.entries.clear();message="Overrides cleared / Apply to use";});button("Module hub",x+26+size*2,y+h-29,size,this::onClose);
  button("<",x+w-94,y+h-64,23,()->{listScroll.pageButton();page=Math.max(0,page-1);});button(">",x+w-37,y+h-64,23,()->{listScroll.pageButton();if((page+1)*cols*gridRows<filtered().size())page++;});
 kiru.swing.web.WebUi.attach(this,this::webModel,this::webAction,id->rows.stream().filter(r->r.key().equals(id)).findFirst().map(Row::original).orElse(ItemStack.EMPTY));}
 private void button(String label,int a,int b,int size,Runnable run){addRenderableWidget(new StatsScreen.FlatButton(a,b,size,label,()->{if(!OreAppearances.applying)run.run();}));}
 private String groupLabel(){return new String[]{"All blocks","Custom","Vanilla ores","Terrain","Modified"}[filter];}
 private boolean modified(String key){var e=draft.entries.get(key);return e!=null&&(e.block.mode!=OreStyle.Mode.PACK||e.icon.mode!=OreStyle.Mode.PACK);}
 public void editBlock(String key){
  rows.stream().filter(r->r.key().equals(key)).findFirst().ifPresent(row->minecraft.gui.setScreen(new OreStyleScreen(this,draft,row,filtered())));
 }
 private String lastSearch;
 private List<Row> matching=List.of();
 private List<Row> filtered(){
  if(!query.equals(lastSearch)){
   lastSearch=query;
   matching=query.isBlank()?rows:rows.stream().filter(r->kiru.swing.modules.ModuleCatalog.matches(query,r.name(),r.key())).toList();
  }
  return filter==0?matching:matching.stream().filter(r->filter==r.group()||filter==4&&modified(r.key())).toList();
 }
 @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){UiTheme.screen(g,x,y,w,h);UiTheme.menuTitle(g,font,"Ore textures",x+16,y+15,1.25f,UiTheme.TEXT);UiTheme.menuTitle(g,font,kiru.swing.i18n.FrenchUI.trim(font,message,(int)((w-32)/.8)),x+16,y+35,.8f,UiTheme.MUTED);var list=filtered();int per=cols*gridRows;page=Math.min(page,Math.max(0,(list.size()-1)/per));
  scrollOffset=listScroll.prepare(page,list.size(),cols,65,gridRows*65-6);g.enableScissor(x+14,y+86,x+14+cols*cell,y+86+gridRows*65-6);
  for(int index=Math.max(0,scrollOffset/65*cols);index<Math.min(list.size(),(scrollOffset/65+gridRows+2)*cols);index++){var row=list.get(index);int i=index,a=x+14+i%cols*cell,b=y+86+i/cols*65-scrollOffset;boolean hover=mx>=a&&mx<a+cell-6&&my>=b&&my<b+58&&my>=y+86&&my<y+86+gridRows*65-6;UiTheme.surface(g,a,b,cell-6,58,hover);g.item(row.original(),a+10,b+9);var names=font.split(kiru.swing.i18n.FrenchUI.component(row.name()),(int)((cell-45)/.8));for(int n=0;n<Math.min(2,names.size());n++){g.pose().pushMatrix();g.pose().translate(a+34,b+10+n*11);g.pose().scale(.8f,.8f);kiru.swing.i18n.FrenchUI.menu(g,font,names.get(n),0,0,UiTheme.TEXT,false);g.pose().popMatrix();}UiTheme.menuTitle(g,font,modified(row.key())?"Customised":"Server original",a+10,b+43,.72f,UiTheme.MUTED);if(hover){kiru.swing.ui.TooltipPainter.item(row.original());kiru.swing.ui.TooltipPainter.anchor(a,b,cell-6,58);g.setTooltipForNextFrame(kiru.swing.i18n.FrenchUI.component(row.name()+" / Edit block and icon"),mx,my);}}
  g.disableScissor();listScroll.bar(g,x+14+cols*cell-2,y+86,gridRows*65-6);
  if(list.isEmpty())UiTheme.label(g,"Aucun bloc trouvé",x+24,y+102,w-48,1,UiTheme.MUTED,false);
  UiTheme.rule(g,x+14,y+h-74,w-28);UiTheme.menuTitle(g,font,list.size()+" blocks / edits apply together",x+16,y+h-57,.8f,UiTheme.MUTED);UiTheme.menuTitle(g,font,(page+1)+" / "+Math.max(1,(list.size()+per-1)/per),x+w-68,y+h-57,.75f,UiTheme.MUTED);super.extractRenderState(g,mx,my,dt);
 }
 @Override public boolean keyPressed(net.minecraft.client.input.KeyEvent event){return kiru.swing.ui.NativeSearch.shortcut(this,event,search)||super.keyPressed(event);}
 @Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent e,boolean twice){if(super.mouseClicked(e,twice))return true;if(OreAppearances.applying||e.button()!=com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT||e.x()<x+14||e.x()>=x+14+cols*cell||e.y()<y+86||e.y()>=y+86+gridRows*65-6)return false;int row=(int)(e.y()-y-86+scrollOffset)/65,col=(int)(e.x()-x-14)/cell;if((e.y()-y-86+scrollOffset)%65>=58||(e.x()-x-14)%cell>=cell-6)return false;int index=row*cols+col;var list=filtered();if(index<list.size()){minecraft.gui.setScreen(new OreStyleScreen(this,draft,list.get(index),list));return true;}return false;}
 @Override public boolean mouseScrolled(double mx,double my,double dx,double dy){if(mx<x+14||mx>=x+14+cols*cell||my<y+86||my>=y+86+gridRows*65-6)return false;page=listScroll.wheel(dy);return true;}
 @Override public void onClose(){minecraft.gui.setScreen(parent==null?new kiru.swing.modules.HubScreen():parent);}
 @Override public boolean isPauseScreen(){return false;}
    private static Identifier originalTexture(BlockCatalog.Entry entry) {
        if (entry.iconModel() == null) { return entry.texture(); }
        try {
            var manager = net.minecraft.client.Minecraft.getInstance().getResourceManager();
            var id = entry.iconModel();
            try (var reader = manager.getResource(Identifier.fromNamespaceAndPath(id.getNamespace(), "items/" + id.getPath() + ".json")).orElseThrow().openAsReader()) {
                String model = com.google.gson.JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("model").get("model").getAsString();
                for (int depth = 0; depth < 8; depth++) {
                    var modelId = Identifier.parse(model);
                    try (var modelReader = manager.getResource(Identifier.fromNamespaceAndPath(modelId.getNamespace(), "models/" + modelId.getPath() + ".json")).orElseThrow().openAsReader()) {
                        var json = com.google.gson.JsonParser.parseReader(modelReader).getAsJsonObject();
                        if (json.has("textures")) { for (var texture : json.getAsJsonObject("textures").entrySet()) {
                            String value = texture.getValue().getAsString(); if (!value.startsWith("#")) { var tex = Identifier.parse(value); return Identifier.fromNamespaceAndPath(tex.getNamespace(), "textures/" + tex.getPath() + ".png"); }
                        } }
                        if (!json.has("parent")) { break; } model = json.get("parent").getAsString();
                    }
                }
            }
        } catch (Exception ignored) { }
        return entry.texture();
    }

 private int webPage;
 private com.google.gson.JsonObject webModel(){var m=kiru.swing.web.WebCollection.page("Atelier des minerais","Deux styles indépendants : le bloc dans le monde et son icône dans l’inventaire.",query);m.addProperty("grid",true);m.addProperty("status",kiru.swing.i18n.FrenchUI.text(message));m.addProperty("empty",minecraft.level==null?"Rejoignez une partie pour charger les textures du pack serveur.":"Aucun bloc trouvé.");String[] groups={"Tous","Personnalisés","Minerais classiques","Terrain","Modifiés"};for(int i=0;i<5;i++)kiru.swing.web.WebCollection.nav(m,"group:"+i,groups[i],filter==i);var list=filtered();webPage=Math.clamp(webPage,0,Math.max(0,(list.size()-1)/60));for(var r:list.subList(Math.min(list.size(),webPage*60),Math.min(list.size(),(webPage+1)*60)))m.getAsJsonArray("entries").add(kiru.swing.web.WebCollection.entry("edit:"+r.key(),r.name(),modified(r.key())?"Style personnalisé":"Texture du serveur","",r.key(),false));kiru.swing.web.WebCollection.footer(m,"back","Retour");kiru.swing.web.WebCollection.footer(m,"apply",OreAppearances.applying?"Application…":"Appliquer les changements");kiru.swing.web.WebCollection.footer(m,"reset","Réinitialiser");kiru.swing.web.WebCollection.footer(m,"previous","‹");kiru.swing.web.WebCollection.footer(m,"next","›");return m;}
 private void webAction(String id,String value){if(OreAppearances.applying)return;if(id.equals("search")){query=value;webPage=0;}else if(id.startsWith("group:")){filter=Math.clamp(Integer.parseInt(id.substring(6)),0,4);webPage=0;}else if(id.startsWith("edit:")){String key=id.substring(5);rows.stream().filter(r->r.key().equals(key)).findFirst().ifPresent(r->minecraft.gui.setScreen(new OreStyleScreen(this,draft,r,filtered())));}else switch(id){case "back"->onClose();case "apply"->{draft.enabled=true;message="Rechargement des ressources…";OreAppearances.apply(draft,v->message=v);}case "reset"->{draft.entries.clear();message="Styles effacés ; appliquez pour confirmer.";}case "previous"->webPage=Math.max(0,webPage-1);case "next"->webPage++;}}

}
