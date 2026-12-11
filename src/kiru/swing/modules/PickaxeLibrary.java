package kiru.swing.modules;

import com.google.gson.Gson;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class PickaxeLibrary {
    public record Entry(String id, String name, String group, String source) { }
    public static volatile List<Entry> entries = List.of();
    private static List<Entry> bundled = List.of();
    public static boolean reloading;
    public static int importedCount;
    public static List<String> importErrors = List.of();
    private static java.util.Map<String, Integer> animationFrames = java.util.Map.of();
    private static java.util.Set<String> animated = java.util.Set.of();
    private static long nextCheck;
    private static int packHash;
    public static void initialize() {
        try (var stream = PickaxeLibrary.class.getResourceAsStream("/assets/kiru/pickaxe-library.json")) {
            if (stream != null) { bundled = List.of(new Gson().fromJson(new java.io.InputStreamReader(stream, java.nio.charset.StandardCharsets.UTF_8), Entry[].class)); entries = bundled; }
        } catch (Exception failure) { System.getLogger("KiruLibrary").log(System.Logger.Level.WARNING, "Could not load pickaxe library", failure); }
        kiru.swing.imports.LocalPickaxeImports.createFolder();
    }
    public static void tick() {
        var mc = net.minecraft.client.Minecraft.getInstance();
        if (reloading || mc.gui.overlay() != null || System.nanoTime() < nextCheck) { return; }
        nextCheck = System.nanoTime() + 1_000_000_000L;
        int hash = mc.getResourceManager().listPacks().mapToInt(System::identityHashCode).reduce(1, (a, b) -> 31 * a + b);
        if (hash != packHash) { packHash = hash; readLoaded(); }
    }
    private static void readLoaded() {
        var found = new java.util.LinkedHashMap<String, Entry>(); bundled.forEach(e -> found.put(e.id(), e));
        var sources = new java.util.HashSet<String>();
        bundled.forEach(e -> sources.add(e.source()));
        var manager = net.minecraft.client.Minecraft.getInstance().getResourceManager();
        manager.listResources("items", id -> id.getPath().endsWith(".json")
                && java.util.Set.of("nexo", "minerite", "skins").contains(id.getNamespace()))
                .entrySet().stream().sorted(java.util.Map.Entry.comparingByKey()).forEach(resource -> {
            try (var reader = resource.getValue().openAsReader()) {
                var definition = com.google.gson.JsonParser.parseReader(reader);
                var models = ToolModelDiscovery.models(definition);
                if (models.size() != 1) { return; }
                String source = models.iterator().next();
                if (!ToolModelDiscovery.tool(source) || sources.contains(source)) { return; }
                var modelId = Identifier.parse(source);
                if (manager.getResource(Identifier.fromNamespaceAndPath(modelId.getNamespace(), "models/" + modelId.getPath() + ".json")).isEmpty()) { return; }
                var resourceId = resource.getKey();
                String path = resourceId.getPath();
                String id = Identifier.fromNamespaceAndPath(resourceId.getNamespace(), path.substring(6, path.length() - 5)).toString();
                found.put(id, new Entry(id, ToolModelDiscovery.name(source), source.startsWith("skins:") ? "Skins" : "Minerite", source));
                sources.add(source);
            } catch (Exception failure) {
                System.getLogger("KiruLibrary").log(System.Logger.Level.DEBUG, "Skipped tool definition " + resource.getKey(), failure);
            }
        });
        importedCount = 0; importErrors = List.of();
        var animationIds = new java.util.HashSet<String>();
        var frameCounts = new java.util.HashMap<String, Integer>();
        try {
            var resource = net.minecraft.client.Minecraft.getInstance().getResourceManager().getResource(Identifier.parse(kiru.swing.imports.PickaxeImportReader.CATALOG));
            if (resource.isPresent()) { try (var reader = resource.get().openAsReader()) {
                var catalog = new Gson().fromJson(reader, kiru.swing.imports.PickaxeImportReader.Catalog.class);
                if (catalog != null) {
                    for (var entry : catalog.entries()) { if ("cisaille".equals(entry.animation())) { animationIds.add(entry.id()); frameCounts.put(entry.id(), Math.max(1, entry.breakFrames())); } found.put(entry.id(), new Entry(entry.id(), entry.name(), "Imported", entry.source())); importedCount++; }
                    importErrors = catalog.errors() == null ? List.of() : List.copyOf(catalog.errors());
                }
            } }
        } catch (Exception failure) { importErrors = List.of("Could not read loaded imports"); System.getLogger("KiruLibrary").log(System.Logger.Level.WARNING, "Could not read imports", failure); }
        entries = List.copyOf(found.values());
        animated = java.util.Set.copyOf(animationIds);
        animationFrames = java.util.Map.copyOf(frameCounts);
    }
    public static void reloadImports(java.util.function.Consumer<String> complete) {
        if (reloading) { return; }
        reloading = true;
        var mc = net.minecraft.client.Minecraft.getInstance();
        try {
            mc.reloadResourcePacks().whenComplete((unused, failure) -> mc.execute(() -> {
                reloading = false;
                if (failure != null) { complete.accept("Échec du rechargement. Consultez latest.log."); return; }
                readLoaded(); nextCheck = 0;
                String loaded=importedCount==0?"Aucun modèle importé":importedCount==1?"1 modèle importé":importedCount+" modèles importés";
                complete.accept(loaded+(importErrors.isEmpty()?"":" · "+importErrors.size()+" en erreur (latest.log)"));
            }));
        } catch (Exception failure) { reloading = false; complete.accept("Impossible de démarrer le rechargement."); }
    }
    public static void openImportsFolder() {
        kiru.swing.imports.LocalPickaxeImports.createFolder();
        kiru.swing.compat.MinecraftAccess.openFolder(kiru.swing.imports.LocalPickaxeImports.folder());
    }
    public static int breakFrames(Identifier id) { return animationFrames.getOrDefault(id.toString(), 10); }
    public static boolean animated(Identifier id) { return animated.contains(id.toString()); }
    public static boolean authoredAnimation(ItemStack stack) {
        var selected = selectedModel(stack);
        return ModuleSettings.data.appearance.authoredAnimation && selected != null && (animated(selected)||kiru.swing.weapons.ButterflyKnife.matches(selected));
    }
    public static boolean pickaxe(ItemStack stack) {
        var model = stack.get(DataComponents.ITEM_MODEL);
        return !stack.isEmpty() && (stack.is(ItemTags.PICKAXES) || model != null && (model.getPath().contains("pickaxe")
                || model.getNamespace().equals("kiru_library") && entries.stream().anyMatch(entry -> entry.id().equals(model.toString()))));
    }
    public static Identifier selectedModel(ItemStack stack) {
        var settings = ModuleSettings.data.appearance;
        if (!RemoteModules.allowed("studio") || !settings.enabled || settings.model.isBlank() || !pickaxe(stack)) { return null; }
        return entries.stream().anyMatch(entry -> entry.id().equals(settings.model)) ? Identifier.parse(settings.model) : null;
    }
    public static ItemStack icon(Entry entry) {
        if(net.minecraft.client.Minecraft.getInstance().level==null)return ItemStack.EMPTY;
        var stack = new ItemStack(Items.NETHERITE_PICKAXE);
        stack.set(DataComponents.ITEM_MODEL, Identifier.parse(entry.id()));
        return stack;
    }
}
