package kiru.swing.alerts;

import kiru.swing.hud.UiTheme;
import kiru.swing.ui.ClientSkin;
import com.google.gson.GsonBuilder;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public final class OreAlerts {
    public record Candidate(BlockPos position, BlockCatalog.Entry entry) { }
    private static final java.nio.file.Path FILE = FabricLoader.getInstance().getConfigDir().resolve("kiru-ore-alerts.json");
    private static final com.google.gson.Gson GSON=new GsonBuilder().setPrettyPrinting().create();
    private static final kiru.swing.modules.SettingsWriter writer=new kiru.swing.modules.SettingsWriter(FILE,failure->System.getLogger("KiruAlerts").log(System.Logger.Level.WARNING,"Could not save ore alert preferences",failure));
    private static Settings settings = new Settings();
    private static KeyMapping open;
    private static ClientLevel lastLevel;
    private static long miningUntil;
    private static long nextCatalogCheck;
    private static int packsHash;
    private static final LinkedHashMap<Long, Boolean> SEEN = new LinkedHashMap<>();
    private static final LinkedHashMap<String, Integer> REVEALED = new LinkedHashMap<>();
    private static BlockCatalog.Entry titleOre;
    private static long titleStarted;
    private static long titleUpdated;
    private static long lastTitle;

    public static void initialize() {
        open = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.kiru.ore_alerts", com.mojang.blaze3d.platform.InputConstants.KEY_F9,
                KeyMapping.Category.register(Identifier.fromNamespaceAndPath("kiru", "ore_alerts"))));
        try {
            if (Files.exists(FILE)) {
                var loaded = new GsonBuilder().create().fromJson(Files.readString(FILE), Settings.class);
                if (loaded != null && loaded.selected != null) { settings = loaded; }
            }
        } catch (Exception failure) { System.getLogger("KiruAlerts").log(System.Logger.Level.WARNING, "Could not read ore alert preferences", failure); }
    }

    public static boolean enabled() { return kiru.swing.modules.RemoteModules.allowed("alerts") && settings.enabled; }
    public static boolean selected(BlockCatalog.Entry entry) { return settings.selected.contains(entry.key()); }
    public static void toggleEnabled() { settings.enabled = !settings.enabled; save(); }
    public static void toggle(BlockCatalog.Entry entry) { if (!settings.selected.remove(entry.key())) { settings.selected.add(entry.key()); } save(); }
    public static void select(List<BlockCatalog.Entry> entries, boolean selected) {
        for (var entry : entries) { if (selected) { settings.selected.add(entry.key()); } else { settings.selected.remove(entry.key()); } }
        save();
    }

    public static void save() {
        writer.submit(GSON.toJson(settings));
    }
    public static void flush(){writer.flush();}

    public static void mining() { miningUntil = System.nanoTime() + 3_000_000_000L; }

    public static void tick() {
        var mc = Minecraft.getInstance();
        if (mc.level != lastLevel) {
            lastLevel = mc.level; SEEN.clear(); REVEALED.clear(); titleStarted = 0; miningUntil = 0; packsHash = 0;
        }
        if (mc.level == null) { return; }
        if (System.nanoTime() > nextCatalogCheck) {
            nextCatalogCheck = System.nanoTime() + 2_000_000_000L;
            int hash = mc.getResourceManager().listPacks().mapToInt(System::identityHashCode).reduce(1, (a, b) -> 31 * a + b);
            if (hash != packsHash) { packsHash = hash; BlockCatalog.rebuild(); }
        }
        while (open != null && open.consumeClick()) { if (mc.gui.screen() == null) { mc.gui.setScreen(new OreAlertsScreen()); } }
    }

    public static List<Candidate> before(Level level, BlockPos removed, BlockState replacement) {
        var mc = Minecraft.getInstance();
        if (!kiru.swing.modules.RemoteModules.allowed("alerts") || !settings.enabled || settings.selected.isEmpty() || level != mc.level || mc.player == null
                || System.nanoTime() > miningUntil || !replacement.isAir() || !level.getBlockState(removed).canOcclude()
                || mc.player.blockPosition().distSqr(removed) > 32 * 32) { return List.of(); }
        var result = new ArrayList<Candidate>();
        for (var direction : Direction.values()) {
            BlockPos ore = removed.relative(direction);
            if (!level.hasChunkAt(ore) || SEEN.containsKey(ore.asLong())) { continue; }
            for (var entry : BlockCatalog.at(level.getBlockState(ore))) {
                if (selected(entry) && !exposed(level, ore)) { result.add(new Candidate(ore.immutable(), entry)); break; }
            }
        }
        return result;
    }

    public static void after(Level level, List<Candidate> candidates) {
        if (level != Minecraft.getInstance().level) { return; }
        for (var candidate : candidates) {
            if (!BlockCatalog.at(level.getBlockState(candidate.position())).contains(candidate.entry())
                    || !exposed(level, candidate.position()) || SEEN.containsKey(candidate.position().asLong())) { continue; }
            SEEN.put(candidate.position().asLong(), true);
            while (SEEN.size() > 8192) { SEEN.remove(SEEN.keySet().iterator().next()); }
            long now = System.nanoTime();
            if (now - titleUpdated > 900_000_000L) { REVEALED.clear(); }
            if(REVEALED.isEmpty())titleOre=candidate.entry();
            REVEALED.merge(candidate.entry().name(), 1, Integer::sum);
            titleUpdated = now;
            if (now - lastTitle > 1_000_000_000L) { titleStarted = now; lastTitle = now; }
        }
    }

    public static void removed(Level level, BlockPos position, BlockState state) {
        if (level == Minecraft.getInstance().level && state.isAir()) { SEEN.remove(position.asLong()); }
    }

    private static boolean exposed(Level level, BlockPos position) {
        for (var direction : Direction.values()) {
            var adjacent = position.relative(direction);
            if (level.hasChunkAt(adjacent) && !level.getBlockState(adjacent).canOcclude()) { return true; }
        }
        return false;
    }

    public static void render(GuiGraphicsExtractor graphics, boolean preview) {
        var mc = Minecraft.getInstance();
        if (!kiru.swing.modules.RemoteModules.allowed("alerts") || mc.player == null || !preview && (mc.gui.hud.isHidden() || titleStarted == 0 || mc.gui.screen() != null || !settings.enabled
                || !kiru.swing.hud.HudLayout.panel(kiru.swing.hud.HudLayout.Widget.ALERTS).visible)) { return; }
        float age = (System.nanoTime() - titleStarted) / 1_000_000_000f;
        if (!preview && age > 2.7f) { return; }
        float alpha = preview ? 1 : Math.min(1, Math.min(age / .14f, (2.7f - age) / .45f));
        String title = "ORE DISCOVERED";
        String subtitle = REVEALED.entrySet().stream().limit(3).map(entry -> entry.getKey() + (entry.getValue() > 1 ? " ×" + entry.getValue() : ""))
                .collect(java.util.stream.Collectors.joining(" · "));
        var ore=titleOre;
        if(ore==null&&preview)ore=BlockCatalog.entries.stream().filter(BlockCatalog.Entry::custom).findFirst().orElse(BlockCatalog.entries.stream().findFirst().orElse(null));
        if (preview && subtitle.isEmpty()) { subtitle = ore==null?"Minerai découvert":ore.name(); }
        int rawWidth = Math.max(216, (int) (mc.font.width(subtitle) * 1.1) + 64);
        int center = (graphics.guiWidth() - rawWidth) / 2;
        int y = Math.max(36, graphics.guiHeight() / 3 - 12);
        var box = kiru.swing.hud.HudLayout.place(kiru.swing.hud.HudLayout.Widget.ALERTS, graphics, rawWidth, 55, center, y);
        if(kiru.swing.web.WebHud.collecting()){
            String icon=ore==null?"":kiru.swing.web.WebHud.icon(BlockCatalog.icon(ore));
            kiru.swing.web.WebHud.panel(kiru.swing.hud.HudLayout.Widget.ALERTS,box,Math.min(rawWidth,600),55,"<div class='alert'>"+icon+"<div><div class='eyebrow'>MINERAI DÉCOUVERT</div><div>"+kiru.swing.web.WebHud.text(subtitle)+"</div></div></div>");return;
        }
        graphics.pose().pushMatrix();
        try {
            graphics.pose().translate((float) box.x(), (float) box.y() + (preview ? 0 : (1 - alpha) * 5));
            graphics.pose().scale(box.scale(), box.scale());
            kiru.swing.hud.HudLayout.background(graphics,kiru.swing.hud.HudLayout.Widget.ALERTS,rawWidth,55,alpha);
            kiru.swing.hud.UiTheme.rounded(graphics, 11, 11, 29, 29, kiru.swing.hud.UiTheme.alpha(ClientSkin.RAISED, alpha));
            if(ore!=null)graphics.item(BlockCatalog.icon(ore),17,17);
            kiru.swing.hud.UiTheme.title(graphics, mc.font, title, 49, 12, .75f, UiTheme.alpha(UiTheme.MUTED,alpha));
            kiru.swing.hud.UiTheme.title(graphics, mc.font, subtitle, 49, 27, 1.1f, UiTheme.alpha(UiTheme.TEXT,alpha));
            kiru.swing.hud.UiTheme.rounded(graphics, 12, 48, (int) ((rawWidth - 24) * (preview ? .7 : Math.clamp(1 - age / 2.7, 0, 1))), 1, UiTheme.alpha(UiTheme.ACCENT,alpha));
        } finally { kiru.swing.hud.HudLayout.end(graphics); graphics.pose().popMatrix(); }
    }

    private static final class Settings {
        private boolean enabled = true;
        private Set<String> selected = new HashSet<>();
    }
}
