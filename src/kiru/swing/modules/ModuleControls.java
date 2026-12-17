package kiru.swing.modules;

import kiru.swing.hud.HudLayout;
import kiru.swing.hud.PlayUiSettings;
import net.minecraft.client.Minecraft;


public final class ModuleControls {
    public static boolean enabled(String id){if(id.startsWith("java:")){var module=kiru.swing.addons.JavaAddons.module(id);return module!=null&&module.active();}if(id.startsWith("addon:")){var module=kiru.swing.addons.AddonManager.module(id);return kiru.swing.addons.AddonManager.allowed()&&module!=null&&module.active();}return RemoteModules.allowed(id)&&switch(id){
        case "noel"->NoelCalendar.enabled();case "session"->HudLayout.settings.session.visible;case "objectives"->HudLayout.settings.objectives.visible&&kiru.swing.MineriteCompanion.objectivesEnabled();
        case "crafting"->HudLayout.settings.craft.visible;case "alerts"->kiru.swing.alerts.OreAlerts.enabled();
        case "staff"->HudLayout.settings.staff.visible;
        case "perspective"->Perspective.settings().enabled;
        case "motionblur"->ModuleSettings.data.motionBlur.enabled;
        case "textrules"->ModuleSettings.data.textRules.enabled;
        case "quiettnt"->QuietTnt.enabled();
            case "atlas"->ChunkAtlas.visible();
            case "borders"->ChunkAtlas.lines();
            case "petstudio"->PetStudio.enabled();
            case "crates"->CrateAura.active();
        case "bps"->HudLayout.settings.bps.visible;case "counters"->HudLayout.settings.serverCounters;case "fps"->HudLayout.settings.fps.visible;case "coordinates"->HudLayout.settings.coordinates.visible;case "inventory"->HudLayout.settings.inventory.visible;
        case "studio"->ModuleSettings.data.appearance.enabled;case "textures"->kiru.swing.appearance.OreAppearances.enabled();
        case "rarity"->ModuleSettings.data.rarityOutlines;case "overlay"->BlockOverlay.settings().enabled;case "chat"->ModuleSettings.data.chatStyle.enabled;
        case "nameplates"->PlayUiSettings.get().nameplates.enabled;case "playerstatus"->PlayUiSettings.get().status.enabled;case "inventoryStyle"->PlayUiSettings.get().inventory;case "zoom"->SmoothZoom.settings().enabled;case "crosshair"->PlayUiSettings.get().crosshair.enabled;case "hotbar"->PlayUiSettings.get().hotbar;case "tab"->PlayUiSettings.get().tab;
        case "servermenus"->kiru.swing.menus.ServerMenus.settings().enabled;case "frontmenus"->kiru.swing.front.FrontSettings.get().enabled;
        case "wheel"->ModuleSettings.data.commandWheel;case "autotnt"->AutoTnt.active();case "oresweep"->OreSweep.active();case "auto"->AutoMining.active();case "cameralock"->CameraLock.settings().enabled;default->false;
    };}
    public static void toggle(String id){
        if(id.startsWith("java:")){var module=kiru.swing.addons.JavaAddons.module(id);if(module!=null)module.enabled(!module.enabled());return;}
        if(id.startsWith("addon:")){var module=kiru.swing.addons.AddonManager.module(id);if(module!=null)module.enabled(!module.enabled);return;}
        if(!RemoteModules.allowed(id))return;
        boolean next=!enabled(id);
        switch(id){
            case "noel"->NoelCalendar.enabled(next);
            case "session"->{HudLayout.settings.session.visible=next;HudLayout.save();}
            case "objectives"->{HudLayout.settings.objectives.visible=next;kiru.swing.MineriteCompanion.setObjectivesEnabled(next);HudLayout.save();}
            case "crafting"->{HudLayout.settings.craft.visible=next;HudLayout.save();}
            case "alerts"->kiru.swing.alerts.OreAlerts.toggleEnabled();
            case "counters"->{HudLayout.settings.serverCounters=next;HudLayout.save();}
            case "staff"->{HudLayout.settings.staff.visible=next;HudLayout.save();}
            case "bps"->{HudLayout.settings.bps.visible=next;HudLayout.save();}
            case "fps"->{HudLayout.settings.fps.visible=next;HudLayout.save();}
            case "coordinates"->{HudLayout.settings.coordinates.visible=next;HudLayout.save();}
            case "inventory"->{HudLayout.settings.inventory.visible=next;HudLayout.save();}
            case "studio"->{ModuleSettings.data.appearance.enabled=next;ModuleSettings.save();}
            case "textures"->kiru.swing.appearance.OreAppearances.toggleEnabled();
            case "rarity"->{ModuleSettings.data.rarityOutlines=next;ModuleSettings.save();}
            case "overlay"->{BlockOverlay.settings().enabled=next;ModuleSettings.save();}
            case "chat"->{ModuleSettings.data.chatStyle.enabled=next;ModuleSettings.save();}
            case "nameplates"->{PlayUiSettings.get().nameplates.enabled=next;PlayUiSettings.save();}
            case "playerstatus"->{PlayUiSettings.get().status.enabled=next;PlayUiSettings.save();}
            case "inventoryStyle"->{PlayUiSettings.get().inventory=next;PlayUiSettings.save();}
            case "zoom"->{SmoothZoom.settings().enabled=next;ModuleSettings.save();}
            case "perspective"->Perspective.enabled(next);
            case "motionblur"->{ModuleSettings.data.motionBlur.enabled=next;ModuleSettings.save();}
            case "textrules"->{ModuleSettings.data.textRules.enabled=next;TextRulesScreen.persist();}
            case "crosshair"->{PlayUiSettings.get().crosshair.enabled=next;PlayUiSettings.save();}
            case "hotbar"->{PlayUiSettings.get().hotbar=next;PlayUiSettings.save();}
            case "tab"->{PlayUiSettings.get().tab=next;PlayUiSettings.save();}
            case "servermenus"->{kiru.swing.menus.ServerMenus.settings().enabled=next;ModuleSettings.save();}
            case "frontmenus"->{kiru.swing.front.FrontSettings.get().enabled=next;ModuleSettings.save();}
            case "wheel"->{ModuleSettings.data.commandWheel=next;ModuleSettings.save();}
            case "cameralock"->CameraLock.enabled(next);
            case "autotnt"->AutoTnt.toggle();
            case "oresweep"->OreSweep.toggle();
            case "quiettnt"->QuietTnt.toggle();
            case "atlas"->ChunkAtlas.toggle();
            case "borders"->ChunkAtlas.toggleLines();
            case "petstudio"->PetStudio.toggle();
            case "crates"->CrateAura.toggle();
            case "auto"->AutoMining.toggleSession();
            default->{}
        }
    }
    public static void open(String id){
        if(!RemoteModules.allowed(id))return;
        var mc=Minecraft.getInstance();
        var screen=editor(id,mc.gui.screen());
        if(screen!=null)mc.gui.setScreen(screen);
    }
    static net.minecraft.client.gui.screens.Screen editor(String id,net.minecraft.client.gui.screens.Screen parent){
        if(id.startsWith("java:")){
            var module=kiru.swing.addons.JavaAddons.module(id);
            return module==null?null:kiru.swing.addons.JavaAddonScreen.forAddon(parent,module.owner.id);
        }
        if(id.startsWith("addon:")){
            var module=kiru.swing.addons.AddonManager.module(id);
            return module==null?null:kiru.swing.addons.AddonsScreen.forAddon(parent,module.owner().manifest.id());
        }
        return switch(id){
            case "perspective"->new PerspectiveScreen();
            case "motionblur"->new MotionBlurScreen();
            case "textrules"->new TextRulesScreen();
            case "quiettnt"->new QuietTnt.Options();
            case "atlas"->new AtlasOptions(false);
            case "borders"->new AtlasOptions(true);
            case "petstudio"->new PetStudio.Options();
            case "crates"->new CrateAuraScreen();
            case "noel"->new NoelScreen();
            case "session"->new kiru.swing.stats.StatsScreen(parent);case "objectives"->new kiru.swing.ui.HudPanelSettingsScreen(HudLayout.Widget.OBJECTIVES,parent);
            case "crafting"->new kiru.swing.craft.CraftScreen(parent);case "alerts"->new kiru.swing.alerts.OreAlertsScreen(parent);case "counters"->new kiru.swing.hud.ServerCountersScreen();
            case "staff"->new kiru.swing.hud.StaffSettingsScreen();
            case "bps"->new kiru.swing.hud.UtilitySettingsScreen(HudLayout.Widget.BPS);case "fps"->new kiru.swing.hud.UtilitySettingsScreen(HudLayout.Widget.FPS);case "coordinates"->new kiru.swing.hud.UtilitySettingsScreen(HudLayout.Widget.COORDINATES);case "inventory"->new kiru.swing.hud.UtilitySettingsScreen(HudLayout.Widget.INVENTORY);
            case "studio"->new AppearanceScreen(parent);case "textures"->new kiru.swing.appearance.OreAppearanceScreen(parent);case "rarity"->new RarityScreen();case "overlay"->new BlockOverlayScreen();case "chat"->new kiru.swing.hud.ChatStyleScreen();
            case "nameplates"->new kiru.swing.hud.NameplateScreen();case "playerstatus"->new kiru.swing.hud.PlayerStatusScreen();case "inventoryStyle"->new kiru.swing.hud.InventoryStyleScreen();case "zoom"->new ZoomScreen();case "crosshair"->new kiru.swing.hud.CrosshairScreen();case "hotbar"->new kiru.swing.hud.PlayUiScreen(false);case "tab"->new kiru.swing.hud.PlayUiScreen(true);
            case "servermenus"->new kiru.swing.menus.ServerMenuSettingsScreen();case "frontmenus"->new kiru.swing.front.FrontSettingsScreen();case "wheel"->new WheelSettingsScreen();case "autotnt"->new AutoTntScreen();case "oresweep"->new OreSweepScreen();case "auto"->new AutoMiningScreen();case "cameralock"->new CameraLockScreen();default->null;
        };
    }
    private ModuleControls(){}
}
