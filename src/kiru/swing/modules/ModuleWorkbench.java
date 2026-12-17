package kiru.swing.modules;

import kiru.swing.hud.HudLayout;
import kiru.swing.hud.SettingsScreen;
import kiru.swing.ui.HudPanelSettingsScreen;
import kiru.swing.ui.InterfaceTheme;
import kiru.swing.ui.ModuleOptionsScreen;
import kiru.swing.ui.UiOptions;
import kiru.swing.web.WebUi;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** One instance owns a module's original controls, appearance and HUD views and their return destination. */
public final class ModuleWorkbench {
    private final String id;
    private final Screen catalogue;
    private SettingsScreen options;

    private ModuleWorkbench(String id, Screen catalogue) {
        this.id = id;
        this.catalogue = catalogue;
    }

    public static void open(String id, Screen catalogue) {open(id,catalogue,"options");}
    public static void open(String id, Screen catalogue,String view) {
        if (!RemoteModules.allowed(id)) return;
        if (view.equals("options") && WebUi.enabled()) {
            if (id.equals("studio")) {
                Minecraft.getInstance().gui.setScreen(new AppearanceScreen(catalogue));
                return;
            }
        }
        var scope = new ModuleWorkbench(id, catalogue);
        var primary = switch (id) {
            case "session", "crafting", "alerts", "textures" -> new ModuleOptionsScreen(id, catalogue, ModuleOptionsScreen.Page.TOOL);
            case "studio" -> new PickaxeSettingsScreen(0);
            default -> ModuleControls.editor(id, catalogue);
        };
        if (primary instanceof SettingsScreen settings) {
            scope.options = settings;
            settings.attachWorkbench(scope,"options");
            if(view.equals("appearance"))scope.action("module:appearance","options");
            else if(view.equals("hud")&&scope.hasHud())scope.action("module:hud","options");
            else scope.show(settings,"options");
        }
    }

    public String id(){return id;}
    public String label() {
        var alias = UiOptions.current.module(id).alias;
        return alias.isBlank() ? ModuleCatalog.name(id) : alias;
    }

    public boolean allowed() { return RemoteModules.allowed(id) && (!(id.startsWith("addon:") || id.startsWith("java:")) || RemoteModules.allowed("addons")); }
    public boolean enabled() { return ModuleControls.enabled(id); }
    public boolean favourite() { return UiOptions.current.module(id).favourite; }
    public boolean hasHud() { return !ModuleCatalog.widgets(id).isEmpty(); }
    public Screen back(String view) { return view.equals("options") ? catalogue : options; }

    public com.google.gson.JsonObject model(String view) {
        var model=WebUi.object("id", id, "label", label(), "category", ModuleCatalog.category(id), "view", view,
            "enabled", enabled(), "favourite", favourite(), "allowed", allowed(), "hasHud", hasHud(),
            "canCustomize", true, "options", true);
        if (catalogue instanceof HubScreen hub) model.addProperty("description", hub.descriptionFor(id));
        var siblings=new com.google.gson.JsonArray();
        if(catalogue instanceof HubScreen hub)for(String mod:hub.editorIds()){
            var pref=UiOptions.current.modules.get(mod);
            String name=pref!=null&&!pref.alias.isBlank()?pref.alias:ModuleCatalog.name(mod);
            siblings.add(WebUi.object("id",mod,"label",name));
        }
        model.addProperty("returnLabel",catalogue instanceof kiru.swing.hud.HudEditor?"HUD":catalogue instanceof HubScreen?"Mods":"Retour");
        model.add("siblings",siblings);
        return model;
    }

    public void action(String command, String currentView) {
        var mc = Minecraft.getInstance();
        if (command.equals("module:catalog")) { mc.gui.setScreen(catalogue); return; }
        if(command.startsWith("module:sibling:") && catalogue instanceof HubScreen hub){
            String next=command.substring("module:sibling:".length());
            if(!next.equals(id)&&hub.editorIds().contains(next))open(next,catalogue);
            return;
        }
        if (!allowed()) return;
        switch (command) {
            case "module:toggle" -> ModuleControls.toggle(id);
            case "module:favourite" -> {
                var prefs = UiOptions.current.module(id);
                prefs.favourite = !prefs.favourite;
                InterfaceTheme.save();
            }
            case "module:options" -> { if (!currentView.equals("options")) show(options, "options"); }
            case "module:appearance" -> {
                if (!currentView.equals("appearance")) show(new ModuleOptionsScreen(id, options, ModuleOptionsScreen.Page.APPEARANCE), "appearance");
            }
            case "module:hud" -> {
                var widgets = ModuleCatalog.widgets(id);
                if (widgets.isEmpty() || currentView.equals("hud")) return;
                SettingsScreen target = widgets.size() == 1
                    ? new HudPanelSettingsScreen(widgets.getFirst(), options)
                    : new ModuleOptionsScreen(id, options, ModuleOptionsScreen.Page.PANELS);
                show(target, "hud");
            }
        }
    }

    private void show(SettingsScreen screen, String view) {
        screen.attachWorkbench(this, view);
        Minecraft.getInstance().gui.setScreen(screen);
    }
}
