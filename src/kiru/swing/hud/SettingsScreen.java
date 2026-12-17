package kiru.swing.hud;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import java.util.function.Consumer;
import java.util.function.DoubleSupplier;
import java.util.function.DoubleConsumer;
import kiru.swing.modules.HubScreen;
import kiru.swing.stats.StatsScreen;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;


public abstract class SettingsScreen extends Screen {
    protected MenuGeometry menu;
    private final String subtitle;
    private final Screen origin;
    private final List<Group> groups = new ArrayList<>();
    private String query = "";
    private kiru.swing.modules.ModuleWorkbench workbench;
    private String moduleView="options";
    private boolean essentialsMode=true;
    private record ChoiceSpec(List<String> labels,java.util.function.IntSupplier selected,java.util.function.IntConsumer change) {}
    private final java.util.Map<Row,ChoiceSpec> choices=new java.util.IdentityHashMap<>();
    private final java.util.Map<Row,String> rowRoles=new java.util.IdentityHashMap<>();
    public final void attachWorkbench(kiru.swing.modules.ModuleWorkbench scope,String view){workbench=scope;moduleView=view;}
    protected final boolean inWorkbench(){return workbench!=null;}
    protected final String scopedModule(){return inWorkbench()?workbench.id():"";}
    protected final Screen workbenchBack(){return workbench.back(moduleView);}
    private void moduleAction(String id){
        if(id.equals("module:essentials")){
            rememberBrowsePosition();
            essentialsMode=!essentialsMode;
            returnToCategory();
            return;
        }
        workbench.action(id,moduleView);
        if(minecraft.gui.screen()==this)rebuildWidgets();
    }

    private EditBox search;
    private List<Row> visibleRows = List.of();
    private final List<net.minecraft.client.gui.components.AbstractWidget> pageButtons = new ArrayList<>();
    private int group, page,lastScrollGroup=-1,lastScrollPage=-1;
    private final kiru.swing.ui.SmoothScroll scroll=new kiru.swing.ui.SmoothScroll();
    private final java.util.Map<net.minecraft.client.gui.components.AbstractWidget,Integer> rowWidgets=new java.util.LinkedHashMap<>();
    private final java.util.Map<String,Double> sliderDefaults=new java.util.HashMap<>();
    private record BrowsePosition(double row,boolean bottom){}
    private final java.util.Map<Integer,BrowsePosition> categoryPositions=new java.util.HashMap<>();
    private BrowsePosition pendingPosition;
    private int scrollStride=1;
    private int rowColumns=1;
    private int rowBands(){return Math.ceilDiv(visibleRows.size(),rowColumns);}
    private int categoryKey(){return showEssentials()?-1:group;}
    private BrowsePosition browsePosition(){
        return new BrowsePosition(scroll.target()/scrollStride*rowColumns,scroll.max()>0&&scroll.target()>=scroll.max());
    }
    private void rememberBrowsePosition(){
        if(query.isBlank())categoryPositions.put(categoryKey(),browsePosition());
    }
    private void returnToCategory(){
        query="";
        page=0;
        lastScrollGroup=-1;
        pendingPosition=categoryPositions.get(categoryKey());
        rebuildWidgets();
    }
    private void searchChanged(String value){
        if(query.equals(value))return;
        if(query.isBlank()&&value.isBlank()){query=value;return;}
        if(query.isBlank()&&!value.isBlank())rememberBrowsePosition();
        boolean leavingSearch=!query.isBlank()&&value.isBlank();
        query=value;
        page=0;
        lastScrollPage=-1;
        scroll.snap(0);
        if(leavingSearch)pendingPosition=categoryPositions.get(categoryKey());
        refreshRows();
    }
    private int offset(){return (int)Math.round(scroll.position());}
    protected void sliderDefault(String name,double value){sliderDefaults.put(kiru.swing.i18n.FrenchUI.text(name),value);}

