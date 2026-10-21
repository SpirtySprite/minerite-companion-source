package kiru.swing.addons;

import com.google.gson.*;
import java.nio.file.*;
import java.net.*;
import java.net.http.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

public final class AddonManager {
    public static final class Installed {
        public final AddonPackage pack;
        public final boolean development;
        public AddonRuntime runtime;
        public boolean enabled;
        public String message = "";
        private Installed(AddonPackage pack, boolean development, boolean enabled) { this.pack = pack; this.development = development; this.enabled = enabled; }
    }
    public static final Path ROOT = FabricLoader.getInstance().getConfigDir().resolve("minerite-companion/addons");
    private static final Map<String, Installed> installed = new LinkedHashMap<>();
    private static final ExecutorService io = Executors.newSingleThreadExecutor(r -> { var t = new Thread(r, "Companion add-ons"); t.setDaemon(true); return t; });
    private static final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).followRedirects(HttpClient.Redirect.NEVER).build();
    private static final kiru.swing.modules.SettingsWriter writer = new kiru.swing.modules.SettingsWriter(ROOT.resolve("settings.json"), failure -> status = "Impossible d’enregistrer les réglages des extensions");
    private static JsonObject preferences = new JsonObject();
    private static AddonCatalogue catalogue = new AddonCatalogue(List.of(), Map.of());
    private static boolean initialized, dirty, busy, appearanceDirty;
    private static int tick;
    private static long nextCommand, nextRefresh;
    private static Object level;
    private static final Set<Integer> pressedKeys = new HashSet<>();
    private static String inventory = "", held = "", session = "", counters = "";
    public static volatile String status = "";
    public static long revision;
    public static List<Installed> installed() { return List.copyOf(installed.values()); }
    public static boolean busy() { return busy; }
    public static boolean allowed() { return kiru.swing.modules.RemoteModules.allowed("addons"); }
    public static List<AddonCatalogue.Entry> available() {
        var latest = new LinkedHashMap<String, AddonCatalogue.Entry>();
        for (var row : catalogue.entries()) if (row.manifest().minecraft().contains(kiru.swing.MinecraftTarget.VERSION) && !catalogue.revoked().containsKey(row.sha256())) {
            var previous = latest.get(row.manifest().id());
            if (previous == null || kiru.swing.update.UpdateRules.compare(row.manifest().version(), previous.manifest().version()) > 0) latest.put(row.manifest().id(), row);
        }
        return List.copyOf(latest.values());
    }
    public static Installed find(String id) { return installed.get(id); }
    public static List<AddonRuntime.Module> modules() { return installed.values().stream().filter(item -> item.runtime != null).flatMap(item -> item.runtime.modules.values().stream()).toList(); }
    public static String moduleId(AddonRuntime.Module module) { return "addon:" + module.owner().manifest.id() + ":" + module.id; }
    public static AddonRuntime.Module module(String id) { return modules().stream().filter(module -> moduleId(module).equals(id)).findFirst().orElse(null); }
    public static boolean approved(AddonPackage pack) {
        return !catalogue.revoked().containsKey(pack.hash()) && catalogue.entries().stream().anyMatch(row -> row.sha256().equals(pack.hash()) && row.manifest().equals(pack.manifest()) && row.size() == pack.archive().length);
    }
    public static void initialize() {
        if (initialized) return; initialized = true;
        try {
            Files.createDirectories(ROOT);
            if (Files.isRegularFile(ROOT.resolve("settings.json")) && Files.size(ROOT.resolve("settings.json")) <= 1048576) preferences = JsonParser.parseString(Files.readString(ROOT.resolve("settings.json"))).getAsJsonObject();
            try (var stream = AddonManager.class.getResourceAsStream("/assets/kiru/addons/catalogue.json")) { if (stream != null) catalogue = AddonCatalogue.parse(new String(stream.readNBytes(262145), java.nio.charset.StandardCharsets.UTF_8)); }
            if (Files.isRegularFile(ROOT.resolve("catalogue.json")) && Files.size(ROOT.resolve("catalogue.json")) <= 262144) catalogue = AddonCatalogue.parse(Files.readString(ROOT.resolve("catalogue.json")));
            try (var paths = Files.list(ROOT)) {
                for (var path : paths.filter(p -> p.getFileName().toString().matches("[a-z][a-z0-9_-]{1,47}\\.zip")).limit(32).toList()) try {
                    if (Files.isSymbolicLink(path) || Files.size(path) > AddonPackage.MAX_BYTES) continue;
                    var pack = AddonPackage.read(Files.readAllBytes(path));
                    if (!path.getFileName().toString().equals(pack.manifest().id() + ".zip")) continue;
                    var saved = preference(pack.manifest().id());
                    var item = new Installed(pack, false, saved.has("enabled") && saved.get("enabled").getAsBoolean()); installed.put(pack.manifest().id(), item);
                } catch (Exception invalid) { status = "Une archive d’extension n’a pas pu être chargée"; }
            }
        } catch (Exception failure) { status = "Impossible de lire les extensions : " + failure.getMessage(); }
        for (var item : installed.values()) if (item.enabled) start(item);
        refresh();
    }
    private static JsonObject preference(String id) {
        if (!preferences.has(id) || !preferences.get(id).isJsonObject()) preferences.add(id, new JsonObject());
        var value = preferences.getAsJsonObject(id);
        if (!value.has("modules") || !value.get("modules").isJsonObject()) value.add("modules", new JsonObject());
        return value;
    }
    private static void changed() { dirty = true; appearanceDirty = true; revision++; }
    private static void start(Installed item) {
        if (!allowed()) { item.message = kiru.swing.modules.RemoteModules.reason("addons"); return; }
        if (!item.pack.manifest().minecraft().contains(kiru.swing.MinecraftTarget.VERSION)) { item.message = "Version de Minecraft incompatible"; return; }
        if (!(item.development && kiru.swing.update.AutoUpdater.settings().developerMode) && !approved(item.pack)) { item.message = catalogue.revoked().getOrDefault(item.pack.hash(), "Cette version n’est pas approuvée dans le catalogue"); return; }
        item.runtime = new AddonRuntime(item.pack, preference(item.pack.manifest().id()).getAsJsonObject("modules"), new Host(item));
        item.message = item.runtime.error; changed();
    }
    public static void enable(Installed item, boolean value) {
        if (item.runtime != null) { item.runtime.stop(); item.runtime = null; }
        item.enabled = value; preference(item.pack.manifest().id()).addProperty("enabled", value);
        if (value) start(item); else item.message = "";
        changed();
    }
    public static void reload(Installed item) { boolean enabled = item.enabled; enable(item, false); enable(item, enabled); }
    public static void remove(Installed item) {
        if (busy) return;
        enable(item, false);
        try { if (!item.development) Files.deleteIfExists(ROOT.resolve(item.pack.manifest().id() + ".zip")); installed.remove(item.pack.manifest().id()); changed(); status = "Extension désinstallée ; réglages conservés"; }
        catch (Exception failure) { item.message = "Impossible de supprimer le fichier"; }
    }
    public static void refresh() {
        if (busy) return; busy = true; status = "Actualisation du catalogue…";
        nextRefresh = System.currentTimeMillis() + 60000;
        io.execute(() -> {
            try {
                var request = HttpRequest.newBuilder(URI.create(AddonCatalogue.BASE + "addon-catalogue.json?t=" + System.currentTimeMillis())).timeout(Duration.ofSeconds(12)).header("Cache-Control", "no-cache").GET().build();
                var response = kiru.swing.update.HttpDownloads.send(http, request, HttpResponse.BodyHandlers.ofString(java.nio.charset.StandardCharsets.UTF_8), 262144, Duration.ofSeconds(15));
                if (response.statusCode() != 200) throw new java.io.IOException("HTTP " + response.statusCode());
                var next = AddonCatalogue.parse(response.body());
                atomic(ROOT.resolve("catalogue.json"), response.body().getBytes(java.nio.charset.StandardCharsets.UTF_8));
                Minecraft.getInstance().execute(() -> { catalogue = next; busy = false; status = "Catalogue à jour"; enforce(); revision++; });
            } catch (Exception failure) { Minecraft.getInstance().execute(() -> { busy = false; status = "Catalogue hors ligne · dernière liste conservée"; revision++; }); }
        });
    }
    public static void install(AddonCatalogue.Entry entry) {
        if (busy || !allowed() || !catalogue.entries().contains(entry) || catalogue.revoked().containsKey(entry.sha256())) return;
        if (installed.size() >= 32 && !installed.containsKey(entry.manifest().id())) { status = "Limite de 32 extensions atteinte"; return; }
        busy = true; status = "Téléchargement de « " + entry.manifest().name() + " »…";
        io.execute(() -> {
            Path file = ROOT.resolve(entry.manifest().id() + ".zip"); byte[] previous = null; boolean written = false;
            try {
                var request = HttpRequest.newBuilder(entry.url()).timeout(Duration.ofSeconds(15)).GET().build();
                var response = kiru.swing.update.HttpDownloads.send(http, request, HttpResponse.BodyHandlers.ofByteArray(), AddonPackage.MAX_BYTES, Duration.ofSeconds(20));
                if (response.statusCode() != 200 || response.body().length != entry.size() || !AddonPackage.digest(response.body()).equals(entry.sha256())) throw new java.io.IOException("Le fichier téléchargé ne correspond pas à la version approuvée");
                var pack = AddonPackage.read(response.body());
                if (!pack.manifest().equals(entry.manifest())) throw new java.io.IOException("Le manifeste diffère du catalogue");
                if (Files.exists(file)) { if (Files.size(file) > AddonPackage.MAX_BYTES || Files.isSymbolicLink(file)) throw new java.io.IOException("Ancienne archive invalide"); previous = Files.readAllBytes(file); }
                atomic(file, pack.archive()); written = true;
                final byte[] backup = previous;
                Minecraft.getInstance().execute(() -> {
                    if (!catalogue.entries().contains(entry) || catalogue.revoked().containsKey(entry.sha256()) || !allowed()) { restore(file, backup, "Installation annulée : approbation modifiée"); return; }
                    var old = installed.get(pack.manifest().id()); var item = new Installed(pack, false, old == null || old.enabled);
                    JsonObject before = preference(pack.manifest().id()).deepCopy();
                    if (old != null && old.runtime != null) old.runtime.stop();
                    installed.put(pack.manifest().id(), item); if (item.enabled) start(item);
                    if (item.runtime != null && !item.runtime.running()) {
                        preferences.add(pack.manifest().id(), before);
                        if (old == null) installed.remove(pack.manifest().id()); else { installed.put(pack.manifest().id(), old); if (old.enabled) start(old); }
                        changed(); restore(file, backup, "Échec de l’extension ; installation précédente rétablie");
                    } else { preference(pack.manifest().id()).addProperty("enabled", item.enabled); status = "Extension installée · aucun redémarrage nécessaire"; busy = false; changed(); }
                });
            } catch (Exception failure) {
                if (written) try { if (previous == null) Files.deleteIfExists(file); else atomic(file, previous); } catch (Exception ignored) {}
                Minecraft.getInstance().execute(() -> { busy = false; status = "Installation impossible : " + failure.getMessage(); revision++; });
            }
        });
    }
    private static void restore(Path file, byte[] backup, String message) {
        io.execute(() -> {
            String result = message;
            try { if (backup == null) Files.deleteIfExists(file); else atomic(file, backup); }
            catch (Exception failure) { result = "Restauration du fichier impossible : " + failure.getMessage(); }
            final String outcome = result;
            Minecraft.getInstance().execute(() -> { busy = false; status = outcome; revision++; });
        });
    }
    public static void development() {
        if (!kiru.swing.update.AutoUpdater.settings().developerMode || busy) return;
        try {
            Path directory = ROOT.resolve("development"); Files.createDirectories(directory);
            try (var paths = Files.list(directory)) {
                for (var folder : paths.filter(p -> Files.isDirectory(p) && AddonManifest.identifier(p.getFileName().toString())).limit(32).toList()) {
                    if (installed.size() >= 32 && !installed.containsKey(folder.getFileName().toString())) break;
                    var bytes = new java.io.ByteArrayOutputStream();
                    try (var zip = new java.util.zip.ZipOutputStream(bytes)) {
                        for (String name : List.of("addon.json", "main.lua")) { Path source = folder.resolve(name); if (Files.isSymbolicLink(folder) || Files.isSymbolicLink(source) || Files.size(source) > AddonPackage.MAX_SCRIPT) throw new java.io.IOException("Fichier de développement invalide"); zip.putNextEntry(new java.util.zip.ZipEntry(name)); zip.write(Files.readAllBytes(source)); zip.closeEntry(); }
                    }
                    var pack = AddonPackage.read(bytes.toByteArray());
                    if (!pack.manifest().id().equals(folder.getFileName().toString())) throw new java.io.IOException("Le nom du dossier doit correspondre à l’identifiant");
                    var old = installed.get(pack.manifest().id()); if (old != null && !old.development) throw new java.io.IOException("Cet identifiant est déjà installé depuis le catalogue");
                    if (old != null && old.runtime != null) old.runtime.stop();
                    var item = new Installed(pack, true, true); installed.put(pack.manifest().id(), item); start(item);
                }
            }
            status = "Extensions locales rechargées · mode développeur"; changed();
        } catch (Exception failure) { status = "Chargement local impossible : " + failure.getMessage(); }
    }
    private static void atomic(Path file, byte[] bytes) throws java.io.IOException {
        Files.createDirectories(file.getParent()); Path pending = file.resolveSibling(file.getFileName() + ".pending"); Files.write(pending, bytes);
        try { Files.move(pending, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
        catch (AtomicMoveNotSupportedException ignored) { Files.move(pending, file, StandardCopyOption.REPLACE_EXISTING); }
    }
    private static void enforce() {
        for (var item : installed.values()) {
            boolean blocked = !allowed() || (item.development ? !kiru.swing.update.AutoUpdater.settings().developerMode : !approved(item.pack));
            if (blocked && item.runtime != null && item.runtime.running()) { item.runtime.stop(); item.message = !allowed() ? kiru.swing.modules.RemoteModules.reason("addons") : item.development ? "Mode développeur désactivé" : catalogue.revoked().getOrDefault(item.pack.hash(), "Approbation retirée"); changed(); }
        }
    }
    public static void tick() {
        if (!initialized) return; tick++; AddonSnapshots.clear(); enforce(); JavaAddons.tick();
        for (var item : installed.values()) if (item.runtime != null) { item.runtime.tick(); if (!item.runtime.error.isEmpty()) item.message = item.runtime.error; }
        pressedKeys.clear();
        var mc = Minecraft.getInstance();
        if (level != mc.level) { if (level != null) event("leave", new JsonObject()); level = mc.level; inventory = held = session = counters = ""; if (level != null) event("join", AddonSnapshots.read("world")); }
        if (tick % 10 == 0 && mc.player != null) {
            inventory = change("inventory", "inventory_changed", inventory); held = change("held", "held_item_changed", held);
            session = change("session", "session_changed", session); counters = change("counters", "counters_changed", counters);
        }
        if (appearanceDirty) { appearanceDirty = false; kiru.swing.ui.InterfaceTheme.apply(); }
        if (dirty && tick % 40 == 0) save();
        if (System.currentTimeMillis() >= nextRefresh && !busy) refresh();
    }
    private static String change(String kind, String event, String previous) {
        if (!JavaAddons.interested(event) && installed.values().stream().noneMatch(item -> item.runtime != null && item.runtime.interested(event))) return previous;
        var value = AddonSnapshots.read(kind); String current = value.toString(); if (!current.equals(previous)) event(event, value); return current;
    }
    public static void event(String name, JsonElement payload) { JavaAddons.event(name, payload); if (!allowed()) return; for (var item : installed.values()) if (item.runtime != null) item.runtime.dispatch(name, payload); }
    public static void message(String name, String text) { if (text.length() <= 4096) event(name, new JsonPrimitive(text)); }
    public static void keyPressed(int key) { JavaAddons.keyPressed(key); var mc=Minecraft.getInstance();if(mc.player!=null&&mc.gui.screen()==null&&pressedKeys.size()<64)pressedKeys.add(key); }
    public static void blockMined(net.minecraft.core.BlockPos position) {
        var payload=new JsonObject();payload.addProperty("x",position.getX());payload.addProperty("y",position.getY());payload.addProperty("z",position.getZ());event("block_mined",payload);
    }
    public static void save() { writer.submit(preferences.toString()); dirty = false; }
    public static void shutdown() { JavaAddons.shutdown(); for (var item : installed.values()) if (item.runtime != null) item.runtime.stop(); save(); writer.flush(); }
    public static kiru.swing.ui.UiOptions appearance(kiru.swing.ui.UiOptions base) {
        kiru.swing.ui.UiOptions result = base;
        for (var item : installed.values()) if (item.runtime != null && item.runtime.running()) for (var module : item.runtime.modules.values()) if (module.active() && !module.appearance.isEmpty()) {
            if (result == base) result = new Gson().fromJson(new Gson().toJson(base), kiru.swing.ui.UiOptions.class);
            var fields = module.appearance;
            try {
                if (fields.containsKey("theme")) result.theme = kiru.swing.ui.UiOptions.Theme.valueOf(fields.get("theme"));
                if (fields.containsKey("layout")) result.layout = kiru.swing.ui.UiOptions.Layout.valueOf(fields.get("layout"));
                if (fields.containsKey("card_style")) result.cardStyle = kiru.swing.ui.SurfaceStyle.valueOf(fields.get("card_style"));
                if (fields.containsKey("accent")) result.accent = kiru.swing.ui.UiOptions.hex(fields.get("accent"), result.accent);
            } catch (IllegalArgumentException invalid) { item.message = "Préréglage d’apparence invalide"; }
        }
        return JavaAddons.appearance(result);
    }
    private static final class Host implements AddonRuntime.Host {
        private final Installed item;
        private long nextNotification;
        Host(Installed item) { this.item = item; }
        public JsonElement snapshot(String kind) { return AddonSnapshots.read(kind); }
        public void notify(String text) { var mc = Minecraft.getInstance(); long now=System.currentTimeMillis(); if(mc.player==null||now<nextNotification)return;nextNotification=now+250;mc.player.sendSystemMessage(net.minecraft.network.chat.Component.literal("[" + item.pack.manifest().name() + "] " + text)); }
        public void command(String text) {
            var mc = Minecraft.getInstance(); long now = System.currentTimeMillis(); if (mc.player == null || text.isBlank() || text.chars().anyMatch(Character::isISOControl)) return;
            if (now < nextCommand) throw new org.luaj.vm2.LuaError("Veuillez espacer les commandes d’au moins une seconde");
            nextCommand = now + 1000; mc.player.connection.sendCommand(text.startsWith("/") ? text.substring(1) : text);
        }
        public boolean keyDown(String key) { var mc = Minecraft.getInstance(); return mc.player != null && mc.gui.screen() == null && kiru.swing.compat.NativeInput.keyDown(mc.getWindow(), com.mojang.blaze3d.platform.InputConstants.getKey(key).getValue()); }
        public boolean pressed(String key) { return Minecraft.getInstance().gui.screen()==null&&pressedKeys.contains(com.mojang.blaze3d.platform.InputConstants.getKey(key).getValue()); }
        public void open(AddonRuntime.Module module, String title, List<AddonRuntime.Row> rows) { var mc = Minecraft.getInstance(); mc.gui.setScreen(new AddonContentScreen(mc.gui.screen(), module, title, rows)); }
        public void stopped(AddonRuntime runtime) { var mc = Minecraft.getInstance(); if (mc.gui.screen() instanceof AddonContentScreen screen && screen.owner() == runtime) screen.onClose(); AddonManager.changed(); }
        public void changed() { dirty = true; }
        public void moduleChanged() { AddonManager.changed(); }
    }
    private AddonManager() {}
}
