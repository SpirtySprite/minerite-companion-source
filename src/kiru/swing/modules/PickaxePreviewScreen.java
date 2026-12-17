package kiru.swing.modules;
import kiru.swing.hud.UiTheme;
import kiru.swing.stats.StatsScreen;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
public final class PickaxePreviewScreen extends Screen implements kiru.swing.web.WebUi.SurfaceHost,kiru.swing.web.WebUi.InputHost {
    private final Screen parent;private final PreviewOrbit orbit;private boolean dragging;private final PickaxeWebStage webStage;
    public PickaxePreviewScreen(Screen parent,PreviewOrbit orbit){super(kiru.swing.i18n.FrenchUI.component("Third-person preview"));this.parent=parent;this.orbit=orbit;this.webStage=new PickaxeWebStage(orbit);if(parent instanceof AppearanceScreen studio && kiru.swing.web.WebUi.active(parent))webStage.preview(studio.previewModel());}
    @Override protected void init(){addRenderableWidget(new StatsScreen.FlatButton(width-90,12,78,"Back",this::onClose));addRenderableWidget(new StatsScreen.FlatButton(12,height-32,84,"Reset view",()->orbit.reset()));kiru.swing.web.WebUi.attach(this,()->{var m=kiru.swing.web.WebUi.page("studio","Aperçu de la pioche","Glisser pour tourner · molette pour zoomer");m.addProperty("fullscreen",true);m.addProperty("inWorld",minecraft.player!=null);m.addProperty("chosen","Vue du personnage");return m;},(id,value)->{if(id.equals("back"))onClose();else if(id.equals("reset-view"))orbit.reset();});}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){UiTheme.screen(g,8,8,width-16,height-16);kiru.swing.i18n.FrenchUI.menu(g,font,"Third-person preview",20,20,UiTheme.TEXT,false);UiTheme.menuTitle(g,font,kiru.swing.i18n.FrenchUI.trim(font,"Drag to orbit / scroll to zoom / right click to reset",(int)((width-126)/.8)),110,height-25,.8f,UiTheme.MUTED);PlayerPickaxePreview.draw(g,18,46,width-36,height-94,orbit);super.extractRenderState(g,mx,my,dt);}
    @Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent e,boolean twice){if(super.mouseClicked(e,twice))return true;if(e.y()<44||e.y()>=height-44)return false;if(e.button()==com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT){orbit.reset();return true;}if(e.button()==com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT){dragging=true;return true;}return false;}
    @Override public boolean mouseDragged(net.minecraft.client.input.MouseButtonEvent e,double dx,double dy){if(dragging){orbit.drag(dx,dy);return true;}return super.mouseDragged(e,dx,dy);}
    @Override public boolean mouseReleased(net.minecraft.client.input.MouseButtonEvent e){if(dragging){dragging=false;return true;}return super.mouseReleased(e);}
    @Override public boolean mouseScrolled(double x,double y,double dx,double dy){orbit.scroll(dy);return true;}
    @Override public void drawWebSurface(GuiGraphicsExtractor g,String id,int x,int y,int w,int h){webStage.draw(g,x,y,w,h);}
    @Override public boolean webMouse(int type,double x,double y,int button){return webStage.mouse(type,x,y,button);}
    @Override public boolean webWheel(double x,double y,double dx,double dy){return webStage.wheel(x,y,dy);}
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
    @Override public boolean isPauseScreen(){return false;}
}
