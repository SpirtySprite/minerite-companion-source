package kiru.swing.hud;

import com.mojang.blaze3d.platform.InputConstants;
import kiru.swing.stats.StatsScreen;
import kiru.swing.hud.HudEditorGeometry.Corner;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class HudEditor extends Screen implements kiru.swing.web.WebUi.SurfaceHost,kiru.swing.web.WebUi.InputHost {
    private HudLayout.Widget selected = HudLayout.Widget.SESSION;
    private final HudEditHistory history=new HudEditHistory();
    private HudEditHistory.Snapshot gestureBefore;
    private int nudgeKey=-1;
    private long positionLabelUntil;
    private long lastRangeChange;
    private String lastRange="";
    private record Position(boolean positioned,double x,double y){}
    private final java.util.Map<HudLayout.Widget,Position> previousPlacement=new java.util.EnumMap<>(HudLayout.Widget.class);
    private boolean dragging;
    private boolean resizing;
    private double grabX, grabY;
    private double resizeStartX,resizeStartY,resizeStartScale;
    private Corner resizeCorner;
    private int cancelKey=-1;
    private boolean consumeGestureRelease;
    private PanelLayout.Bounds dragBox;
    // Minecraft also draws the gameplay HUD under this screen. Input must use the editor preview.
    private final java.util.EnumMap<HudLayout.Widget,PanelLayout.Bounds> editorBounds=new java.util.EnumMap<>(HudLayout.Widget.class);
    private boolean controlsHidden,dockTop=true;
    private HudEditorGeometry inspector;
    private enum Tray { NONE, WIDGETS, ADJUST, ALIGN }
    private Tray tray=Tray.NONE;
    private boolean showExamples;
    private final java.util.EnumSet<HudLayout.Widget> newlyShown=java.util.EnumSet.noneOf(HudLayout.Widget.class);
    public boolean examples(){return showExamples;}
    boolean includes(HudLayout.Widget widget){
        return showExamples||widget==selected||(HudLayout.panel(widget).visible&&(HudLayout.wasLive(widget)||newlyShown.contains(widget)));
    }
    private void refreshControls(){if(nativeControlsReady)rebuildWidgets();}
    private void toggleTray(Tray next){tray=tray==next?Tray.NONE:next;refreshControls();}

    private HudAlignment.Snap guides;

    private final Screen parent;
    public HudEditor(){this(null,null);}
    public HudEditor(HudLayout.Widget widget){this(widget,null);}
    public HudEditor(HudLayout.Widget widget,Screen parent){
        super(kiru.swing.i18n.FrenchUI.component("HUD editor"));
        this.parent=parent;
        if(widget!=null){selected=widget;tray=Tray.ADJUST;}
    }

    private boolean playMenu;
    public static HudEditor playMenu(){
        var editor=new HudEditor();
        editor.playMenu=true;
        return editor;
    }
    private void openModules(){minecraft.gui.setScreen(new kiru.swing.modules.HubScreen(this));}
    private boolean wardrobeAllowed(){return kiru.swing.modules.RemoteModules.allowed("cosmetics") && kiru.swing.modules.RemoteModules.allowed("localcosmetics");}
    private void openWardrobe(){if(wardrobeAllowed())minecraft.gui.setScreen(new kiru.swing.cosmetics.CosmeticCatalogScreen(this));}
    private boolean nativeControlsReady;
    @Override protected void init() {
        int widgetRows=(HudLayout.Widget.values().length+3)/4;
        int h=switch(tray){case NONE->31;case WIDGETS->85+23*widgetRows;case ADJUST->140;case ALIGN->119;};
        inspector=tray==Tray.NONE?HudEditorGeometry.fit(width,height,dockTop,h)
            :HudEditorGeometry.beside(width,height,dockTop,h,editorBounds.get(selected));
        int x=inspector.x(),y=inspector.y(),w=inspector.width();
        nativeControlsReady=!kiru.swing.web.WebUi.enabled();
        if(!nativeControlsReady){kiru.swing.web.WebUi.attach(this,this::webModel,this::webAction);return;}
        if(controlsHidden){button("Outils · H",8,height-28,68,this::toggleControls);return;}
        if(playMenu && tray==Tray.NONE){
            int cx=width/2,cy=height/2;
            button("Modules",cx-54,cy-10,108,this::openModules);
            if(wardrobeAllowed())button("Cosmétiques",cx-98,cy+14,95,this::openWardrobe);
            button("Réglages",cx+3,cy+14,95,()->webAction("preferences",""));
        }
        int gap=3,left=x+5,usable=w-10,dockY=y+h-25;
        int hideWidth=46;
        int cell=(usable-hideWidth-gap*4)/4;
        button("Panneaux",left,dockY,cell,()->toggleTray(Tray.WIDGETS));
        button(cell>=70?kiru.swing.i18n.FrenchUI.text(label(selected))+" ›":"Options",left+cell+gap,dockY,cell,()->toggleTray(Tray.ADJUST));
        button("Aligner",left+(cell+gap)*2,dockY,cell,()->toggleTray(Tray.ALIGN));
        button("Masquer",left+(cell+gap)*3,dockY,hideWidth,this::toggleControls);
        button("Terminer",left+(cell+gap)*3+hideWidth+gap,dockY,cell,()->webAction("back",""));
        if(tray==Tray.NONE)return;
        int top=y+19;
        if(tray==Tray.WIDGETS){
            button("Modules",x+w-64,y+1,60,this::openModules);
            int col=(usable-gap*3)/4;
            for(var widget:HudLayout.Widget.values()){
                int n=widget.ordinal();
                button((selected==widget?"✓ ":"")+kiru.swing.i18n.FrenchUI.text(label(widget)),left+n%4*(col+gap),top+n/4*23,col,()->select(widget));
            }
            int third=(usable-gap*2)/3;
            int actions=top+23*widgetRows+2;
            button(showExamples?"Vue en jeu":"Tous les aperçus",left,actions,third,()->webAction("examples",""));
            button("Placer auto",left+third+gap,actions,third,()->webAction("arrange",""));
            var undo=addRenderableWidget(new StatsScreen.FlatButton(left+2*(third+gap),actions,third,"Annuler",()->webAction("undo-placement","")));
            undo.active=!previousPlacement.isEmpty();
        }else if(tray==Tray.ADJUST){
            int third=(usable-gap*2)/3;
            button(panel().visible?"Visible":"Masqué",left,top,third,()->webAction("visible",""));
            button("Taille −",left+third+gap,top,third,()->resize(panel().scale-.05));
            button("Taille +",left+(third+gap)*2,top,third,()->resize(panel().scale+.05));
            button(styleName(),left,top+23,third,()->webAction("style",""));
            button("Opacité −",left+third+gap,top+23,third,()->webAction("opacity",String.valueOf(Math.round(panel().opacity*100)-5)));
            button("Opacité +",left+(third+gap)*2,top+23,third,()->webAction("opacity",String.valueOf(Math.round(panel().opacity*100)+5)));
            button("Rétablir",left,top+46,third,()->webAction("reset",""));
            if(selected==HudLayout.Widget.SESSION){
                button("Lignes −",left+third+gap,top+46,third,()->webAction("rows-down",""));
                button("Lignes +",left+(third+gap)*2,top+46,third,()->webAction("rows-up",""));
            }
        }else{
            int third=(usable-gap*2)/3;
            String[] labels={"Gauche","Centrer H","Droite","Haut","Centrer V","Bas"};
            for(int i=0;i<6;i++){int mode=i;button(labels[i],left+i%3*(third+gap),top+i/3*23,third,()->align(mode));}
            button("Aimantation "+(HudLayout.settings.snapping?"✓":"○"),left,top+46,third,()->webAction("snap",""));
            button("Repères "+(HudLayout.settings.alignmentGuides?"✓":"○"),left+third+gap,top+46,third,()->webAction("guides",""));
            button(dockTop?"Ancrer en bas":"Ancrer en haut",left+(third+gap)*2,top+46,third,()->webAction("dock",""));
        }
    }
    private void align(int mode){
        var box=placementBounds();
        if(box==null)return;
        var target=HudAlignment.align(new HudAlignment.Box(box.x(),box.y(),box.width(),box.height()),width,height,mode);
        place(box,(int)Math.round(target.x()),(int)Math.round(target.y()),-1);
    }

    private PanelLayout.Bounds placementBounds(){
        var box=editorBounds.get(selected);
        if(box==null||!panel().positioned)return box;
        // Several input events can arrive before Minecraft draws the next HUD frame.
        int x=(int)Math.round(panel().x*Math.max(0,width-box.width()));
        int y=(int)Math.round(panel().y*Math.max(0,height-box.height()));
        return new PanelLayout.Bounds(x,y,box.width(),box.height(),box.scale());
    }

    private void place(PanelLayout.Bounds box,int x,int y,int key){
        x=Math.clamp(x,0,Math.max(0,width-box.width()));
        y=Math.clamp(y,0,Math.max(0,height-box.height()));
        positionLabelUntil=System.nanoTime()+1_300_000_000L;
        if(x==box.x()&&y==box.y())return;
        boolean begin=key<0||key!=nudgeKey;
        var before=begin?HudEditHistory.capture():null;
        if(!panel().positioned)panel().scale=Math.clamp(box.scale()/globalScale(),.4,2.5);
        panel().move(x,y,width,height,box.width(),box.height());
        if(begin)history.remember(before,HudEditHistory.capture());
        nudgeKey=key;
        lastRange="";
        HudLayout.save();
    }
    private void toggleControls(){controlsHidden=!controlsHidden;dragging=false;resizing=false;HudLayout.save();refreshControls();}

    private static String label(HudLayout.Widget widget){return switch(widget){case SESSION->"Session";case OBJECTIVES->"Objectives";case ALERTS->"Ore alerts";case CRATE_LOOT->"Butin des coffres";case STAFF->"Staff en ligne";case BPS->"Blocs par seconde";case FPS->"FPS";case COORDINATES->"Coordinates";case INVENTORY->"Inventory";case CRAFT->"Crafting";case BALANCE->"Solde";case GEMS->"Gemmes";case PRESTIGE->"Prestige";case STATUS->"État du joueur";};}

    private PanelLayout panel() { return HudLayout.panel(selected); }
    private void select(HudLayout.Widget widget) { nudgeKey=-1;positionLabelUntil=0;selected = widget; tray=Tray.ADJUST; dragging = false; resizing = false; refreshControls(); }
    private void button(String title, int x, int y, int width, Runnable action) { addRenderableWidget(new StatsScreen.FlatButton(x, y, width, title, action)); }

    @Override public void extractRenderState(GuiGraphicsExtractor g,int mouseX,int mouseY,float partialTick){
        if(!nativeControlsReady&&!kiru.swing.web.WebUi.active(this))rebuildWidgets();
        g.fill(0,0,width,height,0x65000000);
        drawCanvas(g,mouseX,mouseY);
        if(canvasOnly())return;
        if(nativeControlsReady&&!controlsHidden&&tray!=Tray.NONE)placeNativeInspector();
        if(playMenu && !controlsHidden && !dragging && !resizing && tray==Tray.NONE)
            kiru.swing.front.FrontTheme.logo(g,width/2-13,height/2-40,26);
        if(!controlsHidden){
            int x=inspector.x(),y=inspector.y(),w=inspector.width();
            UiTheme.panel(g,x,y,w,inspector.height());
            if(tray!=Tray.NONE){
                String heading=switch(tray){case WIDGETS->"Panneaux du HUD";case ALIGN->{var box=placementBounds();yield box==null?"Alignement":kiru.swing.i18n.FrenchUI.text(label(selected))+"   ·   X "+box.x()+"   Y "+box.y();}default->kiru.swing.i18n.FrenchUI.text(label(selected))+" · "+Math.round(panel().scale*100)+" %";};
                UiTheme.label(g,heading,x+7,y+6,w-90,.8f,UiTheme.TEXT,true);
            }
        }
        super.extractRenderState(g,mouseX,mouseY,partialTick);
    }

    private void placeNativeInspector(){
        var target=HudEditorGeometry.beside(width,height,dockTop,inspector.height(),editorBounds.get(selected));
        if(target.equals(inspector))return;
        if(target.width()!=inspector.width()){
            int focus=children().indexOf(getFocused());
            rebuildWidgets();
            if(focus>=0&&focus<children().size())setFocused(children().get(focus));
            return;
        }
        for(var child:children())if(child instanceof net.minecraft.client.gui.components.AbstractWidget widget){
            widget.setX(widget.getX()+target.x()-inspector.x());
            widget.setY(widget.getY()+target.y()-inspector.y());
        }
        inspector=target;
    }

    @Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick) {
        nudgeKey=-1;
        if(event.button()==InputConstants.MOUSE_BUTTON_LEFT)consumeGestureRelease=false;
        if(canvasOnly())return true;
        if (super.mouseClicked(event, doubleClick)) { return true; }
        if(!controlsHidden&&inspector.contains(event.x(),event.y()))return true;
        var target=widgetAt(event.x(),event.y());
        if(event.button()==com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT){
            if(target!=null){
                for(String id:kiru.swing.modules.ModuleCatalog.ORDER)if(kiru.swing.modules.ModuleCatalog.widgets(id).contains(target) && kiru.swing.modules.RemoteModules.allowed(id)){
                    kiru.swing.modules.ModuleWorkbench.open(id,this);return true;
                }
            }
        }
        if (event.button() != com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT) { return false; }
        var selectedBox=editorBounds.get(selected);
        resizeCorner=selectedBox==null?null:Corner.at(selectedBox,event.x(),event.y());
        if(resizeCorner!=null)target=selected;
        if(target!=null){
            var box=editorBounds.get(target);
            selected = target;
            guides = null;
            gestureBefore=HudEditHistory.capture();
            dragBox = box;
            grabX = event.x() - box.x(); grabY = event.y() - box.y();
            if(resizeCorner==null&&event.x()>=box.x()+box.width()-12&&event.y()>=box.y()+box.height()-12)
                resizeCorner=Corner.BOTTOM_RIGHT;
            resizing=resizeCorner!=null;
            dragging = !resizing;
            resizeStartX = event.x();
            resizeStartY = event.y();
            // Automatic packing may have reduced this panel to fit the available space.
            resizeStartScale = dragging&&panel().positioned?panel().scale:Math.clamp(box.scale()/globalScale(),.4,2.5);
            return true;
        }
        return false;
    }
    private HudLayout.Widget widgetAt(double x,double y){
        var box=editorBounds.get(selected);
        if(box!=null&&box.contains(x,y))return selected;
        HudLayout.Widget target=null;
        for(var entry:editorBounds.entrySet())if(entry.getValue().contains(x,y))target=entry.getKey();
        return target;
    }

    @Override public boolean mouseDragged(net.minecraft.client.input.MouseButtonEvent event, double deltaX, double deltaY) {
        if (dragging && dragBox != null) {
            double px=event.x()-grabX,py=event.y()-grabY;guides=null;
            if(HudLayout.settings.snapping&&!event.hasAltDown()){
                var others=editorBounds.entrySet().stream().filter(e->e.getKey()!=selected&&HudLayout.panel(e.getKey()).visible).map(e->{var b=e.getValue();return new HudAlignment.Box(b.x(),b.y(),b.width(),b.height());}).toList();
                guides=HudAlignment.snap(new HudAlignment.Box(px,py,dragBox.width(),dragBox.height()),others,width,height,5);px=guides.x();py=guides.y();
            }
            panel().scale=resizeStartScale;
            panel().move(px,py,width,height,dragBox.width(),dragBox.height());
            return true;
        }
        if (resizing && dragBox != null) {
            double dx=event.x()-resizeStartX,dy=event.y()-resizeStartY;
            if(dx==0&&dy==0){gestureBefore.panels().get(selected).apply(panel());return true;}
            var resized=resizeCorner.resize(dragBox,dx,dy,resizeStartScale,maximumScale(dragBox),width,height);
            panel().scale=resized.scale();
            panel().move(resized.x(),resized.y(),width,height,resized.width(),resized.height());
            return true;
        }
        return super.mouseDragged(event, deltaX, deltaY);
    }

    @Override public boolean mouseReleased(net.minecraft.client.input.MouseButtonEvent event) {
        if(consumeGestureRelease&&event.button()==InputConstants.MOUSE_BUTTON_LEFT){consumeGestureRelease=false;return true;}
        if (canvasOnly() && event.button()==com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT) {
            finishGesture(true);
            if(nativeControlsReady)rebuildWidgets();
            return true;
        }
        return super.mouseReleased(event);
    }
    private void finishGesture(boolean keep){
        if(gestureBefore==null)return;
        if(keep){history.remember(gestureBefore,HudEditHistory.capture());HudLayout.save();}
        else HudEditHistory.restore(gestureBefore);
        gestureBefore=null;dragBox=null;guides=null;resizeCorner=null;
        dragging=resizing=false;setDragging(false);lastRange="";nudgeKey=-1;
    }
    @Override public void resize(int width,int height){
        if(canvasOnly()&&(width!=this.width||height!=this.height)){finishGesture(true);consumeGestureRelease=true;}
        super.resize(width,height);
    }

    @Override public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if(canvasOnly())return true;
        if(!controlsHidden&&inspector.contains(x,y))return true;
        var target=widgetAt(x,y);
        if(target==null)return false;
        if(vertical==0)return true;
        selected=target;
        var box=editorBounds.get(selected);
        double base=panel().positioned?panel().scale:box.scale()/globalScale();
        resize(base+Math.copySign(.05,vertical));
        return true;
    }

    private void resize(double scale){resize(scale,true);}
    private void resize(double scale,boolean refresh) {
        var before=HudEditHistory.capture();
        var current = editorBounds.get(selected);
        panel().scale = Math.clamp(scale, .4, current == null ? 2.5 : maximumScale(current));
        if (current != null) {
            double ratio = panel().scale * globalScale() / current.scale();
            panel().move(current.x(), current.y(), width, height, Math.min(width, (int) Math.ceil(current.width() * ratio)), Math.min(height, (int) Math.ceil(current.height() * ratio)));
        }
        HudLayout.save();
        rememberRange("scale",before);
        if(refresh)refreshControls();
    }

    private double globalScale(){return Math.clamp(kiru.swing.ui.UiScaling.hud(minecraft.getWindow().getWidth(),width,kiru.swing.ui.UiOptions.current),.1,4);}
    private double maximumScale(PanelLayout.Bounds box) {
        return Math.max(.4, Math.min(2.5, Math.min((width - 8.0) * box.scale() / box.width() / globalScale(), (height - 8.0) * box.scale() / box.height() / globalScale())));
    }

    @Override public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
        if(event.key()==cancelKey)return true;
        if(canvasOnly()){
            if(event.key()==InputConstants.KEY_ESCAPE||event.hasControlDown()&&event.key()==InputConstants.KEY_Z){
                cancelKey=event.key();finishGesture(false);consumeGestureRelease=true;refreshControls();
            }
            return true;
        }
        if(event.hasControlDown()&&event.key()==com.mojang.blaze3d.platform.InputConstants.KEY_Z){restoreEdit(event.hasShiftDown());return true;}
        if(event.hasControlDown()&&event.key()==com.mojang.blaze3d.platform.InputConstants.KEY_Y){restoreEdit(true);return true;}
        if(playMenu && kiru.swing.modules.ModuleHub.hubKey(event)){minecraft.gui.setScreen(null);return true;}
        if(event.key()==com.mojang.blaze3d.platform.InputConstants.KEY_A){controlsHidden=false;toggleTray(Tray.ALIGN);return true;}
        if(event.key()==com.mojang.blaze3d.platform.InputConstants.KEY_H){toggleControls();return true;}
        var box = placementBounds();
        if (box != null && event.key() >= com.mojang.blaze3d.platform.InputConstants.KEY_RIGHT && event.key() <= com.mojang.blaze3d.platform.InputConstants.KEY_UP) {
            int step = event.hasShiftDown() ? 5 : 1;
            int dx = event.key() == com.mojang.blaze3d.platform.InputConstants.KEY_RIGHT ? step : event.key() == com.mojang.blaze3d.platform.InputConstants.KEY_LEFT ? -step : 0;
            int dy = event.key() == com.mojang.blaze3d.platform.InputConstants.KEY_DOWN ? step : event.key() == com.mojang.blaze3d.platform.InputConstants.KEY_UP ? -step : 0;
            place(box,box.x()+dx,box.y()+dy,event.key());
            return true;
        }
        return super.keyPressed(event);
    }
    @Override public boolean keyReleased(net.minecraft.client.input.KeyEvent event){
        if(event.key()==cancelKey){cancelKey=-1;return true;}
        if(nudgeKey>=0&&nudgeKey==event.key()){nudgeKey=-1;return true;}
        return super.keyReleased(event);
    }
    @Override public void onClose(){
        if(tray!=Tray.NONE&&!controlsHidden){tray=Tray.NONE;refreshControls();return;}
        minecraft.gui.setScreen(playMenu?null:parent==null?new kiru.swing.modules.HubScreen():parent);
    }
    @Override public boolean isPauseScreen() { return false; }
    private void restoreEdit(boolean redo){nudgeKey=-1;positionLabelUntil=0;HudEditHistory.restore(redo?history.redo(HudEditHistory.capture()):history.undo(HudEditHistory.capture()));dragging=resizing=false;gestureBefore=null;lastRange="";refreshControls();}
    private void rememberRange(String kind,HudEditHistory.Snapshot before){kind=kind+":"+selected;var after=HudEditHistory.capture();if(before.equals(after))return;long now=System.nanoTime();if(!kind.equals(lastRange)||now-lastRangeChange>500_000_000L)history.remember(before,HudEditHistory.capture());lastRange=kind;lastRangeChange=now;}
    @Override public void removed() { finishGesture(true);HudLayout.save(); }

    @Override public boolean canvasOnly(){return dragging || resizing;}
    @Override public void drawWebBackground(GuiGraphicsExtractor g,int mouseX,int mouseY){drawCanvas(g,mouseX,mouseY);}
    private void drawCanvas(GuiGraphicsExtractor g,int mouseX,int mouseY){
        if(dragging&&HudLayout.settings.alignmentGuides)for(int x=16;x<width;x+=24)for(int y=16;y<height-16;y+=24)g.fill(x,y,x+1,y+1,UiTheme.alpha(UiTheme.LINE,.38f));
        HudLayout.draw(g,true);
        editorBounds.clear();
        editorBounds.putAll(HudLayout.bounds);
        for(var entry:editorBounds.entrySet()){
            var box=entry.getValue();
            boolean active=entry.getKey()==selected;
            if(playMenu||active||box.contains(mouseX,mouseY)){
                int edge=active?UiTheme.ACCENT:UiTheme.alpha(UiTheme.MUTED,.66f);
                g.outline(box.x()-2,box.y()-2,box.width()+4,box.height()+4,edge);
                if(active)for(var corner:Corner.values()){
                    int x=corner.x(box)-3,y=corner.y(box)-3;
                    UiTheme.roundedRaw(g,x,y,7,7,edge,2);
                    if(!resizing||resizeCorner!=corner)UiTheme.roundedRaw(g,x+1,y+1,5,5,kiru.swing.ui.UiOptions.current.tint(kiru.swing.ui.ClientSkin.PANEL),1);
                }
            }
            if(!HudLayout.panel(entry.getKey()).visible)
                kiru.swing.i18n.FrenchUI.draw(g,font,"Hidden",box.x()+4,box.y()+4,UiTheme.MUTED,true);
        }
        if(canvasOnly()||System.nanoTime()<positionLabelUntil){
            var box=editorBounds.get(selected);
            if(box!=null)drawPlacementLabel(g,box);
        }
        if(dragging&&guides!=null&&HudLayout.settings.alignmentGuides){
            if(guides.vertical()!=null){int gx=guides.vertical().intValue();g.fill(gx,0,gx+1,height,UiTheme.alpha(UiTheme.ACCENT,.75f));}
            if(guides.horizontal()!=null){int gy=guides.horizontal().intValue();g.fill(0,gy,width,gy+1,UiTheme.alpha(UiTheme.ACCENT,.75f));}
            if(guides.verticalGap()!=null)UiTheme.label(g,"Espacement vertical : "+Math.round(guides.verticalGap())+" px",Math.clamp(mouseX+10,8,width-180),Math.clamp(mouseY-30,8,height-16),172,.75f,UiTheme.ACCENT,false);
            if(guides.gap()!=null)UiTheme.label(g,"Espacement \u00e9gal : "+Math.round(guides.gap())+" px",Math.clamp(mouseX+10,8,width-180),Math.clamp(mouseY-18,8,height-16),172,.75f,UiTheme.ACCENT,false);
        }

    }

    private void drawPlacementLabel(GuiGraphicsExtractor g,PanelLayout.Bounds box){
        String text=resizing ? box.width()+" × "+box.height()+"  ·  "+Math.round(panel().scale*100)+" %"
                             : "X "+box.x()+"   Y "+box.y();
        var caption=Component.literal(canvasOnly()?text+"   ·   Échap pour annuler":text);
        float scale=.82f;
        int w=(int)Math.ceil(font.width(kiru.swing.ui.RpgSurfaces.clientComponent(caption))*scale)+10;
        int h=(int)Math.ceil(font.lineHeight*scale)+6;
        int x=Math.clamp(box.x(),2,Math.max(2,width-w-2));
        int y=box.y()>=h+5 ? box.y()-h-4 : Math.min(height-h-2,box.y()+box.height()+5);
        var theme=kiru.swing.ui.UiOptions.current;
        UiTheme.roundedRaw(g,x,y,w,h,theme.tint(kiru.swing.ui.ClientSkin.PANEL),3);
        kiru.swing.ui.RpgSurfaces.clientLabel(g,caption,x+5,y+3,w-9,scale,theme.text());
    }
    private com.google.gson.JsonObject webModel(){var m=kiru.swing.web.WebUi.page("hudeditor","Éditeur du HUD","Glisser pour déplacer · coins pour redimensionner");m.addProperty("playMenu",playMenu);m.addProperty("wardrobe",wardrobeAllowed());m.addProperty("manipulating",dragging||resizing);m.addProperty("tray",tray.name());
        if(tray!=Tray.NONE){
            var box=placementBounds();
            if(box!=null){
                m.addProperty("leftRoom",(double)box.x()/width);
                m.addProperty("rightRoom",(double)(width-box.x()-box.width())/width);
                int vertical=dockTop?box.y():height-box.y()-box.height();
                m.addProperty("dockRoom",(double)vertical/height);
                m.addProperty("position","X "+box.x()+"   Y "+box.y());
            }
        }
        m.addProperty("examples",showExamples);m.addProperty("dockTop",dockTop);m.addProperty("rows",HudLayout.settings.dropRows);m.addProperty("hidden",controlsHidden);m.addProperty("canUndo",history.canUndo());m.addProperty("canRedo",history.canRedo());m.addProperty("canUndoPlacement",!previousPlacement.isEmpty());m.addProperty("selected",selected.ordinal());m.addProperty("selectedLabel",kiru.swing.i18n.FrenchUI.text(label(selected)));m.addProperty("visible",panel().visible);m.addProperty("scale",Math.round(panel().scale*100));m.addProperty("opacity",Math.round(panel().opacity*100));m.addProperty("snapping",HudLayout.settings.snapping);m.addProperty("guides",HudLayout.settings.alignmentGuides);m.addProperty("style",styleName());var choices=new com.google.gson.JsonArray();for(var widget:HudLayout.Widget.values())choices.add(kiru.swing.web.WebUi.object("id","widget:"+widget.ordinal(),"icon",kiru.swing.ui.ModuleIdentity.widgetId(widget),"visible",HudLayout.panel(widget).visible,"label",kiru.swing.i18n.FrenchUI.text(label(widget)),"selected",widget==selected));m.add("choices",choices);return m;}
    private String styleName(){return HudLayout.style(selected).label();}
    private void webAction(String id,String value){nudgeKey=-1;if(id.equals("undo")||id.equals("redo")){restoreEdit(id.equals("redo"));return;}if(id.startsWith("widget:")){select(HudLayout.Widget.values()[Math.clamp(Integer.parseInt(id.substring(7)),0,HudLayout.Widget.values().length-1)]);return;}if(id.startsWith("align:")){align(Math.clamp(Integer.parseInt(id.substring(6)),0,5));return;}var editBefore=HudEditHistory.capture();switch(id){
            case "widgets" -> toggleTray(Tray.WIDGETS);
            case "adjust" -> toggleTray(Tray.ADJUST);
            case "alignment" -> toggleTray(Tray.ALIGN);
            case "examples" -> showExamples=!showExamples;
            case "dock" -> dockTop=!dockTop;
            case "rows-up" -> HudLayout.settings.dropRows=Math.min(16,HudLayout.settings.dropRows+1);
            case "rows-down" -> HudLayout.settings.dropRows=Math.max(3,HudLayout.settings.dropRows-1);
            case "arrange"->{previousPlacement.clear();for(var widget:HudLayout.Widget.values()){var p=HudLayout.panel(widget);previousPlacement.put(widget,new Position(p.positioned,p.x,p.y));p.positioned=false;}dragging=false;resizing=false;}case "undo-placement"->{for(var entry:previousPlacement.entrySet()){var p=HudLayout.panel(entry.getKey());var saved=entry.getValue();p.positioned=saved.positioned();p.x=saved.x();p.y=saved.y();}previousPlacement.clear();}case "back"->minecraft.gui.setScreen(parent);case "modules"->{openModules();return;}case "wardrobe"->{openWardrobe();return;}case "preferences"->{minecraft.gui.setScreen(new kiru.swing.ui.CompanionSettingsScreen(this));return;}case "hide"->toggleControls();case "visible"->{panel().visible=!panel().visible;if(panel().visible)newlyShown.add(selected);else newlyShown.remove(selected);}case "scale"->resize(Double.parseDouble(value)/100,false);case "opacity"->{var before=HudEditHistory.capture();panel().opacity=Math.clamp(Double.parseDouble(value)/100,0,1);rememberRange("opacity",before);}case "reset"->HudLayout.reset(selected);case "snap"->HudLayout.settings.snapping=!HudLayout.settings.snapping;case "guides"->HudLayout.settings.alignmentGuides=!HudLayout.settings.alignmentGuides;case "style"->{var choices=kiru.swing.ui.SurfaceStyle.choices();panel().style=choices.get((choices.indexOf(HudLayout.style(selected))+1)%choices.size());}}if(java.util.Set.of("visible","style","reset","arrange","undo-placement","rows-up","rows-down").contains(id))history.remember(editBefore,HudEditHistory.capture());HudLayout.save();if(!kiru.swing.web.WebUi.active(this))rebuildWidgets();}
    private net.minecraft.client.input.MouseButtonEvent webEvent(double x,double y,int button){int mods=kiru.swing.compat.NativeInput.keyDown(minecraft.getWindow(),com.mojang.blaze3d.platform.InputConstants.KEY_LALT)||kiru.swing.compat.NativeInput.keyDown(minecraft.getWindow(),com.mojang.blaze3d.platform.InputConstants.KEY_RALT)?com.mojang.blaze3d.platform.InputConstants.MOD_ALT:0;return new net.minecraft.client.input.MouseButtonEvent(x,y,new net.minecraft.client.input.MouseButtonInfo(button<0?com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT:button,mods));}
    @Override public boolean webMouse(int type,double x,double y,int button){
        if(button==InputConstants.MOUSE_BUTTON_LEFT&&consumeGestureRelease){
            if(type==2){consumeGestureRelease=false;return true;}
            if(type==1)consumeGestureRelease=false;
        }
        if(!canvasOnly()&&kiru.swing.web.WebUi.controlContains(this,x,y))return false;
        boolean old=controlsHidden;
        controlsHidden=true;
        try{
            boolean handled=kiru.swing.web.WebUi.nativeInput(()->{
                var e=webEvent(x,y,button);
                if(type==1)return mouseClicked(e,false);
                if(type==2)return mouseReleased(e);
                return type==0&&canvasOnly()&&mouseDragged(e,0,0);
            });
            if(handled&&type==1&&button==InputConstants.MOUSE_BUTTON_LEFT){kiru.swing.web.WebUi.blurControl(this);setDragging(true);}
            if(type==2)setDragging(false);
            return handled;
        }finally{controlsHidden=old;}
    }
    @Override public boolean webWheel(double x,double y,double dx,double dy){if(kiru.swing.web.WebUi.controlContains(this,x,y))return false;boolean old=controlsHidden;controlsHidden=true;try{return kiru.swing.web.WebUi.nativeInput(()->mouseScrolled(x,y,dx,dy));}finally{controlsHidden=old;}}
    @Override public boolean webKey(net.minecraft.client.input.KeyEvent event,boolean down){
        int key=event.key();
        if(!down){
            if(key==cancelKey){cancelKey=-1;return true;}
            if(nudgeKey>=0&&nudgeKey==key){nudgeKey=-1;return true;}
            return false;
        }
        boolean arrow=key>=InputConstants.KEY_RIGHT&&key<=InputConstants.KEY_UP;
        if(arrow&&kiru.swing.web.WebUi.rangeFocused(this))return false;
        boolean undo=event.hasControlDown()&&(key==InputConstants.KEY_Z||key==InputConstants.KEY_Y);
        boolean shortcut=playMenu&&kiru.swing.modules.ModuleHub.hubKey(event)||key==InputConstants.KEY_H||key==InputConstants.KEY_A;
        return (canvasOnly()||key==cancelKey||arrow||undo||shortcut)&&kiru.swing.web.WebUi.nativeInput(()->keyPressed(event));
    }
}
