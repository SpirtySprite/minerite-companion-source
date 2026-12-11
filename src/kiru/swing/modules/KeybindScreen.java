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
    private enum Filter {
        ALL("Tous"), CONFLICT("Partagées"), UNBOUND("Sans touche");
        final String label;
        Filter(String label){this.label=label;}
    }
    private Filter filter=Filter.ALL;
    private final java.util.EnumMap<Filter,kiru.swing.ui.ListScroll.Position> places=new java.util.EnumMap<>(Filter.class);
    private kiru.swing.ui.ListScroll.Position pendingPlace;
    private int x,y,w,h,rows,page;
    private String query="",message="Choisissez la touche à modifier.";
    private KeyMapping capture;
    private EditBox search;
    private final Screen parent;
    public KeybindScreen(){this(null);}
    public KeybindScreen(Screen parent){super(kiru.swing.i18n.FrenchUI.component("Raccourcis de "+kiru.swing.ui.ClientBrand.name()));this.parent=parent;}
    public KeybindScreen(Screen parent,String bindingName){
        this(parent);
        query=Component.translatable(bindingName).getString();
    }
    private List<KeyMapping> all(){return Arrays.stream(minecraft.options.keyMappings).filter(k->k.getName().startsWith("key.kiru.")).sorted(java.util.Comparator.comparing(k->Component.translatable(k.getName()).getString())).toList();}
    private String actionName(KeyMapping key){return Component.translatable(key.getName()).getString();}
    private String clashNames(List<KeyMapping> clashes){
        return clashes.stream().map(key->{
            String name=actionName(key);
            if(key.getCategory()==KeyMapping.Category.DEBUG)return name+" (débogage)";
            if(key.getCategory()==KeyMapping.Category.CREATIVE)return name+" (créatif)";
            return name;
        }).collect(java.util.stream.Collectors.joining(", "));
    }
    private boolean matches(KeyMapping key,List<KeyMapping> clashes){
        if(filter==Filter.CONFLICT&&clashes.isEmpty()||filter==Filter.UNBOUND&&!key.isUnbound())return false;
        return query.isBlank()||ModuleCatalog.matches(query,actionName(key),key.getTranslatedKeyMessage().getString(),clashNames(clashes));
    }
    private List<KeyMapping> filtered(){
        var keys=all();
        if(query.isBlank()&&filter==Filter.ALL)return keys;
        if(query.isBlank()&&filter==Filter.UNBOUND)return keys.stream().filter(KeyMapping::isUnbound).toList();
        return keys.stream().filter(k->matches(k,conflicts(k))).toList();
    }
    private void browse(Filter next,String text){
        if(filter==next&&query.equals(text))return;
        if(query.isBlank())places.put(filter,listScroll.position());
        filter=next;query=text;page=0;pendingPlace=query.isBlank()?places.get(filter):null;
        rebuildRows();
    }
    private List<KeyMapping> conflicts(KeyMapping key){
        if(key.isUnbound())return List.of();
        return Arrays.stream(minecraft.options.keyMappings).filter(other->other!=key&&key.same(other)).toList();
    }
    @Override protected void init(){
        rowWidgets.clear();viewport.clear();w=Math.min(640,width-20);h=Math.min(420,height-20);x=(width-w)/2;y=(height-h)/2;rows=Math.max(1,(h-124)/42);
        search=addRenderableWidget(new EditBox(font,x+14,y+46,w-28,22,kiru.swing.i18n.FrenchUI.component("Search shortcuts")));search.addFormatter((value,index)->kiru.swing.front.FrontTheme.type(value,false).getVisualOrderText());search.setTextShadow(false);search.setHint(kiru.swing.i18n.FrenchUI.component("Search shortcuts"));search.setMaxLength(Math.max(80,query.length()));search.setValue(query);search.setResponder(v->browse(filter,v));
        int tabX=x+w-187;
        for(var tab:Filter.values()){
            var tabButton=addRenderableWidget(new StatsScreen.FlatButton(tabX,y+8,56,tab.label,()->{browse(tab,query);rebuildWidgets();}));
            tabButton.active=tab!=filter;
            tabX+=58;
        }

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
            String binding=capture==key?"Appuyez…":key.isUnbound()?"Sans touche":key.getTranslatedKeyMessage().getString();
            var bind=new StatsScreen.FlatButton(x+w-184,ry+4,72,binding,()->startCapture(key));
            var clash=conflicts(key);bind.setTooltip(Tooltip.create(kiru.swing.i18n.FrenchUI.component(clash.isEmpty()?"Click, then press a key or mouse button":"Also used by: "+clash.stream().map(k->Component.translatable(k.getName()).getString()).collect(java.util.stream.Collectors.joining(", ")))));
            rowWidgets.add(addRenderableWidget(bind));viewport.add(bind);
            var reset=new StatsScreen.FlatButton(x+w-108,ry+4,52,"Rétablir",()->setBinding(key,key.getDefaultKey()));
            reset.setTooltip(Tooltip.create(Component.literal("Par défaut · "+key.getDefaultKey().getDisplayName().getString())));
            rowWidgets.add(addRenderableWidget(reset));viewport.add(reset);
            var clear=new StatsScreen.FlatButton(x+w-52,ry+4,40,"Effacer",()->setBinding(key,InputConstants.UNKNOWN));
            clear.active=!key.isUnbound();rowWidgets.add(addRenderableWidget(clear));viewport.add(clear);
        }
    }
    private void button(String text,int a,int b,int width,Runnable run){addRenderableWidget(new StatsScreen.FlatButton(a,b,width,text,run));}
    private void save(){KeyMapping.resetMapping();minecraft.options.save();}
    private void startCapture(KeyMapping key){
        capture=key;
        message="Appuyez sur une touche ou un bouton de souris. Échap annule, Suppr efface.";
        rebuildWidgets();
    }
    private void setBinding(KeyMapping mapping,InputConstants.Key key){
        mapping.setKey(key);
        capture=null;
        save();
        var clashes=conflicts(mapping);
        message=actionName(mapping)+" · "+(mapping.isUnbound()?"Sans touche":mapping.getTranslatedKeyMessage().getString());
        if(!clashes.isEmpty())message+=" · Aussi utilisé par "+clashNames(clashes);
        rebuildWidgets();
    }
    private void assign(InputConstants.Key key){if(capture!=null)setBinding(capture,key);}
    private void captureKey(net.minecraft.client.input.KeyEvent event){
        if(event.isEscape()){
            capture=null;message="Modification annulée.";rebuildWidgets();
        }else{
            boolean clear=event.key()==InputConstants.KEY_DELETE||event.key()==InputConstants.KEY_BACKSPACE;
            assign(clear?InputConstants.UNKNOWN:InputConstants.getKey(event));
        }
    }
    @Override public boolean keyPressed(net.minecraft.client.input.KeyEvent event){
        if(capture!=null){captureKey(event);return true;}
        if(event.isEscape()&&search.isFocused()&&!query.isEmpty()){search.setValue("");return true;}
        return kiru.swing.ui.NativeSearch.shortcut(this,event,search)||super.keyPressed(event);
    }
    @Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent e,boolean twice){if(capture!=null){assign(InputConstants.Type.MOUSE.getOrCreate(e.button()));return true;}return viewport.click(e,()->super.mouseClicked(e,twice));}
    @Override public boolean mouseScrolled(double mx,double my,double dx,double dy){if(capture!=null)return true;if(mx<x+12||mx>x+w-12||my<y+78||my>=y+78+rows*42-6)return false;page=listScroll.wheel(dy);return true;}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
        UiTheme.screen(g,x,y,w,h);UiTheme.label(g,"Raccourcis",x+16,y+15,w-207,1.25f,UiTheme.TEXT,true);
        String hint=capture==null?"Clavier et souris":"Nouvelle touche pour "+actionName(capture)+" · Échap pour annuler";
        UiTheme.label(g,hint,x+16,y+32,w-32,.75f,UiTheme.MUTED,false);
        var list=filtered();
        int offset=listScroll.prepare(page,list.size(),1,42,rows*42-6);
        if(pendingPlace!=null){page=listScroll.restore(pendingPlace);pendingPlace=null;offset=(int)Math.round(listScroll.motion.position());}
        viewport.move(offset,x+12,y+78,w-24,rows*42-6);g.enableScissor(x+12,y+78,x+w-12,y+78+rows*42-6);for(int i=Math.max(0,offset/42);i<Math.min(list.size(),offset/42+rows+2);i++){
            var key=list.get(i);int ry=y+78+i*42-offset;UiTheme.rounded(g,x+12,ry,w-24,36,kiru.swing.ui.ClientSkin.PANEL);int labelWidth=w-210;
            UiTheme.menuTitle(g,font,kiru.swing.i18n.FrenchUI.trim(font,Component.translatable(key.getName()).getString(),(int)(labelWidth/.85)),x+20,ry+7,.85f,UiTheme.TEXT);
            var clash=conflicts(key);String state=clash.isEmpty()?(key.isUnbound()?"Sans touche":"Attribué"):"Aussi utilisé par "+Component.translatable(clash.getFirst().getName()).getString();UiTheme.menuTitle(g,font,kiru.swing.i18n.FrenchUI.trim(font,state,(int)(labelWidth/.7)),x+20,ry+22,.7f,clash.isEmpty()?UiTheme.MUTED:UiTheme.GOLD);
        }
        g.disableScissor();listScroll.bar(g,x+w-14,y+78,rows*42-6);
        if(list.isEmpty())UiTheme.label(g,"Aucun raccourci trouvé",x+22,y+91,w-44,1,UiTheme.MUTED,false);
        UiTheme.menuTitle(g,font,kiru.swing.i18n.FrenchUI.trim(font,message,(int)((w-32)/.75)),x+16,y+h-47,.75f,UiTheme.MUTED);String count=(page+1)+"/"+Math.max(1,(list.size()+rows-1)/rows);UiTheme.menuTitle(g,font,count,x+w-112,y+h-24,.75f,UiTheme.MUTED);viewport.render(this,g,mx,my,dt);
    }
    @Override public void onClose(){capture=null;minecraft.gui.setScreen(parent==null?new HubScreen():parent);}
    @Override public boolean isPauseScreen(){return false;}

    private com.google.gson.JsonObject webModel(){
        var model=kiru.swing.web.WebCollection.page("Raccourcis","",query);
        model.addProperty("presentation","keybindings");
        model.addProperty("filter",filter.name());
        model.addProperty("status",message);
        model.addProperty("capture",capture==null?"":actionName(capture));
        var keys=all();
        int shared=0,unbound=0;
        for(var key:keys){
            var clashes=conflicts(key);
            if(!clashes.isEmpty())shared++;
            if(key.isUnbound())unbound++;
            if(!matches(key,clashes))continue;
            var row=kiru.swing.web.WebUi.object("id",key.getName(),"label",actionName(key),
                "binding",key.isUnbound()?"Sans touche":key.getTranslatedKeyMessage().getString(),
                "defaultKey",key.getDefaultKey().getDisplayName().getString(),"clashes",clashNames(clashes));
            row.addProperty("unbound",key.isUnbound());
            row.addProperty("listening",capture==key);
            model.getAsJsonArray("entries").add(row);
        }
        for(var tab:Filter.values()){
            int count=switch(tab){case ALL->keys.size();case CONFLICT->shared;case UNBOUND->unbound;};
            kiru.swing.web.WebCollection.nav(model,"filter:"+tab.name(),tab.label+" · "+count,tab==filter);
        }
        return model;
    }
    private void webAction(String id,String value){
        if(id.equals("search")){browse(filter,value);return;}
        if(id.equals("back")){onClose();return;}
        if(id.equals("reset-all")){
            for(var key:all())key.setKey(key.getDefaultKey());
            save();message="Raccourcis rétablis.";rebuildWidgets();return;
        }
        for(var tab:Filter.values())if(id.equals("filter:"+tab.name())){browse(tab,query);return;}
        for(var key:all()){
            if(id.equals("bind:"+key.getName())){startCapture(key);return;}
            if(id.equals("reset:"+key.getName())){setBinding(key,key.getDefaultKey());return;}
            if(id.equals("clear:"+key.getName())){setBinding(key,InputConstants.UNKNOWN);return;}
        }
    }
    @Override public boolean webKey(net.minecraft.client.input.KeyEvent event,boolean down){
        if(capture==null||!down)return false;
        captureKey(event);return true;
    }
    @Override public boolean webMouse(int type,double x,double y,int button){if(capture==null||type!=1)return false;assign(InputConstants.Type.MOUSE.getOrCreate(button));return true;}

}
