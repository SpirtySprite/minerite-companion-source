package kiru.swing;

import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.file.Files;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;

public final class MineriteCompanion implements ClientModInitializer {
    private static Settings settings = new Settings();

    @Override public void onInitializeClient() {
        kiru.swing.web.WebUi.initialize();
        kiru.swing.stats.MiningStats.initialize();
        kiru.swing.alerts.OreAlerts.initialize();
        kiru.swing.hud.HudLayout.initialize();
        kiru.swing.modules.ModuleHub.initialize();
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STOPPING.register(client->kiru.swing.modules.StaffWatch.shutdown());
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STOPPING.register(client->{kiru.swing.modules.ModuleSettings.flush();kiru.swing.hud.HudLayout.flush();kiru.swing.alerts.OreAlerts.flush();});
        kiru.swing.update.AutoUpdater.initialize();
        kiru.swing.modules.RemoteModules.initialize();
        kiru.swing.addons.AddonManager.initialize();
        kiru.swing.addons.JavaAddons.initialize();
        kiru.swing.addons.NativeAddonManager.initialize();
        var file = FabricLoader.getInstance().getConfigDir().resolve("kiru-pickaxe-swing.json");
        var gson = new GsonBuilder().setPrettyPrinting().create();
        try {
            if (Files.exists(file)) {
                var loaded = gson.fromJson(Files.readString(file), Settings.class);
                if (loaded != null) { settings = loaded; }
            } else {
                Files.createDirectories(file.getParent());
                Files.writeString(file, gson.toJson(settings) + "\n");
            }
        } catch (IOException | RuntimeException failure) {
            System.getLogger("MineriteCompanion").log(System.Logger.Level.WARNING, "Using default swing settings", failure);
        }
        System.getLogger("MineriteCompanion").log(System.Logger.Level.INFO, kiru.swing.ui.ClientBrand.name()+" initialized");
    }

    public static boolean applies(ItemStack stack) {
        if (!kiru.swing.modules.RemoteModules.allowed("studio") || !settings.enabled || stack.isEmpty()) { return false; }
        var model = stack.get(DataComponents.ITEM_MODEL);
        if (model == null) { return false; }
        // Most calls are for ordinary item models. Avoid building a pack list for them.
        if(!TargetModels.matches(model.getNamespace(),model.getPath(),true))return false;
        if(model.getNamespace().equals("astrea"))return true;
        boolean selected = !settings.requireKiruPack || Minecraft.getInstance().getResourcePackRepository().getSelectedIds()
                .stream().anyMatch(id -> id.equals("file/Kiru Pack for Minerite") || id.equals("file/Kiru Pack for Minerite.zip"));
        return TargetModels.matches(model.getNamespace(), model.getPath(), selected);
    }

    public static double strength() { return settings.strength; }
    public static boolean objectivesEnabled() { return kiru.swing.modules.RemoteModules.allowed("objectives") && settings.objectivesPanel; }

    public static void setObjectivesEnabled(boolean enabled) {
        settings.objectivesPanel = enabled;
        try { Files.writeString(FabricLoader.getInstance().getConfigDir().resolve("kiru-pickaxe-swing.json"), new GsonBuilder().setPrettyPrinting().create().toJson(settings)); }
        catch (IOException failure) { System.getLogger("MineriteCompanion").log(System.Logger.Level.WARNING, "Could not save objective visibility", failure); }
    }
    private static final class Settings {
        private boolean enabled = true;
        private double strength = 1;
        private boolean requireKiruPack = true;
        private boolean objectivesPanel = true;
    }
}
