package kiru.swing.menus;

import java.util.*;
import kiru.swing.hud.UiTheme;
import kiru.swing.stats.StatsScreen.FlatButton;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.*;
import net.minecraft.network.chat.Component;
import static kiru.swing.menus.InventoryButtonGeometry.Box;


public final class InventoryButtonEditorScreen extends Screen implements kiru.swing.web.WebUi.SurfaceHost,kiru.swing.web.WebUi.InputHost {
    private final Screen parent;
    private InventoryButtonSettings.Shortcut selected,dragging;
    private List<InventoryButtons.Hit> hits=List.of();
    private boolean layoutDirty=true;
    private int left,top,iw,ih;private double grabX,grabY;private FlatButton modify;
    public InventoryButtonEditorScreen(Screen parent){super(Component.literal("Placer les boutons"));this.parent=parent;}
    @Override protected void init(){
        dragging=null;layoutDirty=true;iw=176;ih=Math.min(166,height-100);left=(width-iw)/2;top=51+(height-94-ih)/2;
        if(selected!=null&&!InventoryButtons.settings().profile().buttons.contains(selected))selected=null;
        if(kiru.swing.web.WebUi.enabled()){kiru.swing.web.WebUi.attach(this,this::webModel,this::webAction);return;}
        addRenderableWidget(new FlatButton(width-74,10,64,"Terminer",this::onClose));
        int controlsY=height-29,slot=Math.min(100,(width-24)/4);
        addRenderableWidget(new FlatButton(8,controlsY,slot-4,"Ajouter",()->{if(InventoryButtons.settings().profile().buttons.size()>=32)return;var b=new InventoryButtonSettings.Shortcut();b.x=-42;b.y=0;InventoryButtons.settings().profile().buttons.add(b);selected=b;InventoryButtons.save();minecraft.gui.setScreen(new InventoryButtonOptionsScreen(this,b));}));
        modify=addRenderableWidget(new FlatButton(8+slot,controlsY,slot-4,"Modifier",()->{if(selected!=null)minecraft.gui.setScreen(new InventoryButtonOptionsScreen(this,selected));}));
        addRenderableWidget(new FlatButton(8+2*slot,controlsY,slot-4,"Profils",()->minecraft.gui.setScreen(new InventoryButtonsSettingsScreen(this))));
        addRenderableWidget(new FlatButton(8+3*slot,controlsY,slot-4,"Grille",()->{var s=InventoryButtons.settings();s.snap=!s.snap;InventoryButtons.save();}));
    }
    private List<Box> obstacles(){return List.of(new Box(left-4,top-4,iw+8,ih+8),new Box(0,0,width,48),new Box(0,height-37,width,37));}
    private void place(){
        var placed=new ArrayList<>(InventoryButtons.layout(width,height,left,top,obstacles()));
        var blocked=new ArrayList<>(obstacles());for(var hit:placed)blocked.add(hit.box());
        for(var b:InventoryButtons.settings().profile().buttons)if(!b.enabled){var box=InventoryButtonGeometry.place(width,height,left,top,b,blocked);if(box!=null){placed.add(new InventoryButtons.Hit(b,box));blocked.add(box);}}
        hits=placed;layoutDirty=false;
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
        g.fill(0,0,width,height,0xE6101319);
        var s=InventoryButtons.settings();
        if(s.snap){int step=Math.max(8,s.grid);for(int x=left%step;x<width;x+=step)g.fill(x,48,x+1,height-38,0x103F4855);for(int y=50+top%step;y<height-38;y+=step)g.fill(0,y,width,y+1,0x103F4855);}
        UiTheme.panel(g,left-4,top-4,iw+8,ih+8,.8f);
        UiTheme.label(g,"ZONE DE L’INVENTAIRE",left+8,top+9,iw-16,.8f,UiTheme.MUTED,false);

        for(int row=0;row<4;row++)for(int col=0;col<9;col++){int x=left+8+col*18,y=top+ih-81+row*18;UiTheme.rounded(g,x,y,16,16,0xFF262B34);}
        if(layoutDirty)place();
        for(var hit:hits){boolean over=hit.box().contains(mx,my);InventoryButtons.paint(g,hit.button(),hit.box(),over,hit.button()==selected);if(!hit.button().enabled)g.outline(hit.box().x(),hit.box().y(),hit.box().w(),hit.box().h(),UiTheme.MUTED);if(over&&dragging==null)g.setTooltipForNextFrame(font,Component.literal(hit.button().label+" · clic droit : personnaliser"),mx,my);}
        g.fill(0,0,width,47,0xF013171D);g.fill(0,height-37,width,height,0xF013171D);
        UiTheme.label(g,"Boutons d’inventaire",10,10,width-100,1.1f,UiTheme.TEXT,true);
        UiTheme.label(g,s.profile().name+" · glisser pour déplacer · grille "+(s.snap?s.grid+" px":"désactivée"),10,29,width-20,.8f,UiTheme.MUTED,false);
        modify.active=selected!=null;
        super.extractRenderState(g,mx,my,dt);
    }
    @Override public boolean mouseClicked(MouseButtonEvent event,boolean twice){
        if(event.y()<48||event.y()>=height-37)return super.mouseClicked(event,twice);
        for(var hit:hits)if(hit.box().contains(event.x(),event.y())){
            selected=hit.button();if(event.button()==com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT){minecraft.gui.setScreen(new InventoryButtonOptionsScreen(this,selected));return true;}
            if(event.button()==com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT){dragging=selected;grabX=event.x()-hit.box().x();grabY=event.y()-hit.box().y();}return true;
        }
        selected=null;return true;
    }
    @Override public boolean mouseDragged(MouseButtonEvent event,double dx,double dy){
        if(dragging==null)return super.mouseDragged(event,dx,dy);
        var s=InventoryButtons.settings();int step=s.snap?s.grid:1;
        dragging.x=InventoryButtonGeometry.snap(event.x()-grabX-left,step);dragging.y=InventoryButtonGeometry.snap(event.y()-grabY-top,step);layoutDirty=true;return true;
    }
    @Override public boolean mouseReleased(MouseButtonEvent event){
        if(dragging!=null){mouseDragged(event,0,0);place();var moved=dragging;for(var hit:hits)if(hit.button()==moved){moved.x=hit.box().x()-left;moved.y=hit.box().y()-top;}dragging=null;InventoryButtons.save();return true;}return super.mouseReleased(event);
    }
    @Override public void onClose(){dragging=null;InventoryButtons.save();minecraft.gui.setScreen(parent);}
    @Override public boolean isPauseScreen(){return false;}

