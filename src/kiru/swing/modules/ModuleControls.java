package kiru.swing.modules;

import kiru.swing.hud.HudLayout;
import kiru.swing.hud.PlayUiSettings;
import net.minecraft.client.Minecraft;


public final class ModuleControls {
    public static boolean enabled(String id){if(id.startsWith("java:")){var module=kiru.swing.addons.JavaAddons.module(id);return module!=null&&module.active();}if(id.startsWith("addon:")){var module=kiru.swing.addons.AddonManager.module(id);return kiru.swing.addons.AddonManager.allowed()&&module!=null&&module.active();}return RemoteModules.allowed(id)&&switch(id){
        case "session"->HudLayout.settings.session.visible;case "objectives"->HudLayout.settings.objectives.visible&&kiru.swing.MineriteCompanion.objectivesEnabled();
        case "crafting"->HudLayout.settings.craft.visible;case "alerts"->kiru.swing.alerts.OreAlerts.enabled();
        case "counters"->HudLayout.settings.serverCounters;case "fps"->HudLayout.settings.fps.visible;case "coordinates"->HudLayout.settings.coordinates.visible;case "inventory"->HudLayout.settings.inventory.visible;
        case "studio"->ModuleSettings.data.appearance.enabled;case "textures"->kiru.swing.appearance.OreAppearances.enabled();case "cosmetics"->CosmeticsBridge.accessories();
        case "rarity"->ModuleSettings.data.rarityOutlines;case "overlay"->BlockOverlay.settings().enabled;case "chat"->ModuleSettings.data.chatStyle.enabled;
        case "nameplates"->PlayUiSettings.get().nameplates.enabled;case "playerstatus"->PlayUiSettings.get().status.enabled;case "inventoryStyle"->PlayUiSettings.get().inventory;case "zoom"->SmoothZoom.settings().enabled;case "crosshair"->PlayUiSettings.get().crosshair.enabled;case "hotbar"->PlayUiSettings.get().hotbar;case "tab"->PlayUiSettings.get().tab;
        case "servermenus"->kiru.swing.menus.ServerMenus.settings().enabled;case "frontmenus"->kiru.swing.front.FrontSettings.get().enabled;
        case "wheel"->ModuleSettings.data.commandWheel;case "angles"->ModuleSettings.data.viewAnglesEnabled;case "auto"->ModuleSettings.data.autoMiningEnabled;default->false;
    };}
    public static void toggle(String id){
        if(id.startsWith("java:")){var module=kiru.swing.addons.JavaAddons.module(id);if(module!=null)module.enabled(!module.enabled());return;}
        if(id.startsWith("addon:")){var module=kiru.swing.addons.AddonManager.module(id);if(module!=null)module.enabled(!module.enabled);return;}
        if(!RemoteModules.allowed(id))return;
        boolean next=!enabled(id);
        switch(id){
            case "session"->{HudLayout.settings.session.visible=next;HudLayout.save();}
            case "objectives"->{HudLayout.settings.objectives.visible=next;kiru.swing.MineriteCompanion.setObjectivesEnabled(next);HudLayout.save();}
            case "crafting"->{HudLayout.settings.craft.visible=next;HudLayout.save();}
            case "alerts"->kiru.swing.alerts.OreAlerts.toggleEnabled();
            case "counters"->{HudLayout.settings.serverCounters=next;HudLayout.save();}
            case "fps"->{HudLayout.settings.fps.visible=next;HudLayout.save();}
            case "coordinates"->{HudLayout.settings.coordinates.visible=next;HudLayout.save();}
            case "inventory"->{HudLayout.settings.inventory.visible=next;HudLayout.save();}
            case "studio"->{ModuleSettings.data.appearance.enabled=next;ModuleSettings.save();}
            case "textures"->kiru.swing.appearance.OreAppearances.toggleEnabled();
            case "cosmetics"->CosmeticsBridge.toggleAccessories();
            case "rarity"->{ModuleSettings.data.rarityOutlines=next;ModuleSettings.save();}
            case "overlay"->{BlockOverlay.settings().enabled=next;ModuleSettings.save();}
            case "chat"->{ModuleSettings.data.chatStyle.enabled=next;ModuleSettings.save();}
            case "nameplates"->{PlayUiSettings.get().nameplates.enabled=next;PlayUiSettings.save();}
            case "playerstatus"->{PlayUiSettings.get().status.enabled=next;PlayUiSettings.save();}
            case "inventoryStyle"->{PlayUiSettings.get().inventory=next;PlayUiSettings.save();}
            case "zoom"->{SmoothZoom.settings().enabled=next;ModuleSettings.save();}
            case "crosshair"->{PlayUiSettings.get().crosshair.enabled=next;PlayUiSettings.save();}
            case "hotbar"->{PlayUiSettings.get().hotbar=next;PlayUiSettings.save();}
            case "tab"->{PlayUiSettings.get().tab=next;PlayUiSettings.save();}
            case "servermenus"->{kiru.swing.menus.ServerMenus.settings().enabled=next;ModuleSettings.save();}
            case "frontmenus"->{kiru.swing.front.FrontSettings.get().enabled=next;ModuleSettings.save();}
            case "wheel"->{ModuleSettings.data.commandWheel=next;ModuleSettings.save();}
            case "angles"->{ModuleSettings.data.viewAnglesEnabled=next;ModuleSettings.save();}
            case "auto"->{ModuleSettings.data.autoMiningEnabled=next;if(!next)AutoMining.stop();ModuleSettings.save();}
            default->{}
        }
    }
    public static void open(String id){
        if(id.startsWith("java:")){var module=kiru.swing.addons.JavaAddons.module(id);if(module!=null)kiru.swing.addons.JavaAddonScreen.open(Minecraft.getInstance().gui.screen(),module.owner.id);return;}
        if(!RemoteModules.allowed(id))return;
        var mc=Minecraft.getInstance();
        net.minecraft.client.gui.screens.Screen screen=switch(id){
            case "session"->new kiru.swing.stats.StatsScreen();case "objectives"->new kiru.swing.ui.HudPanelSettingsScreen(HudLayout.Widget.OBJECTIVES,new HubScreen());
            case "crafting"->new kiru.swing.craft.CraftScreen();case "alerts"->new kiru.swing.alerts.OreAlertsScreen();case "counters"->new kiru.swing.hud.ServerCountersScreen();
            case "fps"->new kiru.swing.hud.UtilitySettingsScreen(HudLayout.Widget.FPS);case "coordinates"->new kiru.swing.hud.UtilitySettingsScreen(HudLayout.Widget.COORDINATES);case "inventory"->new kiru.swing.hud.UtilitySettingsScreen(HudLayout.Widget.INVENTORY);
            case "studio"->new AppearanceScreen();case "textures"->new kiru.swing.appearance.OreAppearanceScreen();case "cosmetics"->new CosmeticsScreen();case "rarity"->new RarityScreen();case "overlay"->new BlockOverlayScreen();case "chat"->new kiru.swing.hud.ChatStyleScreen();
            case "nameplates"->new kiru.swing.hud.NameplateScreen();case "playerstatus"->new kiru.swing.hud.PlayerStatusScreen();case "inventoryStyle"->new kiru.swing.hud.InventoryStyleScreen();case "zoom"->new ZoomScreen();case "crosshair"->new kiru.swing.hud.CrosshairScreen();case "hotbar"->new kiru.swing.hud.PlayUiScreen(false);case "tab"->new kiru.swing.hud.PlayUiScreen(true);
            case "servermenus"->new kiru.swing.menus.ServerMenuSettingsScreen();case "frontmenus"->new kiru.swing.front.FrontSettingsScreen();case "wheel"->new WheelSettingsScreen();case "angles"->new LookAnglesScreen();case "auto"->new AutoMiningScreen();default->new HubScreen();
        };
        mc.gui.setScreen(screen);
    }
    private ModuleControls(){}
}