    protected String message = "";
    private record Row(String label, String help, BooleanSupplier state, Runnable action, Supplier<String> text,
            Consumer<String> edit, DoubleSupplier number, DoubleConsumer change, double min, double max, String suffix, boolean precise) {
        Row {label=kiru.swing.i18n.FrenchUI.text(label);help=kiru.swing.i18n.FrenchUI.text(help);}
    }
    private record Group(String title, String help, boolean advanced, List<Row> rows) {
        Group {title=kiru.swing.i18n.FrenchUI.text(title);help=kiru.swing.i18n.FrenchUI.text(help);}
    }
    protected SettingsScreen(String title, String subtitle) { super(kiru.swing.i18n.FrenchUI.component(title)); this.subtitle = subtitle;
        var client=net.minecraft.client.Minecraft.getInstance();
        origin=client==null?null:client.gui.screen(); }
    protected abstract void describe();
    protected com.google.gson.JsonObject webPreview(){return null;}
    protected void addWebState(com.google.gson.JsonObject model){}
    protected String customizationModule(){return null;}
    protected void initialGroup(int index) { group = index; }
    protected int currentGroup() { return group; }
    protected final void showGroup(String title) {
        String translated=kiru.swing.i18n.FrenchUI.text(title);
        for(int i=0;i<groups.size();i++)if(groups.get(i).title().equals(translated)){chooseGroup(i);return;}
    }
    protected String backLabel() { return origin==null||origin instanceof HubScreen?"Modules":"Retour"; }
    protected boolean hasNativePreview(){return false;}
    @Override public void tick(){
        if(inWorkbench()&&!workbench.allowed())workbench.action("module:catalog",moduleView);
    }
    protected String defaultStatus() { return "Saved as you edit"; }
    protected boolean glyphPicker(){return false;}
    protected void group(String title) { group(title,"",false); }
    protected void group(String title,String help) { group(title,help,false); }
    protected void advancedGroup(String title,String help) { group(title,help,true); }
    private void group(String title,String help,boolean advanced) { groups.add(new Group(title,help,advanced,new ArrayList<>())); }
    private void row(Row row) { groups.getLast().rows().add(row); }
    protected final void identifyRow(String role){rowRoles.put(groups.getLast().rows().getLast(),role);}
    protected void toggle(String name,String help,BooleanSupplier state,Runnable action) { row(new Row(name,help,state,action,null,null,null,null,0,0,"",false)); }
    protected void info(String name,String help,Supplier<String> value) { row(new Row(name,help,null,null,value,null,null,null,0,0,"",false)); }
    protected void action(String name,String help,Supplier<String> value,Runnable action) { row(new Row(name,help,null,action,value,null,null,null,0,0,"",false)); }
    protected void choice(String name,String help,List<String> labels,java.util.function.IntSupplier selected,java.util.function.IntConsumer change){
        var translated=labels.stream().map(kiru.swing.i18n.FrenchUI::text).toList();
        Runnable open=()->minecraft.gui.setScreen(new kiru.swing.ui.SettingChoiceScreen(this,name,help,translated,selected.getAsInt(),index->{if(!inWorkbench()||workbench.allowed())change.accept(index);}));
        var item=new Row(name,help,null,open,()->translated.get(Math.clamp(selected.getAsInt(),0,translated.size()-1)),null,null,null,0,0,"",false);
        choices.put(item,new ChoiceSpec(translated,selected,change));row(item);
    }
    protected void field(String name,String help,Supplier<String> value,Consumer<String> edit) { row(new Row(name,help,null,null,value,edit,null,null,0,0,"",false)); }
    protected boolean submitTextField() { return false; }
    protected void slider(String name,String help,DoubleSupplier value,double min,double max,String suffix,DoubleConsumer change) { row(new Row(name,help,null,null,null,null,value,change,min,max,suffix,false)); }
    protected void preciseSlider(String name,String help,DoubleSupplier value,double min,double max,String suffix,DoubleConsumer change) { row(new Row(name,help,null,null,null,null,value,change,min,max,suffix,true)); }
    @Override protected void init() {
        var previousMenu=menu;
        menu=MenuGeometry.fit(width,height,hasNativePreview());if(inWorkbench())menu=menu.withToolbar(); groups.clear();choices.clear();rowRoles.clear(); sliderDefaults.clear();describe();if(groups.size()==1&&!useSideNavigation())menu=menu.withoutTabs(); group=Math.min(group,groups.size()-1);
        if(previousMenu!=null&&pendingPosition==null&&lastScrollGroup==group&&
            (previousMenu.contentHeight()!=menu.contentHeight()||previousMenu.contentWidth()!=menu.contentWidth()||scrollStride!=menu.rowY(1)-menu.rowY(0)))
            pendingPosition=browsePosition();
        var m=menu;
        var selected=groups.get(group);
        var searchWidth=Math.clamp(m.width()/3,96,184);
        search=addRenderableWidget(new EditBox(font,m.x()+m.width()-searchWidth-16,m.y()+9,searchWidth,20,
            Component.literal("Rechercher un réglage")));
        search.setMaxLength(80);
        search.setHint(kiru.swing.front.FrontTheme.type(glyphPicker()?"Rechercher un glyphe…":"Rechercher un réglage…",false));
        search.setValue(query);
        search.setResponder(this::searchChanged);
        if(inWorkbench()){
            int x=m.x()+16,y=tabY()-24,w=m.width()-32;
            var routes=new ArrayList<>(List.of("module:options","module:appearance"));
            var labels=new ArrayList<>(List.of("Réglages","Apparence"));
            if(workbench.hasHud()){routes.add("module:hud");labels.add("HUD");}
            routes.add("module:toggle");labels.add(workbench.enabled()?"Activé":"Désactivé");
            routes.add("module:favourite");labels.add(workbench.favourite()?"Épinglé":"Épingler");
            if(moduleView.equals("options")){routes.add("module:essentials");labels.add(essentialsMode?"Tous les réglages":"Essentiel");}
            int cell=Math.min(96,w/routes.size());
            for(int i=0;i<routes.size();i++){
                String route=routes.get(i);
                var control=addRenderableWidget(new kiru.swing.ui.SectionTabs.Tab(x+i*cell,y,cell-2,labels.get(i),route.equals("module:"+moduleView),()->moduleAction(route)));
                control.active=workbench.allowed();
            }
        }
        if(useSideNavigation()) {
            int navRows=Math.max(1,(m.height()-140)/29),navStart=group/navRows*navRows;
            for(int i=navStart;i<Math.min(groups.size(),navStart+navRows);i++){int index=i; addRenderableWidget(new Choice(m.x()+12,m.y()+71+(i-navStart)*29,m.rail()-24,groups.get(i).title(),group==i,()->chooseGroup(index)));}
            if(groups.size()>navRows){
                var prev=addRenderableWidget(new StatsScreen.FlatButton(m.x()+12,m.y()+m.height()-70,50,"‹",()->chooseGroup(group-1)));
                var next=addRenderableWidget(new StatsScreen.FlatButton(m.x()+68,m.y()+m.height()-70,50,"›",()->chooseGroup(group+1)));
                prev.active=group>0;next.active=group+1<groups.size();
            }
        } else if(groups.size()>1){
            kiru.swing.ui.SectionTabs.add(m.x()+16,tabY(),m.width()-32,groups.stream().map(Group::title).toList(),group,95,this::chooseGroup,button->addRenderableWidget(button));

        }
        addRenderableWidget(new StatsScreen.FlatButton(m.x()+16,m.y()+m.height()-31,88,inWorkbench()&&moduleView.equals("options")?"‹ Modules":backLabel(),this::onClose));
        if(inWorkbench()&&!moduleView.equals("options"))
            addRenderableWidget(new StatsScreen.FlatButton(m.x()+109,m.y()+m.height()-31,64,"Modules",()->moduleAction("module:catalog")));
        rowWidgets.clear();pageButtons.clear();refreshRows();
        kiru.swing.web.WebUi.attach(this,this::webModel,this::webAction);
    }

