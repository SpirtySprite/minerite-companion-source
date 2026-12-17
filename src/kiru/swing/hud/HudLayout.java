package kiru.swing.hud;

import com.google.gson.GsonBuilder;
import java.nio.file.Files;
import java.util.LinkedHashMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

public final class HudLayout {
    public static boolean gameplay(net.minecraft.client.gui.screens.Screen screen) {
        return screen==null || screen instanceof net.minecraft.client.gui.screens.ChatScreen;
    }

    public enum Widget { SESSION, OBJECTIVES, ALERTS, FPS, COORDINATES, INVENTORY, CRAFT, BALANCE, GEMS, PRESTIGE, STATUS, BPS, STAFF, CRATE_LOOT }
    public static final Map<Widget, PanelLayout.Bounds> bounds = new LinkedHashMap<>();
    public static Settings settings = new Settings();
    private static final Map<Widget,kiru.swing.ui.HudSizeMotion> motion=new java.util.EnumMap<>(Widget.class);
    private static final Map<Widget,kiru.swing.ui.HudSizeMotion.Size> sizes=new java.util.EnumMap<>(Widget.class);
    // A module may be enabled but have no content in the current world (e.g. server balances).
    private static final java.util.EnumSet<Widget> lastLiveWidgets=java.util.EnumSet.noneOf(Widget.class);
    static boolean wasLive(Widget widget){return lastLiveWidgets.contains(widget);}
    static boolean previewWidget(Widget widget){
        return !(Minecraft.getInstance().gui.screen() instanceof HudEditor editor)||editor.includes(widget);
    }
    private static boolean editing;private static Object lastLevel;
    private static Widget drawing;
    public static kiru.swing.ui.SurfaceStyle style(Widget widget){var local=panel(widget).style;var global=settings.style==null||settings.style==kiru.swing.ui.SurfaceStyle.INHERIT?kiru.swing.ui.SurfaceStyle.SOLID:settings.style;return local==null||local==kiru.swing.ui.SurfaceStyle.INHERIT?global:local;}
    public static boolean textOnly(){return drawing!=null&&style(drawing).minimal();}
    public static boolean decorations(Widget widget){return !style(widget).minimal();}
    private static KeyMapping editor;
    private static final java.nio.file.Path FILE = FabricLoader.getInstance().getConfigDir().resolve("kiru-hud-layout.json");
    private static final com.google.gson.Gson GSON=new GsonBuilder().setPrettyPrinting().create();
    private static final kiru.swing.modules.SettingsWriter writer=new kiru.swing.modules.SettingsWriter(FILE,failure->System.getLogger("KiruHud").log(System.Logger.Level.WARNING,"Could not save HUD layout",failure));

