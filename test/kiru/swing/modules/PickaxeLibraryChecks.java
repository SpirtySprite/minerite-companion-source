package kiru.swing.modules;

import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

public final class PickaxeLibraryChecks {
    public static void main(String[] args) throws Exception {
        var catalog = JsonParser.parseString(Files.readString(Path.of("assets/kiru/pickaxe-library.json"))).getAsJsonArray();
        var required = new HashSet<>(Set.of("skins:viperbone_wand", "skins:entropy_hammer", "skins:echoing_mace", "skins:blackhole_weapon"));
        var ids = new HashSet<String>();
        for (var node : catalog) {
            var entry = node.getAsJsonObject();
            require(ids.add(entry.get("id").getAsString()), "Duplicate pickaxe entry");
            if (!required.remove(entry.get("source").getAsString())) { continue; }
            var item = Path.of("assets/" + entry.get("id").getAsString().replace(":", "/items/") + ".json");
            var models = ToolModelDiscovery.models(JsonParser.parseString(Files.readString(item)));
            require(models.size() == 1, "Missing skin item definition");
            verifyModel(models.iterator().next(), new HashSet<>());
            require(entry.get("name").getAsString().equals(ToolModelDiscovery.name(entry.get("source").getAsString())), "Skin label mismatch");
        }
        try(var items=Files.list(Path.of("assets/kiru_library/items/imports"))){
            for(var item:items.filter(path->path.getFileName().toString().endsWith(".json")).toList()){
                String name=item.getFileName().toString();
                require(ids.contains("kiru_library:imports/"+name.substring(0,name.length()-5)), "Bundled model absent from studio: "+name);
            }
        }
        require(required.isEmpty(), "Requested skins missing: " + required);
        var graph = JsonParser.parseString("""
                {"model":{"type":"minecraft:range_dispatch","entries":[
                {"threshold":1,"model":{"type":"minecraft:model","model":"skins:echoing_mace"}},
                {"threshold":2,"model":{"type":"minecraft:condition","on_true":{"type":"model","model":"skins:entropy_hammer"},"on_false":{"type":"minecraft:empty"}}}]}}
                """);
        require(ToolModelDiscovery.models(graph).equals(Set.of("skins:echoing_mace", "skins:entropy_hammer")), "Nested model graph discovery failed");
        require(ToolModelDiscovery.models(JsonParser.parseString("{\"model\":false}")).isEmpty(), "Non-model definition accepted");
        require(ToolModelDiscovery.tool("skins:viperbone_wand") && ToolModelDiscovery.tool("minerite:pickaxes/new_pickaxe"), "Tool classification missed skins");
        require(!ToolModelDiscovery.tool("minecraft:item/netherite_pickaxe") && !ToolModelDiscovery.tool("minerite:gui/pickaxe_icon") && !ToolModelDiscovery.tool("modelengine:warden/pickaxe"), "Non-tool assets included");
        require(ToolModelDiscovery.search("Pioche du néant").contains("neant"), "Accented model search failed");
        System.out.println("PICKAXE_LIBRARY_CHECKS_PASSED");
    }
    private static void verifyModel(String id, Set<String> visited) throws Exception {
        if (id.startsWith("minecraft:") || !visited.add(id)) { return; }
        var data = JsonParser.parseString(Files.readString(Path.of("assets/" + id.replace(":", "/models/") + ".json"))).getAsJsonObject();
        if (data.has("parent")) { verifyModel(data.get("parent").getAsString(), visited); }
        if (data.has("textures")) {
            for (var texture : data.getAsJsonObject("textures").entrySet()) {
                String ref = texture.getValue().getAsString();
                if (ref.startsWith("#") || ref.startsWith("minecraft:")) { continue; }
                require(Files.size(Path.of("assets/" + ref.replace(":", "/textures/") + ".png")) > 0, "Missing skin texture " + ref);
            }
        }
    }
    private static void require(boolean condition, String message) { if (!condition) { throw new AssertionError(message); } }
}
