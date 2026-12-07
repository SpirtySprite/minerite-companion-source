package kiru.swing.modules;

import java.util.List;
import java.util.Arrays;
import kiru.swing.hud.UiTheme;
import kiru.swing.stats.StatsScreen;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import com.mojang.blaze3d.platform.InputConstants;


public final class KeybindScreen extends Screen implements kiru.swing.web.WebUi.InputHost {
    private int x,y,w,h,rows,page;private String query="",message="Click a binding to change it";private KeyMapping capture;
    private EditBox search;
    private final Screen parent;
    public KeybindScreen(){this(null);}
    public KeybindScreen(Screen parent){super(kiru.swing.i18n.FrenchUI.component("Raccourcis de "+kiru.swing.ui.ClientBrand.name()));this.parent=parent;}
    private List<KeyMapping> all(){return Arrays.stream(minecraft.options.keyMappings).filter(k->k.getName().startsWith("key.kiru.")).sorted(java.util.Comparator.comparing(k->Component.translatable(k.getName()).getString())).toList();}
    private List<KeyMapping> filtered(){return all().stream().filter(k->query.isBlank()||ModuleCatalog.matches(query,Component.translatable(k.getName()).getString(),k.getTranslatedKeyMessage().getString())).toList();}
    private List<KeyMapping> conflicts(KeyMapping key){return Arrays.stream(minecraft.options.keyMappings).filter(other->other!=key&&!key.isUnbound()&&!other.isUnbound()&&key.same(other)).toList();}
    @Override protected void init(){
        rowWidgets.clear();viewport.clear();w=Math.min(640,width-20);h=Math.min(420,height-20);x=(width-w)/2;y=(height-h)/2;rows=Math.max(1,(h-124)/42);
        search=addRenderableWidget(new EditBox(font,x+14,y+46,w-28,22,kiru.swing.i18n.FrenchUI.component("Search shortcuts")));search.addFormatter((value,index)->kiru.swing.front.FrontTheme.type(value,false).getVisualOrderText());search.setTextShadow(false);search.setHint(kiru.swing.i18n.FrenchUI.component("Search shortcuts"));search.setValue(query);search.setResponder(v->{query=v;page=0;rebuildRows();});

        buildRows();
        button(parent==null?"Module hub":"Retour",x+14,y+h-30,86,this::onClose);button("Tout rétablir",x+106,y+h-30,86,()->{for(var key:all())key.setKey(key.getDefaultKey());save();message="Raccourcis rétablis";rebuildWidgets();});
        button("<",x+w-72,y+h-30,24,()->{listScroll.pageButton();page=Math.max(0,page-1);rebuildWidgets();});button(">",x+w-40,y+h-30,24,()->{listScroll.pageButton();if((page+1)*rows<filtered().size())page++;rebuildWidgets();});
    kiru.swing.web.WebUi.attach(this,this::webModel,this::webAction);}
    private final kiru.swing.ui.ListScroll listScroll=new kiru.swing.ui.ListScroll();private final kiru.swing.ui.WidgetViewport viewport=new kiru.swing.ui.WidgetViewport();
    private final java.util.List<net.minecraft.client.gui.components.AbstractWidget> rowWidgets=new java.util.ArrayList<>();
    private void rebuildRows(){for(var widget:rowWidgets)removeWidget(widget);rowWidgets.clear();viewport.clear();listScroll.reset();buildRows();}
    private void buildRows(){
        var list=filtered();page=Math.min(page,Math.max(0,(list.size()-1)/rows));
        for(int i=0;i<list.size();i++){
            var key=list.get(i);int ry=y+78+i*42;
            var bind=new StatsScreen.FlatButton(x+w-172,ry+4,72,capture==key?"Press key...":key.getTranslatedKeyMessage().getString(),()->{capture=key;message="Press a key or mouse button / Esc cancels / Delete clears";rebuildWidgets();});
            var clash=conflicts(key);bind.setTooltip(Tooltip.create(kiru.swing.i18n.FrenchUI.component(clash.isEmpty()?"Click, then press a key or mouse button":"Also used by: "+clash.stream().map(k->Component.translatable(k.getName()).getString()).collect(java.util.stream.Collectors.joining(", ")))));
            rowWidgets.add(addRenderableWidget(bind));viewport.add(bind);
            var reset=new StatsScreen.FlatButton(x+w-94,ry+4,36,"Reset",()->{key.setKey(key.getDefaultKey());save();message="Shortcut restored";rebuildWidgets();});reset.setTooltip(Tooltip.create(kiru.swing.i18n.FrenchUI.component("Restore default: "+key.getDefaultKey().getDisplayName().getString())));rowWidgets.add(addRenderableWidget(reset));viewport.add(reset);
            var clear=new StatsScreen.FlatButton(x+w-52,ry+4,36,"Clear",()->{key.setKey(InputConstants.UNKNOWN);save();message="Shortcut unbound";rebuildWidgets();});rowWidgets.add(addRenderableWidget(clear));viewport.add(clear);
        }
    }
    private void button(String text,int a,int b,int width,Runnable run){addRenderableWidget(new StatsScreen.FlatButton(a,b,width,text,run));}
    private void save(){KeyMapping.resetMapping();minecraft.options.save();}
    private void assign(InputConstants.Key key){if(capture==null)return;capture.setKey(key);var clashes=conflicts(capture);message=clashes.isEmpty()?"Shortcut saved":"Saved / conflict with "+Component.translatable(clashes.getFirst().getName()).getString();capture=null;save();rebuildWidgets();}
    @Override public boolean keyPressed(net.minecraft.client.input.KeyEvent e){if(capture!=null){if(e.key()==com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE){capture=null;message="Binding cancelled";rebuildWidgets();}else assign(e.key()==com.mojang.blaze3d.platform.InputConstants.KEY_DELETE||e.key()==com.mojang.blaze3d.platform.InputConstants.KEY_BACKSPACE?InputConstants.UNKNOWN:InputConstants.getKey(e));return true;}return kiru.swing.ui.NativeSearch.shortcut(this,e,search)||super.keyPressed(e);}
    @Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent e,boolean twice){if(capture!=null){assign(InputConstants.Type.MOUSE.getOrCreate(e.button()));return true;}return viewport.click(e,()->super.mouseClicked(e,twice));}
    @Override public boolean mouseScrolled(double mx,double my,double dx,double dy){if(capture!=null)return true;if(mx<x+12||mx>x+w-12||my<y+78||my>=y+78+rows*42-6)return false;page=listScroll.wheel(dy);return true;}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
        UiTheme.screen(g,x,y,w,h);UiTheme.label(g,"Raccourcis",x+16,y+15,w-32,1.25f,UiTheme.TEXT,true);String hint=capture==null?"Keyboard and mouse / conflicts include other mods":"Waiting for input";UiTheme.menuTitle(g,font,hint,x+16,y+32,.75f,UiTheme.MUTED);
        var list=filtered();int offset=listScroll.prepare(page,list.size(),1,42,rows*42-6);viewport.move(offset,x+12,y+78,w-24,rows*42-6);g.enableScissor(x+12,y+78,x+w-12,y+78+rows*42-6);for(int i=Math.max(0,offset/42);i<Math.min(list.size(),offset/42+rows+2);i++){
            var key=list.get(i);int ry=y+78+i*42-offset;UiTheme.rounded(g,x+12,ry,w-24,36,kiru.swing.ui.ClientSkin.PANEL);int labelWidth=w-196;
            UiTheme.menuTitle(g,font,kiru.swing.i18n.FrenchUI.trim(font,Component.translatable(key.getName()).getString(),(int)(labelWidth/.85)),x+20,ry+7,.85f,UiTheme.TEXT);
            var clash=conflicts(key);String state=clash.isEmpty()?(key.isUnbound()?"Unbound":"Ready"):"Conflict: "+Component.translatable(clash.getFirst().getName()).getString();UiTheme.menuTitle(g,font,kiru.swing.i18n.FrenchUI.trim(font,state,(int)(labelWidth/.7)),x+20,ry+22,.7f,clash.isEmpty()?UiTheme.MUTED:UiTheme.GOLD);
        }
        g.disableScissor();listScroll.bar(g,x+w-14,y+78,rows*42-6);
        if(list.isEmpty())UiTheme.label(g,"Aucun raccourci trouvé",x+22,y+91,w-44,1,UiTheme.MUTED,false);
        UiTheme.menuTitle(g,font,kiru.swing.i18n.FrenchUI.trim(font,message,(int)((w-32)/.75)),x+16,y+h-47,.75f,UiTheme.MUTED);String count=(page+1)+"/"+Math.max(1,(list.size()+rows-1)/rows);UiTheme.menuTitle(g,font,count,x+w-112,y+h-24,.75f,UiTheme.MUTED);viewport.render(this,g,mx,my,dt);
    }
    @Override public void onClose(){capture=null;minecraft.gui.setScreen(parent==null?new HubScreen():parent);}
    @Override public boolean isPauseScreen(){return false;}

    private com.google.gson.JsonObject webModel(){var m=kiru.swing.web.WebCollection.page("Raccourcis","Vos touches et les conflits avec les autres mods.",query);m.addProperty("status",capture==null?kiru.swing.i18n.FrenchUI.text(message):"Appuyez sur une touche · Échap : annuler · Suppr : effacer");for(var key:filtered()){var clashes=conflicts(key);String help=clashes.isEmpty()?key.isUnbound()?"Aucune touche attribuée":"Disponible":"Conflit avec "+clashes.stream().map(k->Component.translatable(k.getName()).getString()).collect(java.util.stream.Collectors.joining(", "));var e=kiru.swing.web.WebCollection.entry("",Component.translatable(key.getName()).getString(),help,"","",capture==key);kiru.swing.web.WebCollection.action(e,"bind:"+key.getName(),capture==key?"Appuyez…":key.getTranslatedKeyMessage().getString());kiru.swing.web.WebCollection.action(e,"reset:"+key.getName(),"Rétablir");kiru.swing.web.WebCollection.action(e,"clear:"+key.getName(),"Effacer");m.getAsJsonArray("entries").add(e);}kiru.swing.web.WebCollection.footer(m,"back","Retour");kiru.swing.web.WebCollection.footer(m,"reset-all","Rétablir les raccourcis");return m;}
    private void webAction(String id,String value){if(id.equals("search")){query=value;return;}if(id.equals("back")){onClose();return;}if(id.equals("reset-all")){for(var k:all())k.setKey(k.getDefaultKey());save();return;}for(var key:all()){if(id.equals("bind:"+key.getName()))capture=key;else if(id.equals("reset:"+key.getName())){key.setKey(key.getDefaultKey());save();}else if(id.equals("clear:"+key.getName())){key.setKey(InputConstants.UNKNOWN);save();}}}
    @Override public boolean webKey(net.minecraft.client.input.KeyEvent e,boolean down){if(capture==null||!down)return false;if(e.key()==InputConstants.KEY_ESCAPE){capture=null;message="Binding cancelled";}else assign(e.key()==InputConstants.KEY_DELETE||e.key()==InputConstants.KEY_BACKSPACE?InputConstants.UNKNOWN:InputConstants.getKey(e));return true;}
    @Override public boolean webMouse(int type,double x,double y,int button){if(capture==null||type!=1)return false;assign(InputConstants.Type.MOUSE.getOrCreate(button));return true;}

}