    private boolean useSideNavigation(){return !inWorkbench()&&kiru.swing.ui.UiOptions.current.layout==kiru.swing.ui.UiOptions.Layout.RAIL&&menu.rail()>0;}
    private int tabY(){return menu.y()+(menu.height()<300?34:43)+(inWorkbench()?24:0);}
    private void chooseGroup(int index){
        rememberBrowsePosition();
        essentialsMode=false;
        group=Math.clamp(index,0,groups.size()-1);
        returnToCategory();
    }

    private void refreshRows(){
        for(var widget:rowWidgets.keySet())removeWidget(widget);
        for(var button:pageButtons)removeWidget(button);
        rowWidgets.clear();pageButtons.clear();
        var m=menu;
        visibleRows=query.isBlank()?(showEssentials()?essentialRows():groups.get(group).rows()):groups.stream()
            .flatMap(section->section.rows().stream().filter(row->kiru.swing.modules.ModuleCatalog.matches(query,section.title(),row.label(),row.help(),rowRoles.getOrDefault(row,"").startsWith("destination:")?row.text().get():"")))
            .toList();
        boolean destinations=query.isBlank()&&!visibleRows.isEmpty()&&visibleRows.stream().allMatch(row->rowRoles.getOrDefault(row,"").startsWith("destination:"));
        rowColumns=destinations&&m.contentWidth()>=390?2:1;
        page=Math.min(page,Math.max(0,(rowBands()-1)/m.rows()));
        int step=m.rowY(1)-m.rowY(0);
        scroll.range(Math.max(0,(rowBands()-1)*step+35),m.contentHeight());
        scrollStride=step;
        if(pendingPosition!=null){
            scroll.snap(pendingPosition.bottom()?scroll.max():pendingPosition.row()/rowColumns*step);
            pendingPosition=null;
            page=scrollPage();
        }else if(lastScrollGroup!=group)scroll.snap(page*m.rows()*step);
        else if(lastScrollPage!=page)scroll.target(page*m.rows()*step,System.nanoTime());
        lastScrollGroup=group;lastScrollPage=page;rowWidgets.clear();int rowStart=children().size();
        for(int i=0;i<visibleRows.size();i++){
            Row row=visibleRows.get(i); int y=m.rowY(i/rowColumns),w=(m.contentWidth()-6*(rowColumns-1))/rowColumns,x=m.contentX()+i%rowColumns*(w+6);
            if(row.state()!=null){addRenderableWidget(new SettingToggle(x,y,w,row.label(),row.help(),row.state(),()->{row.action().run();if(minecraft.gui.screen()==this)rebuildWidgets();}));}
            else if(row.number()!=null){
                boolean editable=row.precise()||inWorkbench();
                var slider=addRenderableWidget(new SettingSlider(x,y,editable?w-76:w,row,sliderDefaults.getOrDefault(row.label(),Double.NaN)));
                slider.setTooltip(net.minecraft.client.gui.components.Tooltip.create(kiru.swing.i18n.FrenchUI.component(row.help())));
                if(sliderDefaults.containsKey(row.label()))slider.setTooltip(net.minecraft.client.gui.components.Tooltip.create(kiru.swing.i18n.FrenchUI.component(row.help()+"\nTrait : valeur par défaut ("+number(sliderDefaults.get(row.label()))+row.suffix()+")")));
                if(editable){
                    var edit=addRenderableWidget(new EditBox(font,x+w-68,y+5,68,24,kiru.swing.i18n.FrenchUI.component(row.label())));
                    slider.precisionBox=edit;edit.setMaxLength(16);edit.setValue(number(row.number().getAsDouble()));
                    edit.setTooltip(net.minecraft.client.gui.components.Tooltip.create(kiru.swing.i18n.FrenchUI.component(row.help()+" / Enter "+row.min()+" to "+row.max()+row.suffix())));
                    edit.setResponder(text->{if(slider.syncing)return;try{double value=Double.parseDouble(text.replace(',','.'));if(!Double.isFinite(value)||value<row.min()||value>row.max()){edit.setTextColor(0xFFFF8888);return;}row.change().accept(value);slider.syncValue();edit.setTextColor(UiTheme.TEXT);}catch(NumberFormatException invalid){edit.setTextColor(0xFFFF8888);}});
                }
            }
            else if(row.edit()!=null){
                int label=Math.max(70,w/3); var edit=addRenderableWidget(new EditBox(font,x+label,y+5,w-label,24,kiru.swing.i18n.FrenchUI.component(row.label())));
                edit.addFormatter((value,index)->kiru.swing.front.FrontTheme.type(value,false).getVisualOrderText());edit.setTextShadow(false);edit.setMaxLength(256); edit.setValue(row.text().get());edit.setResponder(row.edit());edit.setTooltip(net.minecraft.client.gui.components.Tooltip.create(kiru.swing.i18n.FrenchUI.component(row.help())));
            } else {addRenderableWidget(new SettingAction(x,y,w,row,rowRoles.getOrDefault(row,""),()->{if(row.action()!=null){row.action().run();if(minecraft.gui.screen()==this)rebuildWidgets();}}));}
        }
        for(int i=rowStart;i<children().size();i++)if(children().get(i) instanceof net.minecraft.client.gui.components.AbstractWidget widget)rowWidgets.put(widget,widget.getY());
        if(rowBands()>m.rows()){
            int last=(rowBands()-1)/m.rows();
            var previous=addRenderableWidget(new StatsScreen.FlatButton(m.x()+m.width()-70,m.y()+m.height()-31,24,"‹",()->{lastScrollPage=-1;page--;refreshRows();}));
            var next=addRenderableWidget(new StatsScreen.FlatButton(m.x()+m.width()-40,m.y()+m.height()-31,24,"›",()->{lastScrollPage=-1;page++;refreshRows();}));
            previous.active=page>0;next.active=page<last;pageButtons.add(previous);pageButtons.add(next);
        }
    }
    private boolean showEssentials(){return inWorkbench()&&moduleView.equals("options")&&essentialsMode;}
    private String activeSectionTitle(){return showEssentials()?"Essentiel":groups.get(group).title();}
    private List<Row> essentialRows(){
        var all=new ArrayList<Row>();var descriptors=new ArrayList<kiru.swing.ui.ModuleSettingsPresentation.Setting>();
        for(var section:groups)for(var item:section.rows()){
            all.add(item);descriptors.add(new kiru.swing.ui.ModuleSettingsPresentation.Setting(item.label(),item.action()==null&&item.state()==null&&item.number()==null&&item.edit()==null,section.advanced()));
        }
        if (scopedModule().equals("textrules") || scopedModule().equals("crates")) return all;
        var preferred=kiru.swing.ui.ModuleSettingsPresentation.preferred(inWorkbench()?workbench.id():"").stream().map(kiru.swing.i18n.FrenchUI::text).toList();
        return kiru.swing.ui.ModuleSettingsPresentation.choose(descriptors,preferred).stream().map(all::get).toList();
    }
    private com.google.gson.JsonObject webRow(Row row,int category,int index){
        var choice=choices.get(row);
        String type=choice!=null?"choice":row.state()!=null?"toggle":row.number()!=null?"slider":row.edit()!=null?"field":row.action()!=null?"action":"info";
        var item=kiru.swing.web.WebUi.object("id","row:"+category+":"+index,"label",row.label(),"help",row.help(),"type",type,"disabled",inWorkbench()&&!workbench.allowed());
        if(rowRoles.containsKey(row))item.addProperty("role",rowRoles.get(row));
        if(choice!=null){item.add("choices",new com.google.gson.Gson().toJsonTree(choice.labels()));item.addProperty("selected",choice.selected().getAsInt());}
        if(row.state()!=null)item.addProperty("checked",row.state().getAsBoolean());
        if(row.text()!=null)item.addProperty("value",row.edit()!=null?row.text().get():kiru.swing.i18n.FrenchUI.text(row.text().get()));
        if(row.number()!=null){item.addProperty("value",row.number().getAsDouble());item.addProperty("min",row.min());item.addProperty("max",row.max());item.addProperty("suffix",row.suffix());item.addProperty("precise",true);item.addProperty("fine",row.precise());item.addProperty("increment",row.precise()?(row.suffix().strip().equals("s")?.1:row.suffix().contains("×")?.25:Math.min(1,(row.max()-row.min())/10)):Math.min(1,row.max()-row.min()));item.addProperty("step",row.precise()?.01:Math.min(1,(row.max()-row.min())/100));Double def=sliderDefaults.get(row.label());if(def!=null)item.addProperty("default",def);}
        return item;
    }
    private com.google.gson.JsonObject webModel(){
        var model=kiru.swing.web.WebUi.page("settings",getTitle().getString(),subtitle);
        if(glyphPicker()){
            model.addProperty("glyphPicker",true);
            model.addProperty("status",defaultStatus());
            var items=new com.google.gson.JsonArray();
            var rows=groups.getFirst().rows();
            for(int j=0;j<rows.size();j++)items.add(webRow(rows.get(j),0,j));
            model.add("rows",items);
            var footer=new com.google.gson.JsonArray();
            footer.add(kiru.swing.web.WebUi.object("id","back","label","Retour"));
            model.add("footer",footer);
            return model;
        }
        String moduleId=customizationModule();
        if(moduleId!=null)model.addProperty("customizationModule",moduleId);
        var navigation=new com.google.gson.JsonArray();var sections=new com.google.gson.JsonArray();
        for(int i=0;i<groups.size();i++){var category=groups.get(i);navigation.add(kiru.swing.web.WebUi.object("id","group:"+i,"label",category.title(),"help",category.help(),"advanced",category.advanced(),"selected",group==i));var rows=new com.google.gson.JsonArray();for(int j=0;j<category.rows().size();j++)rows.add(webRow(category.rows().get(j),i,j));var section=kiru.swing.web.WebUi.object("id","group:"+i,"title",category.title(),"help",category.help(),"advanced",category.advanced(),"rows",rows,"selected",group==i);sections.add(section);if(group==i)model.add("rows",rows);}
        if(inWorkbench()&&moduleView.equals("options")){
            var basic=new com.google.gson.JsonArray();
            for(var item:essentialRows())for(int i=0;i<groups.size();i++)for(int j=0;j<groups.get(i).rows().size();j++)if(groups.get(i).rows().get(j)==item)basic.add(webRow(item,i,j));
            model.add("essentials",basic);
            addWebState(model);
        }
        HudProfiles.describe(model);
        if(inWorkbench())model.add("module",workbench.model(moduleView));model.add("navigation",navigation);model.add("sections",sections);var preview=webPreview();if(preview!=null)model.add("preview",preview);model.addProperty("section",groups.get(group).title());model.addProperty("status",kiru.swing.i18n.FrenchUI.text(message.isEmpty()?defaultStatus():message));model.add("footer",new com.google.gson.Gson().toJsonTree(java.util.List.of(kiru.swing.web.WebUi.object("id","back","label",kiru.swing.i18n.FrenchUI.text(inWorkbench()?"Retour":backLabel())))));return model;
    }
    private void webAction(String id,String value){
        if(HudProfiles.handle(id,value))return;
        if(id.equals("client:shortcuts")){minecraft.gui.setScreen(new kiru.swing.modules.KeybindScreen(this));return;}
        if(id.equals("client:settings")){minecraft.gui.setScreen(new kiru.swing.ui.CompanionSettingsScreen(this));return;}
        if(id.equals("client:modules")){minecraft.gui.setScreen(new HubScreen());return;}
        if(id.equals("client:hud")){minecraft.gui.setScreen(new HudEditor(null,this));return;}
        if(id.equals("back")){onClose();return;}if(inWorkbench()&&id.startsWith("module:")){moduleAction(id);return;}if(inWorkbench()&&!workbench.allowed())return;if(id.startsWith("group:")){int next=Integer.parseInt(id.substring(6));if(next!=group&&next>=0&&next<groups.size()){group=next;page=0;rebuildWidgets();}return;}
        var parts=id.split(":");if(parts.length!=3||!parts[0].equals("row"))return;int category=Integer.parseInt(parts[1]),index=Integer.parseInt(parts[2]);if(category<0||category>=groups.size()||index<0||index>=groups.get(category).rows().size())return;var row=groups.get(category).rows().get(index);
        var choice=choices.get(row);if(choice!=null){try{int selected=Integer.parseInt(value);if(selected>=0&&selected<choice.labels().size()){choice.change().accept(selected);if(minecraft.gui.screen()==this)rebuildWidgets();}}catch(NumberFormatException ignored){}return;}
        if(row.number()!=null){double number=Double.parseDouble(value);if(Double.isFinite(number))row.change().accept(Math.clamp(number,row.min(),row.max()));}
        else if(row.edit()!=null)row.edit().accept(value.substring(0,Math.min(256,value.length())));
        else if(row.action()!=null){row.action().run();if(minecraft.gui.screen()==this)rebuildWidgets();}
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
        var m=menu;UiTheme.screen(g,m.x(),m.y(),m.width(),m.height());
        kiru.swing.ui.ScrollChrome.step(scroll);
        for(var entry:rowWidgets.entrySet()){var widget=entry.getKey();widget.setY(entry.getValue()-offset());widget.visible=widget.getY()<m.contentY()+m.contentHeight()&&widget.getY()+widget.getHeight()>m.contentY();if(!widget.visible&&getFocused()==widget)setFocused(null);}
        if(useSideNavigation()){int navRows=Math.max(1,(m.height()-140)/29);kiru.swing.ui.SelectionPill.draw(g,this,"category",m.x()+12,m.y()+71+(group%navRows)*29,m.rail()-24,24);}

        String title=inWorkbench()?workbench.label():getTitle().getString();
        UiTheme.label(g,title,m.x()+16,m.y()+14,search.getX()-m.x()-28,1.3f,UiTheme.TEXT,true);
        if(useSideNavigation()){
            UiTheme.label(g,subtitle,m.x()+16,m.y()+36,m.width()-32,.8f,UiTheme.MUTED,false);
            g.fill(m.x()+m.rail(),m.y()+62,m.x()+m.rail()+1,m.y()+m.height()-45,UiTheme.LINE);
            UiTheme.label(g,query.isBlank()?activeSectionTitle():"Résultats · "+visibleRows.size(),m.contentX(),m.y()+53,m.contentWidth()-48,.95f,UiTheme.TEXT,true);
        }else{
            if(m.height()>=300)UiTheme.label(g,subtitle,m.x()+16,m.y()+30,m.width()-32,.8f,UiTheme.MUTED,false);
            UiTheme.rule(g,m.x()+16,tabY()+(groups.size()>1?21:1),m.width()-32);
            String section=query.isBlank()?activeSectionTitle():"Résultats de recherche";
            UiTheme.label(g,section,m.contentX()+2,m.contentY()-14,m.contentWidth()-48,.82f,UiTheme.MUTED,true);
            String count=visibleRows.size()+(query.isBlank()?" réglage":" résultat")+(visibleRows.size()>1?"s":"");
            int countWidth=Math.round(kiru.swing.front.FrontTheme.width(count,false)*.82f)+2;
            UiTheme.label(g,count,m.contentX()+m.contentWidth()-countWidth,m.contentY()-14,countWidth,.82f,UiTheme.MUTED,false);
        }
        if(visibleRows.isEmpty()) UiTheme.label(g,"Aucun réglage trouvé",m.contentX()+5,m.contentY()+10,m.contentWidth()-10,.95f,UiTheme.MUTED,false);
        g.enableScissor(m.contentX(),m.contentY(),m.contentX()+m.contentWidth(),m.contentY()+m.contentHeight());
        for(int i=0;i<visibleRows.size();i++){
            Row row=visibleRows.get(i);int y=m.rowY(i)-offset();
            if(row.edit()!=null){UiTheme.label(g,row.label(),m.contentX()+3,y+13,Math.max(70,m.contentWidth()/3)-9,.9f,UiTheme.TEXT,false);}
        }
        g.disableScissor();
        kiru.swing.ui.ScrollChrome.draw(g,scroll,m.contentX()+m.contentWidth()-2,m.contentY(),m.contentHeight());
        UiTheme.rule(g,m.x()+16,m.y()+m.height()-42,m.width()-32);
        if(pageButtons.size()==2){pageButtons.get(0).active=page>0;pageButtons.get(1).active=page<(rowBands()-1)/m.rows();}
        String status=message.isEmpty()?(inWorkbench()?"":defaultStatus()):message;
        UiTheme.menuTitle(g,font,kiru.swing.i18n.FrenchUI.trim(font,status,(int)((m.width()-(rowBands()>m.rows()?206:132))/.8)),m.x()+116,m.y()+m.height()-25,.8f,UiTheme.MUTED);
        if(rowBands()>m.rows())UiTheme.label(g,(page+1)+" / "+Math.ceilDiv(rowBands(),m.rows()),m.x()+m.width()-112,m.y()+m.height()-25,36,.75f,UiTheme.MUTED,false);
        for(var child:children())if(child instanceof net.minecraft.client.gui.components.Renderable renderable){boolean clipped=child instanceof net.minecraft.client.gui.components.AbstractWidget widget&&rowWidgets.containsKey(widget);if(clipped)g.enableScissor(m.contentX(),m.contentY(),m.contentX()+m.contentWidth(),m.contentY()+m.contentHeight());renderable.extractRenderState(g,mx,clipped&&(my<m.contentY()||my>=m.contentY()+m.contentHeight())?-10000:my,dt);if(clipped)g.disableScissor();}
    }
    private int scrollPage(){
        if(scroll.max()>0&&scroll.target()>=scroll.max())return Math.max(0,(rowBands()-1)/menu.rows());
        return (int)(scroll.target()/(menu.rows()*scrollStride));
    }
    @Override public boolean mouseScrolled(double x,double y,double dx,double dy){
        if(dy==0||x<menu.contentX()||x>menu.contentX()+menu.contentWidth()||y<menu.contentY()||y>menu.contentY()+menu.contentHeight())return false;
        boolean changed=scroll.wheel(dy,menu.rowY(1)-menu.rowY(0),System.nanoTime());
        if(changed){page=scrollPage();lastScrollPage=page;}return changed;
    }
    @Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event,boolean twice){
        if(inWorkbench()&&!workbench.allowed()){minecraft.gui.setScreen(workbenchBack());return true;}
        if(event.y()>=menu.contentY()&&event.y()<menu.contentY()+menu.contentHeight())return super.mouseClicked(event,twice);
        var hidden=new java.util.ArrayList<net.minecraft.client.gui.components.AbstractWidget>();for(var widget:rowWidgets.keySet())if(widget.visible){widget.visible=false;hidden.add(widget);}
        try{return super.mouseClicked(event,twice);}finally{hidden.forEach(widget->widget.visible=true);}
    }
    @Override public boolean keyPressed(net.minecraft.client.input.KeyEvent event){
        if(inWorkbench()&&!workbench.allowed()){minecraft.gui.setScreen(workbenchBack());return true;}
        if(kiru.swing.ui.NativeSearch.shortcut(this,event,search))return true;
        if(getFocused() instanceof EditBox field && field!=search &&
                (event.key()==com.mojang.blaze3d.platform.InputConstants.KEY_RETURN || event.key()==com.mojang.blaze3d.platform.InputConstants.KEY_NUMPADENTER)
                && submitTextField()){
            if(minecraft.gui.screen()==this)rebuildWidgets();
            return true;
        }
        if(event.isEscape()&&search.isFocused()&&!query.isEmpty()){search.setValue("");return true;}
        return super.keyPressed(event);
    }
    @Override public void onClose(){minecraft.gui.setScreen(inWorkbench()?workbenchBack():origin==null?new HubScreen():origin);}
    @Override public boolean isPauseScreen(){return false;}
    public static class Choice extends Button {
        private final boolean chosen;
        public Choice(int x,int y,int w,String title,boolean chosen,Runnable action){super(x,y,w,24,kiru.swing.i18n.FrenchUI.component(title),b->action.run(),DEFAULT_NARRATION);this.chosen=chosen;}
        @Override protected void extractContents(GuiGraphicsExtractor g,int mx,int my,float dt){
            var f=net.minecraft.client.Minecraft.getInstance().font;
            float selection=kiru.swing.ui.UiMotion.value(net.minecraft.client.Minecraft.getInstance().gui.screen(),"choice:"+getMessage().getString(),chosen&&!(net.minecraft.client.Minecraft.getInstance().gui.screen() instanceof SettingsScreen)?1:0);
            float hover=kiru.swing.ui.UiMotion.value(this,"hover",isHoveredOrFocused()?1:0);
            UiTheme.rounded(g,getX(),getY(),getWidth(),getHeight(),UiTheme.alpha(UiTheme.mix(kiru.swing.ui.ClientSkin.PANEL,kiru.swing.ui.ClientSkin.RAISED,selection),Math.max(selection,hover)));
            UiTheme.label(g,getMessage().getString(),getX()+9,getY()+7,getWidth()-18,.95f,chosen?UiTheme.TEXT:UiTheme.MUTED,chosen);
        }
    }
    private static void rowSurface(GuiGraphicsExtractor g,int x,int y,int width,boolean focused){
        UiTheme.rounded(g,x,y,width,35,focused?UiTheme.ACCENT:UiTheme.LINE);
        UiTheme.rounded(g,x+1,y+1,width-2,33,focused?kiru.swing.ui.ClientSkin.RAISED:kiru.swing.ui.ClientSkin.PANEL);
        if(focused)g.fill(x+1,y+5,x+3,y+30,UiTheme.ACCENT);
    }
    private static final class SettingToggle extends Button {
        private final String label,help;private final BooleanSupplier state;
        SettingToggle(int x,int y,int w,String label,String help,BooleanSupplier state,Runnable action){super(x,y,w,35,kiru.swing.i18n.FrenchUI.component(label),b->action.run(),DEFAULT_NARRATION);this.label=label;this.help=help;this.state=state;setTooltip(net.minecraft.client.gui.components.Tooltip.create(kiru.swing.i18n.FrenchUI.component(help)));}
        @Override public Component getMessage(){return super.getMessage().copy().append(state.getAsBoolean()?" : activé":" : désactivé");}
        @Override protected void extractContents(GuiGraphicsExtractor g,int mx,int my,float dt){
            var f=net.minecraft.client.Minecraft.getInstance().font;int x=getX(),y=getY(),w=getWidth();
            rowSurface(g,x,y,w,isHoveredOrFocused());
            UiTheme.label(g,label,x+10,y+6,w-55,.98f,UiTheme.TEXT,true);
            UiTheme.label(g,help,x+10,y+21,w-55,.75f,UiTheme.MUTED,false);
            float on=kiru.swing.ui.UiMotion.value(net.minecraft.client.Minecraft.getInstance().gui.screen(),"toggle:"+label,state.getAsBoolean()?1:0);
            UiTheme.roundedRaw(g,x+w-33,y+12,23,12,UiTheme.mix(UiTheme.LINE,UiTheme.ACCENT,on));
            UiTheme.roundedRaw(g,x+w-30+Math.round(on*11),y+15,6,6,UiTheme.mix(UiTheme.TEXT,UiTheme.contrastingInk(UiTheme.ACCENT),on));
        }
    }
    private static final class SettingAction extends Button {
        private final Row row;
        private final String icon;
        SettingAction(int x,int y,int w,Row row,String role,Runnable action){super(x,y,w,35,kiru.swing.i18n.FrenchUI.component(row.label()),b->action.run(),DEFAULT_NARRATION);this.row=row;icon=role.startsWith("destination:")?role.substring(12):null;active=row.action()!=null;setTooltip(net.minecraft.client.gui.components.Tooltip.create(kiru.swing.i18n.FrenchUI.component(row.help())));}
        @Override protected void extractContents(GuiGraphicsExtractor g,int mx,int my,float dt){
            int x=getX(),y=getY(),w=getWidth();boolean information=row.action()==null;
            float hover=kiru.swing.ui.UiMotion.value(this,"hover",!information&&isHoveredOrFocused()?1:0);
            rowSurface(g,x,y,w,hover>.4f);
            if(icon!=null){
                kiru.swing.ui.ModuleIdentity.draw(g,icon,x+8,y+9,17);
                UiTheme.label(g,row.label(),x+32,y+6,w-54,.98f,UiTheme.TEXT,true);
                UiTheme.label(g,row.help(),x+32,y+21,w-41,.75f,UiTheme.MUTED,false);
                UiTheme.label(g,"›",x+w-15,y+7,11,.95f,UiTheme.ACCENT,true);
                return;
            }
            String value=kiru.swing.i18n.FrenchUI.text(row.text().get());
            int valueWidth=SettingGeometry.valueWidth(w,kiru.swing.front.FrontTheme.width(value,false));
            int reserve=valueWidth+(information?20:34);
            UiTheme.label(g,row.label(),x+10,y+6,w-reserve-10,.98f,UiTheme.TEXT,true);
            UiTheme.label(g,row.help(),x+10,y+21,w-22,.75f,UiTheme.MUTED,false);
            if(!information){
                UiTheme.rounded(g,x+w-reserve,y+3,reserve-7,16,kiru.swing.ui.ClientSkin.CANVAS);
                UiTheme.label(g,"›",x+w-19,y+6,10,.9f,UiTheme.ACCENT,true);
            }
            UiTheme.label(g,value,x+w-reserve+5,y+7,valueWidth,.85f,information?UiTheme.MUTED:UiTheme.TEXT,false);
        }
    }
    private static String number(double value){return java.math.BigDecimal.valueOf(value).setScale(2,java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();}
    private static final class SettingSlider extends AbstractSliderButton {
        private final Row row;
        private EditBox precisionBox;private boolean syncing,dragging;private final double defaultValue;
        SettingSlider(int x,int y,int w,Row row,double defaultValue){super(x,y,w,35,kiru.swing.i18n.FrenchUI.component(row.label()),(row.number().getAsDouble()-row.min())/(row.max()-row.min()));this.row=row;this.defaultValue=defaultValue;}
        @Override public void onClick(net.minecraft.client.input.MouseButtonEvent event,boolean twice){dragging=true;super.onClick(event,twice);}
        @Override public void onRelease(net.minecraft.client.input.MouseButtonEvent event){dragging=false;super.onRelease(event);}
        @Override protected void updateMessage(){}
        private void syncValue(){value=(row.number().getAsDouble()-row.min())/(row.max()-row.min());}
        @Override protected void applyValue(){double amount=row.min()+value*(row.max()-row.min());if(row.precise())amount=Math.round(amount*100)/100.0;row.change().accept(amount);if(precisionBox!=null){syncing=true;precisionBox.setValue(number(row.number().getAsDouble()));precisionBox.setTextColor(UiTheme.TEXT);syncing=false;}}
        @Override public void extractWidgetRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
            int x=getX(),y=getY(),w=getWidth();rowSurface(g,x,y,w,isHoveredOrFocused());
            String amount=(row.max()-row.min()<=10?java.math.BigDecimal.valueOf(row.number().getAsDouble()).setScale(1,java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString():Long.toString(Math.round(row.number().getAsDouble())))+row.suffix();
            int reserve=row.precise()&&!dragging?0:SettingGeometry.valueWidth(w,kiru.swing.front.FrontTheme.width(amount,false));
            UiTheme.label(g,row.label(),x+10,y+6,w-reserve-24,.95f,UiTheme.TEXT,true);
            if(!row.precise())UiTheme.label(g,amount,x+w-reserve-10,y+6,reserve,.85f,UiTheme.MUTED,false);
            float shown=kiru.swing.ui.UiMotion.value(this,"fill",value);int filled=Math.round((w-24)*shown);
            UiTheme.rounded(g,x+12,y+25,w-24,3,kiru.swing.ui.ClientSkin.LINE);UiTheme.rounded(g,x+12,y+25,Math.max(0,filled),3,UiTheme.ACCENT);
            if(Double.isFinite(defaultValue)){int marker=x+12+(int)((w-24)*Math.clamp((defaultValue-row.min())/(row.max()-row.min()),0,1));g.fill(marker,y+23,marker+1,y+30,UiTheme.alpha(UiTheme.MUTED,.8f));}
            UiTheme.rounded(g,x+9+(int)((w-24)*value),y+22,6,8,UiTheme.TEXT);
            if(dragging){int bw=Math.min(reserve,kiru.swing.front.FrontTheme.width(amount,false)+12),bx=x+w-bw-10;UiTheme.rounded(g,bx,y+3,bw,15,UiTheme.LINE);UiTheme.label(g,amount,bx+6,y+6,bw-12,.8f,UiTheme.TEXT,false);}

        }
    }
}
