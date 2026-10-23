package kiru.swing.hud;

import kiru.swing.stats.StatsScreen;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class HudEditor extends Screen implements kiru.swing.web.WebUi.SurfaceHost,kiru.swing.web.WebUi.InputHost {
    private HudLayout.Widget selected = HudLayout.Widget.SESSION;
    private boolean dragging;
    private boolean resizing;
    private double grabX, grabY;
    private double resizeStartX, resizeStartScale;
    private int resizeWidth;
    private PanelLayout.Bounds dragBox;
    private boolean controlsHidden,dockTop;
    private HudEditorGeometry inspector;
    private boolean alignmentTools;
    private int toolsX,toolsY;
    private HudAlignment.Snap guides;

    public HudEditor() { super(kiru.swing.i18n.FrenchUI.component("HUD editor")); }
    public HudEditor(HudLayout.Widget widget) { this(); selected = widget; }

    @Override protected void init() {
        inspector=HudEditorGeometry.fit(width,height,dockTop,selected==HudLayout.Widget.SESSION);
        if(kiru.swing.web.WebUi.enabled()){kiru.swing.web.WebUi.attach(this,this::webModel,this::webAction);return;}
        if(controlsHidden){button("Réglages [H]",8,height-28,108,()->toggleControls());return;}
        int x=inspector.x(),y=inspector.y(),w=inspector.width();
                if(alignmentTools){
            toolsX=Math.clamp(x,8,width-220);toolsY=Math.clamp(y>155?y-148:y+inspector.height()+8,8,Math.max(8,height-149));
            String[] labels={"Gauche","Centrer H","Droite","Haut","Centrer V","Bas"};
            for(int i=0;i<6;i++){final int mode=i;button(labels[i],toolsX+8+i%3*66,toolsY+31+i/3*27,62,()->align(mode));}
            button(HudLayout.settings.snapping?"Aimantation : oui":"Aimantation : non",toolsX+8,toolsY+87,196,()->{HudLayout.settings.snapping=!HudLayout.settings.snapping;HudLayout.save();rebuildWidgets();});
            button(HudLayout.settings.alignmentGuides?"Rep\u00e8res : oui":"Rep\u00e8res : non",toolsX+8,toolsY+113,196,()->{HudLayout.settings.alignmentGuides=!HudLayout.settings.alignmentGuides;HudLayout.save();rebuildWidgets();});
            button("\u00d7",toolsX+183,toolsY+6,21,()->{alignmentTools=false;rebuildWidgets();});return;
        }
        button("Modules",x+w-140,y+8,62,()->minecraft.gui.setScreen(new kiru.swing.modules.HubScreen()));
        button("Terminer",x+w-72,y+8,64,()->minecraft.gui.setScreen(null));
        var widgets=HudLayout.Widget.values();
        button("<",x+8,y+35,24,()->select(widgets[Math.floorMod(selected.ordinal()-1,widgets.length)]));
        addRenderableWidget(new SettingsScreen.Choice(x+38,y+33,w-76,label(selected),true,()->select(widgets[(selected.ordinal()+1)%widgets.length])));
        button(">",x+w-32,y+35,24,()->select(widgets[(selected.ordinal()+1)%widgets.length]));
        button(panel().visible?"Visible":"Hidden",x+8,y+64,72,()->{panel().visible=!panel().visible;HudLayout.save();rebuildWidgets();});
        button("-",x+86,y+64,24,()->resize(panel().scale-.05));
        button("+",x+116,y+64,24,()->resize(panel().scale+.05));
        button("Reset position",x+146,y+64,88,()->{HudLayout.reset(selected);HudLayout.save();rebuildWidgets();});
        var dock=addRenderableWidget(new StatsScreen.FlatButton(x+w-62,y+64,24,dockTop?"v":"^",()->{dockTop=!dockTop;rebuildWidgets();}));
        dock.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("Déplacer les réglages en haut ou en bas")));
        var hide=addRenderableWidget(new StatsScreen.FlatButton(x+w-32,y+64,24,"H",this::toggleControls));
        hide.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("Masquer les réglages pour déplacer un panneau derrière · H pour les réafficher")));
        if(selected==HudLayout.Widget.SESSION){
            button("Rows -",x+8,y+92,62,()->{HudLayout.settings.dropRows=Math.max(3,HudLayout.settings.dropRows-1);HudLayout.save();});
            button("Rows +",x+76,y+92,62,()->{HudLayout.settings.dropRows=Math.min(16,HudLayout.settings.dropRows+1);HudLayout.save();});
        }
    }
    private void align(int mode){var box=HudLayout.bounds.get(selected);if(box==null)return;var b=HudAlignment.align(new HudAlignment.Box(box.x(),box.y(),box.width(),box.height()),width,height,mode);panel().move(b.x(),b.y(),width,height,box.width(),box.height());HudLayout.save();}
    private boolean toolsContains(double x,double y){return !controlsHidden&&alignmentTools&&x>=toolsX&&x<toolsX+212&&y>=toolsY&&y<toolsY+141;}
    private void toggleControls(){controlsHidden=!controlsHidden;dragging=false;resizing=false;HudLayout.save();rebuildWidgets();}

    private static String label(HudLayout.Widget widget){return switch(widget){case SESSION->"Session";case OBJECTIVES->"Objectives";case ALERTS->"Ore alerts";case FPS->"FPS";case COORDINATES->"Coordinates";case INVENTORY->"Inventory";case CRAFT->"Crafting";case BALANCE->"Solde";case GEMS->"Gemmes";case PRESTIGE->"Prestige";};}

    private PanelLayout panel() { return HudLayout.panel(selected); }
    private void select(HudLayout.Widget widget) { selected = widget; dragging = false; resizing = false; rebuildWidgets(); }
    private void button(String title, int x, int y, int width, Runnable action) { addRenderableWidget(new StatsScreen.FlatButton(x, y, width, title, action)); }

    @Override public void extractRenderState(GuiGraphicsExtractor g,int mouseX,int mouseY,float partialTick){
        g.fill(0,0,width,height,0x65000000);
        for(int x=16;x<width;x+=24)for(int y=16;y<height-16;y+=24)g.fill(x,y,x+1,y+1,0x28444444);
        HudLayout.draw(g,true);
        for(var entry:HudLayout.bounds.entrySet()){var box=entry.getValue();int color=entry.getKey()==selected?UiTheme.TEXT:0x66777777;if(entry.getKey()==selected||box.contains(mouseX,mouseY))g.outline(box.x()-2,box.y()-2,box.width()+4,box.height()+4,UiTheme.alpha(color,.6f));if(entry.getKey()==selected)UiTheme.rounded(g,box.x()+box.width()-4,box.y()+box.height()-4,8,8,color);if(!HudLayout.panel(entry.getKey()).visible)kiru.swing.i18n.FrenchUI.draw(g,font,"Hidden",box.x()+4,box.y()+4,UiTheme.MUTED,true);}
        if(dragging&&guides!=null&&HudLayout.settings.alignmentGuides){
            if(guides.vertical()!=null){int gx=guides.vertical().intValue();g.fill(gx,0,gx+1,height,0xAA84BCEB);}
            if(guides.horizontal()!=null){int gy=guides.horizontal().intValue();g.fill(0,gy,width,gy+1,0xAA84BCEB);}
            if(guides.verticalGap()!=null)UiTheme.label(g,"Espacement vertical : "+Math.round(guides.verticalGap())+" px",Math.clamp(mouseX+10,8,width-180),Math.clamp(mouseY-30,8,height-16),172,.75f,0xFFA2D9C0,false);
            if(guides.gap()!=null)UiTheme.label(g,"Espacement \u00e9gal : "+Math.round(guides.gap())+" px",Math.clamp(mouseX+10,8,width-180),Math.clamp(mouseY-18,8,height-16),172,.75f,0xFFA2D9C0,false);
        }
        if(!controlsHidden){
            if(alignmentTools){UiTheme.panel(g,toolsX,toolsY,212,141);UiTheme.label(g,"ALIGNER \u00b7 A pour fermer",toolsX+8,toolsY+12,196,.75f,UiTheme.TEXT,false);}
            int x=inspector.x(),y=inspector.y(),w=inspector.width();
            if(!alignmentTools){UiTheme.panel(g,x,y,w,inspector.height());
            UiTheme.label(g,"Éditeur du HUD",x+10,y+13,w-158,.95f,UiTheme.TEXT,true);
            int hint=y+(selected==HudLayout.Widget.SESSION?119:94);
            UiTheme.label(g,"A : aligner · H : masquer · Alt : sans aimantation",x+10,hint,w-20,.7f,UiTheme.MUTED,false);}
        }
        super.extractRenderState(g,mouseX,mouseY,partialTick);
    }

    @Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) { return true; }
        if (event.button() != com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT) { return false; }
        if(toolsContains(event.x(),event.y())||!controlsHidden&&!alignmentTools&&inspector.contains(event.x(),event.y()))return true;
        var widgets = new java.util.ArrayList<>(HudLayout.bounds.keySet());
        java.util.Collections.reverse(widgets);
        if (widgets.remove(selected)) { widgets.addFirst(selected); }
        for (var widget : widgets) {
            var box = HudLayout.bounds.get(widget);
            if (!box.contains(event.x(), event.y())) { continue; }
            selected = widget;
            dragBox = box;
            grabX = event.x() - box.x(); grabY = event.y() - box.y();
            resizing = event.x() >= box.x() + box.width() - 12 && event.y() >= box.y() + box.height() - 12;
            dragging = !resizing;
            resizeStartX = event.x(); resizeStartScale = panel().scale; resizeWidth = box.width();
            panel().move(box.x(), box.y(), width, height, box.width(), box.height());
            rebuildWidgets();
            return true;
        }
        return false;
    }

    @Override public boolean mouseDragged(net.minecraft.client.input.MouseButtonEvent event, double deltaX, double deltaY) {
        if (dragging && dragBox != null) {
            double px=event.x()-grabX,py=event.y()-grabY;guides=null;
            if(HudLayout.settings.snapping&&!event.hasAltDown()){
                var others=HudLayout.bounds.entrySet().stream().filter(e->e.getKey()!=selected&&HudLayout.panel(e.getKey()).visible).map(e->{var b=e.getValue();return new HudAlignment.Box(b.x(),b.y(),b.width(),b.height());}).toList();
                guides=HudAlignment.snap(new HudAlignment.Box(px,py,dragBox.width(),dragBox.height()),others,width,height,5);px=guides.x();py=guides.y();
            }
            panel().move(px,py,width,height,dragBox.width(),dragBox.height());
            return true;
        }
        if (resizing && dragBox != null) {
            double scale = Math.clamp(resizeStartScale * (1 + (event.x() - resizeStartX) / Math.max(1, resizeWidth)), .4, maximumScale(dragBox));
            panel().scale = scale;
            int newWidth = (int) Math.ceil(dragBox.width() * scale * globalScale() / dragBox.scale());
            int newHeight = (int) Math.ceil(dragBox.height() * scale * globalScale() / dragBox.scale());
            panel().move(dragBox.x(), dragBox.y(), width, height, Math.min(width, newWidth), Math.min(height, newHeight));
            return true;
        }
        return super.mouseDragged(event, deltaX, deltaY);
    }

    @Override public boolean mouseReleased(net.minecraft.client.input.MouseButtonEvent event) {
        if (dragging || resizing) { dragging = false; resizing = false; HudLayout.save(); return true; }
        return super.mouseReleased(event);
    }

    @Override public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if(toolsContains(x,y)||!controlsHidden&&!alignmentTools&&inspector.contains(x,y))return true;
        for (var entry : HudLayout.bounds.entrySet()) { if (entry.getValue().contains(x, y)) { selected = entry.getKey(); break; } }
        resize(panel().scale + (vertical > 0 ? .05 : vertical < 0 ? -.05 : 0));
        return true;
    }

    private void resize(double scale){resize(scale,true);}
    private void resize(double scale,boolean refresh) {
        var current = HudLayout.bounds.get(selected);
        panel().scale = Math.clamp(scale, .4, current == null ? 2.5 : maximumScale(current));
        if (current != null) {
            double ratio = panel().scale * globalScale() / current.scale();
            panel().move(current.x(), current.y(), width, height, Math.min(width, (int) Math.ceil(current.width() * ratio)), Math.min(height, (int) Math.ceil(current.height() * ratio)));
        }
        HudLayout.save();
        if(refresh)rebuildWidgets();
    }

    private double globalScale(){return kiru.swing.ui.UiScaling.hud(minecraft.getWindow().getWidth(),width,kiru.swing.ui.UiOptions.current);}
    private double maximumScale(PanelLayout.Bounds box) {
        return Math.max(.4, Math.min(2.5, Math.min((width - 8.0) * box.scale() / box.width() / globalScale(), (height - 8.0) * box.scale() / box.height() / globalScale())));
    }

    @Override public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
        if(event.key()==com.mojang.blaze3d.platform.InputConstants.KEY_A){alignmentTools=!alignmentTools;rebuildWidgets();return true;}
        if(event.key()==com.mojang.blaze3d.platform.InputConstants.KEY_H){toggleControls();return true;}
        var box = HudLayout.bounds.get(selected);
        if (box != null && event.key() >= com.mojang.blaze3d.platform.InputConstants.KEY_RIGHT && event.key() <= com.mojang.blaze3d.platform.InputConstants.KEY_UP) {
            int step = event.hasShiftDown() ? 5 : 1;
            int dx = event.key() == com.mojang.blaze3d.platform.InputConstants.KEY_RIGHT ? step : event.key() == com.mojang.blaze3d.platform.InputConstants.KEY_LEFT ? -step : 0;
            int dy = event.key() == com.mojang.blaze3d.platform.InputConstants.KEY_DOWN ? step : event.key() == com.mojang.blaze3d.platform.InputConstants.KEY_UP ? -step : 0;
            panel().move(box.x() + dx, box.y() + dy, width, height, box.width(), box.height()); HudLayout.save(); return true;
        }
        return super.keyPressed(event);
    }
    @Override public void onClose(){minecraft.gui.setScreen(new kiru.swing.modules.HubScreen());}
    @Override public boolean isPauseScreen() { return false; }
    @Override public void removed() { HudLayout.save(); }

    @Override public void drawWebBackground(GuiGraphicsExtractor g,int mouseX,int mouseY){
        for(int x=16;x<width;x+=24)for(int y=16;y<height-16;y+=24)g.fill(x,y,x+1,y+1,0x28444444);
        HudLayout.draw(g,true);
        for(var entry:HudLayout.bounds.entrySet()){var box=entry.getValue();int color=entry.getKey()==selected?UiTheme.TEXT:0x66777777;if(entry.getKey()==selected||box.contains(mouseX,mouseY))g.outline(box.x()-2,box.y()-2,box.width()+4,box.height()+4,UiTheme.alpha(color,.6f));if(entry.getKey()==selected)UiTheme.rounded(g,box.x()+box.width()-4,box.y()+box.height()-4,8,8,color);if(!HudLayout.panel(entry.getKey()).visible)kiru.swing.i18n.FrenchUI.draw(g,font,"Hidden",box.x()+4,box.y()+4,UiTheme.MUTED,true);}
        if(dragging&&guides!=null&&HudLayout.settings.alignmentGuides){
            if(guides.vertical()!=null){int gx=guides.vertical().intValue();g.fill(gx,0,gx+1,height,0xAA84BCEB);}
            if(guides.horizontal()!=null){int gy=guides.horizontal().intValue();g.fill(0,gy,width,gy+1,0xAA84BCEB);}
            if(guides.verticalGap()!=null)UiTheme.label(g,"Espacement vertical : "+Math.round(guides.verticalGap())+" px",Math.clamp(mouseX+10,8,width-180),Math.clamp(mouseY-30,8,height-16),172,.75f,0xFFA2D9C0,false);
            if(guides.gap()!=null)UiTheme.label(g,"Espacement \u00e9gal : "+Math.round(guides.gap())+" px",Math.clamp(mouseX+10,8,width-180),Math.clamp(mouseY-18,8,height-16),172,.75f,0xFFA2D9C0,false);
        }

    }
    private com.google.gson.JsonObject webModel(){var m=kiru.swing.web.WebUi.page("hudeditor","Éditeur du HUD","Glisser pour déplacer · coins pour redimensionner");m.addProperty("hidden",controlsHidden);m.addProperty("selected",selected.ordinal());m.addProperty("selectedLabel",kiru.swing.i18n.FrenchUI.text(label(selected)));m.addProperty("visible",panel().visible);m.addProperty("scale",Math.round(panel().scale*100));m.addProperty("opacity",Math.round(panel().opacity*100));m.addProperty("snapping",HudLayout.settings.snapping);m.addProperty("guides",HudLayout.settings.alignmentGuides);m.addProperty("style",styleName());var choices=new com.google.gson.JsonArray();for(var widget:HudLayout.Widget.values())choices.add(kiru.swing.web.WebUi.object("id","widget:"+widget.ordinal(),"label",kiru.swing.i18n.FrenchUI.text(label(widget)),"selected",widget==selected));m.add("choices",choices);return m;}
    private String styleName(){return HudLayout.style(selected).label();}
    private void webAction(String id,String value){if(id.startsWith("widget:")){select(HudLayout.Widget.values()[Math.clamp(Integer.parseInt(id.substring(7)),0,HudLayout.Widget.values().length-1)]);return;}if(id.startsWith("align:")){align(Math.clamp(Integer.parseInt(id.substring(6)),0,5));return;}switch(id){case "back"->minecraft.gui.setScreen(null);case "modules"->onClose();case "hide"->toggleControls();case "visible"->panel().visible=!panel().visible;case "scale"->resize(Double.parseDouble(value)/100,false);case "opacity"->panel().opacity=Math.clamp(Double.parseDouble(value)/100,0,1);case "reset"->HudLayout.reset(selected);case "snap"->HudLayout.settings.snapping=!HudLayout.settings.snapping;case "guides"->HudLayout.settings.alignmentGuides=!HudLayout.settings.alignmentGuides;case "style"->{var choices=kiru.swing.ui.SurfaceStyle.choices();panel().style=choices.get((choices.indexOf(HudLayout.style(selected))+1)%choices.size());}}HudLayout.save();}
    private net.minecraft.client.input.MouseButtonEvent webEvent(double x,double y,int button){int mods=kiru.swing.compat.NativeInput.keyDown(minecraft.getWindow(),com.mojang.blaze3d.platform.InputConstants.KEY_LALT)||kiru.swing.compat.NativeInput.keyDown(minecraft.getWindow(),com.mojang.blaze3d.platform.InputConstants.KEY_RALT)?com.mojang.blaze3d.platform.InputConstants.MOD_ALT:0;return new net.minecraft.client.input.MouseButtonEvent(x,y,new net.minecraft.client.input.MouseButtonInfo(button<0?com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT:button,mods));}
    @Override public boolean webMouse(int type,double x,double y,int button){if(!dragging&&!resizing&&kiru.swing.web.WebUi.controlContains(this,x,y))return false;boolean old=controlsHidden;controlsHidden=true;try{boolean handled=kiru.swing.web.WebUi.nativeInput(()->{var e=webEvent(x,y,button);if(type==1)return mouseClicked(e,false);if(type==2)return mouseReleased(e);if(type==0&&(dragging||resizing))return mouseDragged(e,0,0);return false;});if(handled&&type==1&&button==com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT)setDragging(true);if(type==2)setDragging(false);return handled;}finally{controlsHidden=old;}}
    @Override public boolean webWheel(double x,double y,double dx,double dy){if(kiru.swing.web.WebUi.controlContains(this,x,y))return false;boolean old=controlsHidden;controlsHidden=true;try{return kiru.swing.web.WebUi.nativeInput(()->mouseScrolled(x,y,dx,dy));}finally{controlsHidden=old;}}
    @Override public boolean webKey(net.minecraft.client.input.KeyEvent event,boolean down){return down&&(event.key()==com.mojang.blaze3d.platform.InputConstants.KEY_H||event.key()==com.mojang.blaze3d.platform.InputConstants.KEY_A||event.key()>=com.mojang.blaze3d.platform.InputConstants.KEY_RIGHT&&event.key()<=com.mojang.blaze3d.platform.InputConstants.KEY_UP)&&kiru.swing.web.WebUi.nativeInput(()->keyPressed(event));}

}