    public static void initialize() {
        editor = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.vector.hud_editor", com.mojang.blaze3d.platform.InputConstants.KEY_F10,
                KeyMapping.Category.register(Identifier.fromNamespaceAndPath("vector", "hud"))));
        try {
            if (Files.exists(FILE)) {
                var loaded = new GsonBuilder().create().fromJson(Files.readString(FILE), Settings.class);
                if (loaded != null) {
                    if (loaded.session == null) { loaded.session = new Settings().session; }
                    if (loaded.objectives == null) { loaded.objectives = new PanelLayout(); }
                    if (loaded.alerts == null) { loaded.alerts = new PanelLayout(); }
                    if(loaded.balance==null)loaded.balance=new PanelLayout();
                    if(loaded.gems==null)loaded.gems=new PanelLayout();
                    if(loaded.statusPanel==null)loaded.statusPanel=new PanelLayout();
                    if(loaded.prestige==null)loaded.prestige=new PanelLayout();
                    if(loaded.craft==null)loaded.craft=new PanelLayout();
                    if(loaded.bps==null)loaded.bps=new PanelLayout();
                    if(loaded.crateLoot==null)loaded.crateLoot=new PanelLayout();
                    if(loaded.staff==null)loaded.staff=new PanelLayout();
                    loaded.staffInterval=Math.clamp(loaded.staffInterval,30,120);
                    if(loaded.fps==null)loaded.fps=new PanelLayout();
                    if(loaded.coordinates==null)loaded.coordinates=new PanelLayout();
                    if(loaded.inventory==null)loaded.inventory=new PanelLayout();
                    for (var panel : java.util.List.of(loaded.bps, loaded.staff, loaded.crateLoot, loaded.session, loaded.objectives, loaded.alerts, loaded.fps, loaded.coordinates, loaded.inventory, loaded.craft, loaded.balance, loaded.gems, loaded.prestige)) {
                        panel.opacity=Math.clamp(Double.isFinite(panel.opacity)?panel.opacity:1,0,1);
                        panel.scale = Math.clamp(Double.isFinite(panel.scale) ? panel.scale : 1, .4, 2.5);
                        panel.x = Math.clamp(Double.isFinite(panel.x) ? panel.x : 0, 0, 1);
                        panel.y = Math.clamp(Double.isFinite(panel.y) ? panel.y : 0, 0, 1);
                    }
                    loaded.dropRows = Math.clamp(loaded.dropRows, 3, 16);
                    settings = loaded;
                }
            }
        } catch (Exception failure) { System.getLogger("KiruHud").log(System.Logger.Level.WARNING, "Could not read HUD layout", failure); }
    }

    public static void tick() {
        var mc = Minecraft.getInstance();
        while (editor != null && editor.consumeClick()) { if (mc.player != null && mc.gui.screen() == null) { mc.gui.setScreen(new HudEditor()); } }
    }

    public static PanelLayout panel(Widget widget) {
        return switch (widget) { case SESSION -> settings.session; case OBJECTIVES -> settings.objectives; case ALERTS -> settings.alerts; case BPS -> settings.bps; case CRATE_LOOT -> settings.crateLoot; case STAFF -> settings.staff; case FPS -> settings.fps; case COORDINATES -> settings.coordinates; case INVENTORY -> settings.inventory; case CRAFT -> settings.craft; case BALANCE -> settings.balance; case GEMS -> settings.gems; case PRESTIGE -> settings.prestige; case STATUS -> settings.statusPanel; };
    }

    public static boolean sizeSettled(Widget widget,int width,int height) {
        var current=sizes.get(widget);
        return current!=null&&current.width()==width&&current.height()==height;
    }

    public static PanelLayout.Bounds place(Widget widget, GuiGraphicsExtractor graphics, int width, int height, int autoX, int autoY) {
        var panel=editing?panel(widget):kiru.swing.addons.JavaAddons.hudPanel(widget,panel(widget));
        var o=kiru.swing.ui.UiOptions.current;
        double multiplier=kiru.swing.ui.UiScaling.hud(Minecraft.getInstance().getWindow().getWidth(),graphics.guiWidth(),o);
        if(kiru.swing.web.WebHud.collecting())return panel.bounds(graphics.guiWidth(),graphics.guiHeight(),width,height,autoX,autoY,multiplier);
        int targetWidth=width,targetHeight=height;
        var size=motion.computeIfAbsent(widget,key->new kiru.swing.ui.HudSizeMotion(targetWidth,targetHeight)).size(width,height,System.nanoTime(),o.animations&&o.hudResize&&!editing);
        sizes.put(widget,size);
        if((width!=size.width()||height!=size.height())&&!panel.positioned){
            var desired=panel.bounds(graphics.guiWidth(),graphics.guiHeight(),width,height,autoX,autoY,multiplier);
            var intermediate=panel.bounds(graphics.guiWidth(),graphics.guiHeight(),size.width(),size.height(),autoX,autoY,multiplier);
            if(autoX>graphics.guiWidth()/2)autoX+=desired.width()-intermediate.width();
            if(autoY>graphics.guiHeight()/2)autoY+=desired.height()-intermediate.height();
        }
        var result = panel.bounds(graphics.guiWidth(), graphics.guiHeight(), size.width(), size.height(), autoX, autoY,multiplier);
        if(nativePass && !panel.positioned && widget==Widget.STATUS){
            int y = Math.clamp(PlayerStatusHud.bottom(graphics) - result.height(), 0, graphics.guiHeight() - result.height());
            var anchor = new PanelLayout.Bounds(result.x(), y, result.width(), result.height(), result.scale());
            result = HudPacking.placeStatus(anchor, new java.util.ArrayList<>(bounds.values()), graphics.guiWidth(),
                    graphics.guiHeight(), (float)(PanelLayout.MIN_SCALE * multiplier));
        }else if(nativePass && !panel.positioned){
            var occupied=HudPacking.playArea(graphics.guiWidth(),graphics.guiHeight());
            occupied.addAll(bounds.values());
            result=HudPacking.avoid(result,occupied,graphics.guiWidth(),graphics.guiHeight());
        }
        bounds.put(widget, result);
        return result;
    }

    public static void background(GuiGraphicsExtractor g,Widget widget,int width,int height){background(g,widget,width,height,1);}
    public static void background(GuiGraphicsExtractor g,Widget widget,int width,int height,float fade){
        var size=sizes.get(widget);if(size!=null){width=size.width();height=size.height();}
        g.enableScissor(0,0,width,height);
        drawing=widget;
        var settings=panel(widget);if(!settings.background)return;
        if(style(widget)==kiru.swing.ui.SurfaceStyle.SOLID){
            var ui=kiru.swing.ui.UiOptions.current;
            int plate=ui.theme==kiru.swing.ui.UiOptions.Theme.VECTOR?kiru.swing.ui.ClientSkin.LIBRARY_TILE:ui.tint(kiru.swing.ui.ClientSkin.PANEL);
            int fill=UiTheme.alpha(plate,(float)settings.opacity*fade*.92f);
            boolean compactReadout=widget==Widget.FPS||widget==Widget.BPS||widget==Widget.BALANCE||widget==Widget.GEMS||widget==Widget.PRESTIGE;
            int radius=settings.rounded?(compactReadout?Math.min(14,height/2):7):0;
            if(settings.border){
                int edge=UiTheme.alpha(ui.highContrast?ui.muted():ui.line(),(float)settings.opacity*fade);
                UiTheme.roundedRaw(g,0,0,width,height,edge,radius);
                UiTheme.roundedRaw(g,1,1,width-2,height-2,fill,Math.max(0,radius-1));
            }else UiTheme.roundedRaw(g,0,0,width,height,fill,radius);
        }
        else kiru.swing.ui.SurfacePainter.draw(g,0,0,width,height,style(widget),kiru.swing.ui.ModuleIdentity.color(kiru.swing.ui.ModuleIdentity.widgetId(widget)),0,false,(float)settings.opacity*fade,kiru.swing.ui.UiOptions.current,settings.border,settings.rounded);
    }
    public static void end(GuiGraphicsExtractor g){drawing=null;g.disableScissor();}
    public static void draw(GuiGraphicsExtractor graphics, boolean preview) {
        bounds.clear();
        var mc=Minecraft.getInstance();
        editing=preview;if(lastLevel!=mc.level){lastLevel=mc.level;motion.clear();sizes.clear();lastLiveWidgets.clear();}
        if(!preview&&kiru.swing.modules.RemoteModules.allowed("tab")&&PlayUiSettings.get().tab&&mc.gui.screen()==null&&mc.options.keyPlayerList.isDown()){
            kiru.swing.web.WebHud.invalidate();
            return;
        }
        if(!kiru.swing.web.WebHud.draw(graphics,preview,()->drawNative(graphics,preview)))drawNative(graphics,preview);
        if(!preview&&mc.player!=null&&HudLayout.gameplay(mc.gui.screen())&&!mc.gui.hud.isHidden()){
            kiru.swing.modules.ChunkAtlas.hud(graphics);
            if(settings.session.visible && kiru.swing.modules.RemoteModules.allowed("session"))SessionHud.drawGain(graphics);
            lastLiveWidgets.clear();lastLiveWidgets.addAll(bounds.keySet());
        }
    }
    private static boolean nativePass;
    private static void drawNative(GuiGraphicsExtractor graphics,boolean preview){
        nativePass=!kiru.swing.web.WebHud.collecting();
        try { drawPanels(graphics,preview); }
        finally { nativePass=false; }
    }
    private static void drawPanels(GuiGraphicsExtractor graphics,boolean preview){
        if(settings.pvpOverlay && !preview){
            UtilityHud.draw(graphics,false);
            return;
        }
        if((!preview||previewWidget(Widget.OBJECTIVES))&&kiru.swing.modules.RemoteModules.allowed("objectives"))kiru.swing.ObjectivesPanel.draw(graphics, preview);
        if((!preview||previewWidget(Widget.SESSION))&&kiru.swing.modules.RemoteModules.allowed("session"))SessionHud.draw(graphics, preview);
        if(kiru.swing.modules.RemoteModules.allowed("counters"))ServerCounters.draw(graphics, preview);
        if(!preview||previewWidget(Widget.ALERTS))kiru.swing.alerts.OreAlerts.render(graphics, preview);
        UtilityHud.draw(graphics, preview);
        if(!preview||previewWidget(Widget.STATUS))PlayerStatusHud.draw(graphics,preview);
        if(kiru.swing.modules.RemoteModules.allowed("crates"))CrateLootHud.draw(graphics,preview);
        if((!preview||previewWidget(Widget.CRAFT))&&kiru.swing.modules.RemoteModules.allowed("crafting"))kiru.swing.craft.CraftHud.draw(graphics,preview);
    }

    public static void reset(Widget widget) {
        var defaults = new Settings();
        switch (widget) { case SESSION -> settings.session = defaults.session; case OBJECTIVES -> settings.objectives = defaults.objectives; case ALERTS -> settings.alerts = defaults.alerts; case BPS -> settings.bps=defaults.bps; case CRATE_LOOT -> settings.crateLoot=defaults.crateLoot; case STAFF -> settings.staff=defaults.staff; case FPS -> settings.fps=defaults.fps; case COORDINATES -> settings.coordinates=defaults.coordinates; case INVENTORY -> settings.inventory=defaults.inventory; case CRAFT -> settings.craft=defaults.craft; case BALANCE -> settings.balance=defaults.balance; case GEMS -> settings.gems=defaults.gems; case PRESTIGE -> settings.prestige=defaults.prestige; case STATUS -> settings.statusPanel=defaults.statusPanel; }
    }

    public static void save() {
        writer.submit(GSON.toJson(settings));
    }
    public static void flush(){writer.flush();}

    public static final class Settings {
        public kiru.swing.ui.SurfaceStyle style=kiru.swing.ui.SurfaceStyle.SOLID;
        public boolean pvpOverlay;
        public boolean snapping=true,alignmentGuides=true;
        public PanelLayout session = new PanelLayout();
        public PanelLayout objectives = new PanelLayout();
        public PanelLayout alerts = new PanelLayout();
        public PanelLayout fps = new PanelLayout();
        public PanelLayout bps = new PanelLayout();
        public PanelLayout crateLoot = new PanelLayout();
        public PanelLayout staff = new PanelLayout();
        public boolean staffSuggestions = true;
        public int staffInterval = 30;
        public PanelLayout coordinates = new PanelLayout();
        public PanelLayout inventory = new PanelLayout();
        public PanelLayout craft = new PanelLayout();
        public PanelLayout balance = new PanelLayout();
        public PanelLayout gems = new PanelLayout();
        public PanelLayout prestige = new PanelLayout();
        public PanelLayout statusPanel = new PanelLayout();
        public boolean serverCounters = true;
        public boolean coordinateDecimals;
        public boolean coordinateAngles = true;
        public boolean coordinateFacing = true;
        public boolean inventoryHotbar;
        public int dropRows = 4;
        public boolean showHourlyIncome = true;
        public Settings() { session.scale = .85; }
    }
}