    @Override public void drawWebBackground(GuiGraphicsExtractor g,int mx,int my){
        var s=InventoryButtons.settings();
        if(s.snap){int step=Math.max(8,s.grid);for(int x=left%step;x<width;x+=step)g.fill(x,48,x+1,height-38,0x103F4855);for(int y=50+top%step;y<height-38;y+=step)g.fill(0,y,width,y+1,0x103F4855);}
        UiTheme.panel(g,left-4,top-4,iw+8,ih+8,.8f);
        UiTheme.label(g,"ZONE DE L’INVENTAIRE",left+8,top+9,iw-16,.8f,UiTheme.MUTED,false);

        for(int row=0;row<4;row++)for(int col=0;col<9;col++){int x=left+8+col*18,y=top+ih-81+row*18;UiTheme.rounded(g,x,y,16,16,0xFF262B34);}
        if(layoutDirty)place();
        for(var hit:hits){boolean over=hit.box().contains(mx,my);InventoryButtons.paint(g,hit.button(),hit.box(),over,hit.button()==selected);if(!hit.button().enabled)g.outline(hit.box().x(),hit.box().y(),hit.box().w(),hit.box().h(),UiTheme.MUTED);if(over&&dragging==null)g.setTooltipForNextFrame(font,Component.literal(hit.button().label+" · clic droit : personnaliser"),mx,my);}

    }
    private com.google.gson.JsonObject webModel(){var m=kiru.swing.web.WebUi.page("inventoryeditor","Boutons d’inventaire","Glisser pour déplacer · clic droit pour personnaliser");var s=InventoryButtons.settings();m.addProperty("selected",selected!=null);m.addProperty("selectedLabel",selected==null?"Sélectionnez un bouton":selected.label);m.addProperty("command",selected==null?"":selected.command);m.addProperty("profile",s.profile().name);m.addProperty("count",s.profile().buttons.size());m.addProperty("snapping",s.snap);return m;}
    private void webAction(String id,String value){switch(id){case "back"->onClose();case "add"->{if(InventoryButtons.settings().profile().buttons.size()>=32)return;var b=new InventoryButtonSettings.Shortcut();b.x=-42;b.y=0;InventoryButtons.settings().profile().buttons.add(b);selected=b;InventoryButtons.save();minecraft.gui.setScreen(new InventoryButtonOptionsScreen(this,b));}case "edit"->{if(selected!=null)minecraft.gui.setScreen(new InventoryButtonOptionsScreen(this,selected));}case "profiles"->minecraft.gui.setScreen(new InventoryButtonsSettingsScreen(this));case "snap"->{var s=InventoryButtons.settings();s.snap=!s.snap;InventoryButtons.save();}}}
    @Override public boolean webMouse(int type,double x,double y,int button){if(dragging==null&&kiru.swing.web.WebUi.controlContains(this,x,y))return false;boolean handled=kiru.swing.web.WebUi.nativeInput(()->{var e=new MouseButtonEvent(x,y,new MouseButtonInfo(button<0?com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT:button,0));if(type==1)return mouseClicked(e,false);if(type==2)return mouseReleased(e);if(type==0&&dragging!=null)return mouseDragged(e,0,0);return false;});if(handled&&type==1&&button==com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT)setDragging(true);if(type==2)setDragging(false);return handled;}

}