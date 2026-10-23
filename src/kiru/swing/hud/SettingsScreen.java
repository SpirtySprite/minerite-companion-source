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
    private final List<Group> groups = new ArrayList<>();
    private int group, page,lastScrollGroup=-1,lastScrollPage=-1;
    private final kiru.swing.ui.SmoothScroll scroll=new kiru.swing.ui.SmoothScroll();
    private final java.util.Map<net.minecraft.client.gui.components.AbstractWidget,Integer> rowWidgets=new java.util.LinkedHashMap<>();
    private final java.util.Map<String,Double> sliderDefaults=new java.util.HashMap<>();
    private int offset(){return (int)Math.round(scroll.position());}
    protected void sliderDefault(String name,double value){sliderDefaults.put(kiru.swing.i18n.FrenchUI.text(name),value);}

    protected String message = "";
    private record Row(String label, String help, BooleanSupplier state, Runnable action, Supplier<String> text,
            Consumer<String> edit, DoubleSupplier number, DoubleConsumer change, double min, double max, String suffix, boolean precise) {
        Row {label=kiru.swing.i18n.FrenchUI.text(label);help=kiru.swing.i18n.FrenchUI.text(help);}
    }
    private record Group(String title, List<Row> rows) {Group{title=kiru.swing.i18n.FrenchUI.text(title);}}
    protected SettingsScreen(String title, String subtitle) { super(kiru.swing.i18n.FrenchUI.component(title)); this.subtitle = subtitle; }
    protected abstract void describe();
    protected com.google.gson.JsonObject webPreview(){return null;}
    protected void initialGroup(int index) { group = index; }
    protected int currentGroup() { return group; }
    protected String backLabel() { return "Modules"; }
    protected String defaultStatus() { return "Saved as you edit"; }
    protected void group(String title) { groups.add(new Group(title,new ArrayList<>())); }
    private void row(Row row) { groups.getLast().rows().add(row); }
    protected void toggle(String name,String help,BooleanSupplier state,Runnable action) { row(new Row(name,help,state,action,null,null,null,null,0,0,"",false)); }
    protected void info(String name,String help,Supplier<String> value) { row(new Row(name,help,null,null,value,null,null,null,0,0,"",false)); }
    protected void action(String name,String help,Supplier<String> value,Runnable action) { row(new Row(name,help,null,action,value,null,null,null,0,0,"",false)); }
    protected void field(String name,String help,Supplier<String> value,Consumer<String> edit) { row(new Row(name,help,null,null,value,edit,null,null,0,0,"",false)); }
    protected void slider(String name,String help,DoubleSupplier value,double min,double max,String suffix,DoubleConsumer change) { row(new Row(name,help,null,null,null,null,value,change,min,max,suffix,false)); }
    protected void preciseSlider(String name,String help,DoubleSupplier value,double min,double max,String suffix,DoubleConsumer change) { row(new Row(name,help,null,null,null,null,value,change,min,max,suffix,true)); }
    @Override protected void init() {
        menu=MenuGeometry.fit(width,height); groups.clear(); sliderDefaults.clear();describe(); group=Math.min(group,groups.size()-1);
        var m=menu; var selected=groups.get(group); page=Math.min(page,Math.max(0,(selected.rows().size()-1)/m.rows()));
        if(m.rail()>0) {
            int navRows=Math.max(1,(m.height()-140)/29),navStart=group/navRows*navRows;
            for(int i=navStart;i<Math.min(groups.size(),navStart+navRows);i++){int index=i; addRenderableWidget(new Choice(m.x()+12,m.y()+71+(i-navStart)*29,m.rail()-24,groups.get(i).title(),group==i,()->{group=index;page=0;rebuildWidgets();}));}
            if(groups.size()>navRows){addRenderableWidget(new StatsScreen.FlatButton(m.x()+12,m.y()+m.height()-70,50,"< Group",()->{group=Math.max(0,group-1);page=0;rebuildWidgets();}));addRenderableWidget(new StatsScreen.FlatButton(m.x()+68,m.y()+m.height()-70,60,"Group >",()->{group=Math.min(groups.size()-1,group+1);page=0;rebuildWidgets();}));}
        } else {
            addRenderableWidget(new StatsScreen.FlatButton(m.x()+16,m.y()+44,m.width()-32,selected.title()+"  ·  "+(group+1)+" / "+groups.size(),()->{group=(group+1)%groups.size();page=0;rebuildWidgets();}));
        }
        int step=m.rowY(1)-m.rowY(0);
        scroll.range(Math.max(0,(selected.rows().size()-1)*step+35),m.contentHeight());
        if(lastScrollGroup!=group){scroll.snap(page*m.rows()*step);lastScrollGroup=group;}
        else if(lastScrollPage!=page)scroll.target(page*m.rows()*step,System.nanoTime());
        lastScrollPage=page;rowWidgets.clear();int rowStart=children().size();
        for(int i=0;i<selected.rows().size();i++){
            Row row=selected.rows().get(i); int y=m.rowY(i),x=m.contentX(),w=m.contentWidth();
            if(row.state()!=null){addRenderableWidget(new SettingToggle(x,y,w,row.label(),row.help(),row.state(),()->{row.action().run();rebuildWidgets();}));}
            else if(row.number()!=null){
                var slider=addRenderableWidget(new SettingSlider(x,y,row.precise()?w-76:w,row,sliderDefaults.getOrDefault(row.label(),Double.NaN)));
                slider.setTooltip(net.minecraft.client.gui.components.Tooltip.create(kiru.swing.i18n.FrenchUI.component(row.help())));
                if(sliderDefaults.containsKey(row.label()))slider.setTooltip(net.minecraft.client.gui.components.Tooltip.create(kiru.swing.i18n.FrenchUI.component(row.help()+"\nTrait : valeur par défaut ("+number(sliderDefaults.get(row.label()))+row.suffix()+")")));
                if(row.precise()){
                    var edit=addRenderableWidget(new EditBox(font,x+w-68,y+5,68,24,kiru.swing.i18n.FrenchUI.component(row.label())));
                    slider.precisionBox=edit;edit.setMaxLength(16);edit.setValue(number(row.number().getAsDouble()));
                    edit.setTooltip(net.minecraft.client.gui.components.Tooltip.create(kiru.swing.i18n.FrenchUI.component(row.help()+" / Enter "+row.min()+" to "+row.max()+row.suffix())));
                    edit.setResponder(text->{if(slider.syncing)return;try{double value=Double.parseDouble(text.replace(',','.'));if(!Double.isFinite(value)||value<row.min()||value>row.max()){edit.setTextColor(0xFFFF8888);return;}row.change().accept(value);slider.syncValue();edit.setTextColor(0xFFE7E7E7);}catch(NumberFormatException invalid){edit.setTextColor(0xFFFF8888);}});
                }
            }
            else if(row.edit()!=null){
                int label=Math.max(70,w/3); var edit=addRenderableWidget(new EditBox(font,x+label,y+5,w-label,24,kiru.swing.i18n.FrenchUI.component(row.label())));
                edit.addFormatter((value,index)->kiru.swing.front.FrontTheme.type(value,false).getVisualOrderText());edit.setTextShadow(false);edit.setMaxLength(256); edit.setValue(row.text().get());edit.setResponder(row.edit());edit.setTooltip(net.minecraft.client.gui.components.Tooltip.create(kiru.swing.i18n.FrenchUI.component(row.help())));
            } else {addRenderableWidget(new SettingAction(x,y,w,row,()->{if(row.action()!=null){row.action().run();rebuildWidgets();}}));}
        }
        for(int i=rowStart;i<children().size();i++)if(children().get(i) instanceof net.minecraft.client.gui.components.AbstractWidget widget)rowWidgets.put(widget,widget.getY());
        addRenderableWidget(new StatsScreen.FlatButton(m.x()+16,m.y()+m.height()-31,88,backLabel(),this::onClose));
        if(selected.rows().size()>m.rows()){
            addRenderableWidget(new StatsScreen.FlatButton(m.x()+m.width()-70,m.y()+m.height()-31,24,"<",()->{lastScrollPage=-1;page=Math.max(0,page-1);rebuildWidgets();}));
            addRenderableWidget(new StatsScreen.FlatButton(m.x()+m.width()-40,m.y()+m.height()-31,24,">",()->{lastScrollPage=-1;page=Math.min((selected.rows().size()-1)/m.rows(),page+1);rebuildWidgets();}));
        }
        kiru.swing.web.WebUi.attach(this,this::webModel,this::webAction);
    }
    private com.google.gson.JsonObject webRow(Row row,int category,int index){
        String type=row.state()!=null?"toggle":row.number()!=null?"slider":row.edit()!=null?"field":row.action()!=null?"action":"info";
        var item=kiru.swing.web.WebUi.object("id","row:"+category+":"+index,"label",row.label(),"help",row.help(),"type",type,"disabled",false);
        if(row.state()!=null)item.addProperty("checked",row.state().getAsBoolean());
        if(row.text()!=null)item.addProperty("value",row.edit()!=null?row.text().get():kiru.swing.i18n.FrenchUI.text(row.text().get()));
        if(row.number()!=null){item.addProperty("value",row.number().getAsDouble());item.addProperty("min",row.min());item.addProperty("max",row.max());item.addProperty("suffix",row.suffix());item.addProperty("precise",row.precise());item.addProperty("step",row.precise()?.01:Math.min(1,(row.max()-row.min())/100));Double def=sliderDefaults.get(row.label());if(def!=null)item.addProperty("default",def);}
        return item;
    }
    private com.google.gson.JsonObject webModel(){
        var model=kiru.swing.web.WebUi.page("settings",getTitle().getString(),subtitle);var navigation=new com.google.gson.JsonArray();var sections=new com.google.gson.JsonArray();
        for(int i=0;i<groups.size();i++){var category=groups.get(i);navigation.add(kiru.swing.web.WebUi.object("id","group:"+i,"label",category.title(),"selected",group==i));var rows=new com.google.gson.JsonArray();for(int j=0;j<category.rows().size();j++)rows.add(webRow(category.rows().get(j),i,j));var section=kiru.swing.web.WebUi.object("id","group:"+i,"title",category.title(),"rows",rows,"selected",group==i);sections.add(section);if(group==i)model.add("rows",rows);}
        model.add("navigation",navigation);model.add("sections",sections);var preview=webPreview();if(preview!=null)model.add("preview",preview);model.addProperty("section",groups.get(group).title());model.addProperty("status",kiru.swing.i18n.FrenchUI.text(message.isEmpty()?defaultStatus():message));model.add("footer",new com.google.gson.Gson().toJsonTree(java.util.List.of(kiru.swing.web.WebUi.object("id","back","label",kiru.swing.i18n.FrenchUI.text(backLabel())))));return model;
    }
    private void webAction(String id,String value){
        if(id.equals("back")){onClose();return;}if(id.startsWith("group:")){int next=Integer.parseInt(id.substring(6));if(next>=0&&next<groups.size()){group=next;page=0;rebuildWidgets();}return;}
        var parts=id.split(":");if(parts.length!=3||!parts[0].equals("row"))return;int category=Integer.parseInt(parts[1]),index=Integer.parseInt(parts[2]);if(category<0||category>=groups.size()||index<0||index>=groups.get(category).rows().size())return;var row=groups.get(category).rows().get(index);
        if(row.number()!=null){double number=Double.parseDouble(value);if(Double.isFinite(number))row.change().accept(Math.clamp(number,row.min(),row.max()));}
        else if(row.edit()!=null)row.edit().accept(value.substring(0,Math.min(256,value.length())));
        else if(row.action()!=null){row.action().run();if(minecraft.gui.screen()==this)rebuildWidgets();}
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
        var m=menu;UiTheme.screen(g,m.x(),m.y(),m.width(),m.height());
        kiru.swing.ui.ScrollChrome.step(scroll);
        for(var entry:rowWidgets.entrySet()){var widget=entry.getKey();widget.setY(entry.getValue()-offset());widget.visible=widget.getY()<m.contentY()+m.contentHeight()&&widget.getY()+widget.getHeight()>m.contentY();if(!widget.visible&&getFocused()==widget)setFocused(null);}
        if(m.rail()>0){int navRows=Math.max(1,(m.height()-140)/29);kiru.swing.ui.SelectionPill.draw(g,this,"category",m.x()+12,m.y()+71+(group%navRows)*29,m.rail()-24,24);}

        String title=getTitle().getString();
        UiTheme.label(g,title,m.x()+16,m.y()+14,m.width()-32,1.3f,UiTheme.TEXT,true);
        if(m.rail()>0){
            UiTheme.label(g,subtitle,m.x()+16,m.y()+36,m.width()-32,.8f,UiTheme.MUTED,false);
            g.fill(m.x()+m.rail(),m.y()+62,m.x()+m.rail()+1,m.y()+m.height()-45,UiTheme.LINE);
            UiTheme.label(g,groups.get(group).title(),m.contentX(),m.y()+53,m.contentWidth()-48,.95f,UiTheme.TEXT,true);
        }
        var selected=groups.get(group);
        g.enableScissor(m.contentX(),m.contentY(),m.contentX()+m.contentWidth(),m.contentY()+m.contentHeight());
        for(int i=0;i<selected.rows().size();i++){
            Row row=selected.rows().get(i);int y=m.rowY(i)-offset();
            if(row.edit()!=null){UiTheme.label(g,row.label(),m.contentX()+3,y+13,Math.max(70,m.contentWidth()/3)-9,.9f,UiTheme.TEXT,false);}
        }
        g.disableScissor();
        kiru.swing.ui.ScrollChrome.draw(g,scroll,m.contentX()+m.contentWidth()-2,m.contentY(),m.contentHeight());
        UiTheme.rule(g,m.x()+16,m.y()+m.height()-42,m.width()-32);
        String status=message.isEmpty()?defaultStatus():message;
        UiTheme.menuTitle(g,font,kiru.swing.i18n.FrenchUI.trim(font,status,(int)((m.width()-(selected.rows().size()>m.rows()?206:132))/.8)),m.x()+116,m.y()+m.height()-25,.8f,UiTheme.MUTED);
        if(selected.rows().size()>m.rows())UiTheme.label(g,(page+1)+" / "+((selected.rows().size()+m.rows()-1)/m.rows()),m.x()+m.width()-112,m.y()+m.height()-25,36,.75f,UiTheme.MUTED,false);
        for(var child:children())if(child instanceof net.minecraft.client.gui.components.Renderable renderable){boolean clipped=child instanceof net.minecraft.client.gui.components.AbstractWidget widget&&rowWidgets.containsKey(widget);if(clipped)g.enableScissor(m.contentX(),m.contentY(),m.contentX()+m.contentWidth(),m.contentY()+m.contentHeight());renderable.extractRenderState(g,mx,clipped&&(my<m.contentY()||my>=m.contentY()+m.contentHeight())?-10000:my,dt);if(clipped)g.disableScissor();}
    }
    @Override public boolean mouseScrolled(double x,double y,double dx,double dy){
        if(dy==0||x<menu.contentX()||x>menu.contentX()+menu.contentWidth()||y<menu.contentY()||y>menu.contentY()+menu.contentHeight())return false;
        boolean changed=scroll.wheel(dy,menu.rowY(1)-menu.rowY(0),System.nanoTime());
        if(changed){page=(int)(scroll.target()/(menu.rows()*(menu.rowY(1)-menu.rowY(0))));lastScrollPage=page;}return changed;
    }
    @Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event,boolean twice){
        if(event.y()>=menu.contentY()&&event.y()<menu.contentY()+menu.contentHeight())return super.mouseClicked(event,twice);
        var hidden=new java.util.ArrayList<net.minecraft.client.gui.components.AbstractWidget>();for(var widget:rowWidgets.keySet())if(widget.visible){widget.visible=false;hidden.add(widget);}
        try{return super.mouseClicked(event,twice);}finally{hidden.forEach(widget->widget.visible=true);}
    }
    @Override public void onClose(){minecraft.gui.setScreen(new HubScreen());}
    @Override public boolean isPauseScreen(){return false;}
    public static class Choice extends Button {
        private final boolean chosen;
        public Choice(int x,int y,int w,String title,boolean chosen,Runnable action){super(x,y,w,24,kiru.swing.i18n.FrenchUI.component(title),b->action.run(),DEFAULT_NARRATION);this.chosen=chosen;}
        @Override protected void extractContents(GuiGraphicsExtractor g,int mx,int my,float dt){
            var f=net.minecraft.client.Minecraft.getInstance().font;
            float selection=kiru.swing.ui.UiMotion.value(net.minecraft.client.Minecraft.getInstance().gui.screen(),"choice:"+getMessage().getString(),chosen&&!(net.minecraft.client.Minecraft.getInstance().gui.screen() instanceof SettingsScreen)?1:0);
            float hover=kiru.swing.ui.UiMotion.value(this,"hover",isHoveredOrFocused()?1:0);
            UiTheme.rounded(g,getX(),getY(),getWidth(),getHeight(),UiTheme.alpha(UiTheme.mix(0xFF22252A,0xFF2B2E33,selection),Math.max(selection,hover)));
            UiTheme.label(g,getMessage().getString(),getX()+9,getY()+7,getWidth()-18,.95f,chosen?UiTheme.TEXT:UiTheme.MUTED,chosen);
        }
    }
    private static final class SettingToggle extends Button {
        private final String label,help;private final BooleanSupplier state;
        SettingToggle(int x,int y,int w,String label,String help,BooleanSupplier state,Runnable action){super(x,y,w,35,kiru.swing.i18n.FrenchUI.component(label),b->action.run(),DEFAULT_NARRATION);this.label=label;this.help=help;this.state=state;setTooltip(net.minecraft.client.gui.components.Tooltip.create(kiru.swing.i18n.FrenchUI.component(help)));}
        @Override public Component getMessage(){return super.getMessage().copy().append(state.getAsBoolean()?" : activé":" : désactivé");}
        @Override protected void extractContents(GuiGraphicsExtractor g,int mx,int my,float dt){
            var f=net.minecraft.client.Minecraft.getInstance().font;int x=getX(),y=getY(),w=getWidth();
            if(isHoveredOrFocused())UiTheme.rounded(g,x,y,w,35,0xFF202328);UiTheme.rule(g,x+10,y+34,w-20);
            UiTheme.label(g,label,x+10,y+6,w-55,.98f,UiTheme.TEXT,true);
            UiTheme.label(g,help,x+10,y+21,w-55,.75f,UiTheme.MUTED,false);
            float on=kiru.swing.ui.UiMotion.value(net.minecraft.client.Minecraft.getInstance().gui.screen(),"toggle:"+label,state.getAsBoolean()?1:0);
            UiTheme.rounded(g,x+w-33,y+12,23,12,UiTheme.mix(0xFF505050,UiTheme.ACCENT,on));
            UiTheme.rounded(g,x+w-30+Math.round(on*11),y+15,6,6,UiTheme.mix(0xFFAAAAAA,0xFFFFFFFF,on));
        }
    }
    private static final class SettingAction extends Button {
        private final Row row;
        SettingAction(int x,int y,int w,Row row,Runnable action){super(x,y,w,35,kiru.swing.i18n.FrenchUI.component(row.label()),b->action.run(),DEFAULT_NARRATION);this.row=row;active=row.action()!=null;setTooltip(net.minecraft.client.gui.components.Tooltip.create(kiru.swing.i18n.FrenchUI.component(row.help())));}
        @Override protected void extractContents(GuiGraphicsExtractor g,int mx,int my,float dt){
            int x=getX(),y=getY(),w=getWidth();boolean information=row.action()==null;
            float hover=kiru.swing.ui.UiMotion.value(this,"hover",!information&&isHoveredOrFocused()?1:0);
            UiTheme.rounded(g,x,y,w,35,UiTheme.alpha(0xFF202328,hover));UiTheme.rule(g,x+10,y+34,w-20);
            String value=kiru.swing.i18n.FrenchUI.text(row.text().get());
            int valueWidth=SettingGeometry.valueWidth(w,kiru.swing.front.FrontTheme.width(value,false));
            UiTheme.label(g,row.label(),x+10,y+6,w-valueWidth-28,.98f,UiTheme.TEXT,true);
            UiTheme.label(g,row.help(),x+10,y+21,w-22,.75f,UiTheme.MUTED,false);
            UiTheme.label(g,value,x+w-valueWidth-10,y+7,valueWidth,.85f,information?UiTheme.MUTED:UiTheme.TEXT,false);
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
        @Override protected void applyValue(){double amount=row.min()+value*(row.max()-row.min());if(row.precise())amount=Math.round(amount*100)/100.0;row.change().accept(amount);if(precisionBox!=null){syncing=true;precisionBox.setValue(number(row.number().getAsDouble()));precisionBox.setTextColor(0xFFE7E7E7);syncing=false;}}
        @Override public void extractWidgetRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
            int x=getX(),y=getY(),w=getWidth();if(isHoveredOrFocused())UiTheme.rounded(g,x,y,w,35,0xFF202328);
            String amount=(row.max()-row.min()<=10?java.math.BigDecimal.valueOf(row.number().getAsDouble()).setScale(1,java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString():Long.toString(Math.round(row.number().getAsDouble())))+row.suffix();
            int reserve=row.precise()&&!dragging?0:SettingGeometry.valueWidth(w,kiru.swing.front.FrontTheme.width(amount,false));
            UiTheme.label(g,row.label(),x+10,y+6,w-reserve-24,.95f,UiTheme.TEXT,true);
            if(!row.precise())UiTheme.label(g,amount,x+w-reserve-10,y+6,reserve,.85f,UiTheme.MUTED,false);
            float shown=kiru.swing.ui.UiMotion.value(this,"fill",value);int filled=Math.round((w-24)*shown);
            UiTheme.rounded(g,x+12,y+25,w-24,3,0xFF373D47);UiTheme.rounded(g,x+12,y+25,Math.max(0,filled),3,UiTheme.ACCENT);
            if(Double.isFinite(defaultValue)){int marker=x+12+(int)((w-24)*Math.clamp((defaultValue-row.min())/(row.max()-row.min()),0,1));g.fill(marker,y+23,marker+1,y+30,UiTheme.alpha(UiTheme.MUTED,.8f));}
            UiTheme.rounded(g,x+9+(int)((w-24)*value),y+22,6,8,UiTheme.TEXT);
            if(dragging){int bw=Math.min(reserve,kiru.swing.front.FrontTheme.width(amount,false)+12),bx=x+w-bw-10;UiTheme.rounded(g,bx,y+3,bw,15,UiTheme.LINE);UiTheme.label(g,amount,bx+6,y+6,bw-12,.8f,UiTheme.TEXT,false);}

        }
    }
}
