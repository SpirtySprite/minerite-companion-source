package kiru.swing.modules;

import com.google.gson.Gson;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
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
    private static java.util.Map<Identifier, Integer> animationFrames = java.util.Map.of();
    private record Library(List<Entry> entries, int imports, List<String> errors,
                           java.util.Map<Identifier, Integer> frames) {}
    private static java.util.Map<String,Identifier> models=java.util.Map.of();
    private static java.util.Set<Identifier> libraryModels=java.util.Set.of();

    private static void publish(List<Entry> values) {
        var index=new java.util.HashMap<String,Identifier>();
        for(var entry:values) {
            var id=Identifier.tryParse(entry.id());
            if(id!=null)index.put(entry.id(),id);
        }
        models=java.util.Map.copyOf(index);
        libraryModels=java.util.Set.copyOf(index.values());
        entries=values;
    }
    public static void initialize() {
        try (var stream = PickaxeLibrary.class.getResourceAsStream("/assets/kiru/pickaxe-library.json")) {
            if (stream != null) { bundled = List.of(new Gson().fromJson(new java.io.InputStreamReader(stream, java.nio.charset.StandardCharsets.UTF_8), Entry[].class)); publish(bundled); }
        } catch (Exception failure) { System.getLogger("KiruLibrary").log(System.Logger.Level.WARNING, "Could not load pickaxe library", failure); }
        kiru.swing.imports.LocalPickaxeImports.createFolder();
    }
    // Parse the incoming pack on the reload workers. Publish complete, immutable results on the game thread.
    public static SimplePreparableReloadListener<?> listener() {
        return new SimplePreparableReloadListener<Library>() {
            @Override protected Library prepare(ResourceManager manager, ProfilerFiller profiler) {
                return readLoaded(manager);
            }
            @Override protected void apply(Library library, ResourceManager manager, ProfilerFiller profiler) {
                importedCount = library.imports();
                importErrors = library.errors();
                animationFrames = library.frames();
                publish(library.entries());
            }
        };
    }
    private static Library readLoaded(ResourceManager manager) {
        var found = new java.util.LinkedHashMap<String, Entry>(); bundled.forEach(e -> found.put(e.id(), e));
        var sources = new java.util.HashSet<String>();
        bundled.forEach(e -> sources.add(e.source()));
        var namespaces = java.util.Set.of("nexo", "minerite", "skins");
        manager.listResources("items", id -> id.getPath().endsWith(".json")
                && namespaces.contains(id.getNamespace()))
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
        int importedCount = 0;
        List<String> importErrors = List.of();
        var frameCounts = new java.util.HashMap<Identifier, Integer>();
        try {
            var resource = manager.getResource(Identifier.parse(kiru.swing.imports.PickaxeImportReader.CATALOG));
            if (resource.isPresent()) { try (var reader = resource.get().openAsReader()) {
                var catalog = new Gson().fromJson(reader, kiru.swing.imports.PickaxeImportReader.Catalog.class);
                if (catalog != null) {
                    for (var entry : catalog.entries()) {
                        if ("cisaille".equals(entry.animation())) {
                            var id = Identifier.tryParse(entry.id());
                            if (id != null) frameCounts.put(id, Math.max(1, entry.breakFrames()));
                        }
                        found.put(entry.id(), new Entry(entry.id(), entry.name(), "Imported", entry.source()));
                        importedCount++;
                    }
                    importErrors = catalog.errors() == null ? List.of() : List.copyOf(catalog.errors());
                }
            } }
        } catch (Exception failure) { importErrors = List.of("Could not read loaded imports"); System.getLogger("KiruLibrary").log(System.Logger.Level.WARNING, "Could not read imports", failure); }
        return new Library(List.copyOf(found.values()), importedCount, importErrors, java.util.Map.copyOf(frameCounts));
    }
    public static void reloadImports(java.util.function.Consumer<String> complete) {
        if (reloading) { return; }
        reloading = true;
        var mc = net.minecraft.client.Minecraft.getInstance();
        try {
            kiru.swing.imports.ImportSnapshots.refresh().thenComposeAsync(snapshot -> mc.reloadResourcePacks(), mc)
                .whenComplete((unused, failure) -> mc.execute(() -> {
                reloading = false;
                if (failure != null) { complete.accept("Échec du rechargement. Consultez latest.log."); return; }
                String loaded=importedCount==0?"Aucun modèle importé":importedCount==1?"1 modèle importé":importedCount+" modèles importés";
                complete.accept(loaded+(importErrors.isEmpty()?"":" · "+importErrors.size()+" en erreur (latest.log)"));
            }));
        } catch (Exception failure) { reloading = false; complete.accept("Impossible de démarrer le rechargement."); }
    }
    public static void openImportsFolder() {
        kiru.swing.imports.LocalPickaxeImports.createFolder();
        kiru.swing.compat.MinecraftAccess.openFolder(kiru.swing.imports.LocalPickaxeImports.folder());
    }
    public static int breakFrames(Identifier id) { return animationFrames.getOrDefault(id, 10); }
    public static boolean animated(Identifier id) { return animationFrames.containsKey(id); }
    public static boolean authoredAnimation(ItemStack stack) {
        var selected = selectedModel(stack);
        return ModuleSettings.data.appearance.authoredAnimation && selected != null && (animated(selected)||kiru.swing.weapons.ButterflyKnife.matches(selected));
    }
    public static boolean pickaxe(ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (stack.is(ItemTags.PICKAXES)) return true;
        var model = stack.get(DataComponents.ITEM_MODEL);
        return model != null && (model.getPath().contains("pickaxe")
                || model.getNamespace().equals("kiru_library") && libraryModels.contains(model));
    }
    public static Identifier selectedModel(ItemStack stack) {
        var settings = ModuleSettings.data.appearance;
        if (!settings.enabled || settings.model.isBlank() || !pickaxe(stack) || !RemoteModules.allowed("studio")) { return null; }
        return models.get(settings.model);
    }
    public static ItemStack icon(Entry entry) {
        if(net.minecraft.client.Minecraft.getInstance().level==null)return ItemStack.EMPTY;
        var stack = new ItemStack(Items.NETHERITE_PICKAXE);
        stack.set(DataComponents.ITEM_MODEL, Identifier.parse(entry.id()));
        return stack;
    }
}
