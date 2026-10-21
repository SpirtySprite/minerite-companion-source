package kiru.swing.addons;

import com.google.gson.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;

public final class AddonChecks {
    private static final String MANIFEST = "{\"api\":1,\"id\":\"test-addon\",\"name\":\"Test\",\"author\":\"Companion\",\"version\":\"1.0.0\",\"description\":\"Module de vérification\",\"minecraft\":[\"26.2\",\"26.3\"],\"permissions\":[\"session\",\"hud\",\"screens\",\"keys\"]}";
    private static final class Host implements AddonRuntime.Host {
        int notifications, opened, stopped, changed; boolean down;
        List<AddonRuntime.Row> rows;
        public JsonElement snapshot(String kind) { var value = new JsonObject(); value.addProperty("blocks", 42); return value; }
        public void notify(String text) { notifications++; }
        public void command(String text) { throw new AssertionError("Unexpected server command"); }
        public boolean keyDown(String key) { return down; }
        public void open(AddonRuntime.Module module, String title, List<AddonRuntime.Row> rows) { opened++; this.rows = rows; }
        public void stopped(AddonRuntime runtime) { stopped++; }
        public void changed() { changed++; }
    }
    private static byte[] archive(Map<String, String> files) throws IOException {
        var bytes = new ByteArrayOutputStream();
        try (var zip = new ZipOutputStream(bytes)) { for (var row : files.entrySet()) { zip.putNextEntry(new ZipEntry(row.getKey())); zip.write(row.getValue().getBytes(java.nio.charset.StandardCharsets.UTF_8)); zip.closeEntry(); } }
        return bytes.toByteArray();
    }
    private static AddonRuntime runtime(String script, Host host, JsonObject state) throws Exception { return new AddonRuntime(AddonPackage.read(archive(Map.of("addon.json", MANIFEST, "main.lua", script))), state, host); }
    private static void check(boolean value, String failure) { if (!value) throw new AssertionError(failure); }
    private static void reject(String message, Runnable action) { try { action.run(); throw new AssertionError(message); } catch (IllegalArgumentException expected) {} }
    public static void main(String[] args) throws Exception {
        var host = new Host(); var state = new JsonObject();
        var runtime = runtime("""
            local m=companion.module{id='tracker',name='Tracker'}
            m:setting{id='visible',name='Visible',type='boolean',default=true}
            m:on('enable',function() m:store('enabled_count',(m:store('enabled_count') or 0)+1) end)
            m:on('disable',function() m:store('disabled_count',(m:store('disabled_count') or 0)+1) end)
            m:every(2,function() companion.notify('tick') end)
            m:hud(function(draw) if m:get('visible') then draw:text(1,2,'HUD') end end)
            m:bind('key.keyboard.k',function() m:open('Page',function(ui) ui:button('Test',function() companion.notify('clicked') end) end) end)
            """, host, state);
        check(runtime.running(), "Valid module failed: " + runtime.error);
        runtime.tick(); runtime.tick(); check(host.notifications == 1, "Timer frequency incorrect");
        host.down = true; runtime.tick(); runtime.tick(); check(host.opened == 1, "Held key repeated activation");
        host.rows.getFirst().action().run(); check(host.notifications == 3, "Screen callback failed");
        int[] draws = {0}; runtime.render((kind, values) -> draws[0]++, 800, 600); check(draws[0] == 1, "HUD callback missing");
        var module = runtime.modules.get("tracker"); module.change(module.settings.getFirst(), new JsonPrimitive(false)); runtime.render((kind, values) -> draws[0]++, 800, 600); check(draws[0] == 1, "Setting change ignored");
        module.enabled(false); runtime.tick(); check(!module.active(), "Module remained active");
        runtime.stop(); host.rows.getFirst().action().run(); check(host.notifications == 3, "Stale screen callback survived unload");
        var resumed = runtime("local m=companion.module{id='tracker',name='Tracker'};m:setting{id='visible',name='Visible',type='boolean',default=true}", new Host(), state);
        check(!resumed.modules.get("tracker").enabled && !resumed.modules.get("tracker").value(resumed.modules.get("tracker").settings.getFirst()).getAsBoolean(), "Module settings did not persist");
        for (String script : List.of("while true do end", "local function f() f() end f()", "local a='xxxxxxxx'; while true do a=a..a end", "pcall(function() while true do end end)")) {
            var broken = runtime(script, new Host(), new JsonObject()); check(!broken.running(), "Runaway Lua escaped limits");
        }
        var denied = runtime("companion.module{id='denied',name='Denied'};companion.command('spawn')", new Host(), new JsonObject()); check(!denied.running() && denied.error.contains("Permission"), "Undeclared commands permission allowed");
        var leaked = runtime("local m=companion.module{id='denied',name='Denied'};m:on('inventory_changed',function(data) end)", new Host(), new JsonObject()); check(!leaked.running(), "Event subscription bypassed data permissions");
        var late = runtime("local m=companion.module{id='late',name='Late'};m:on('tick',function() companion.module{id='extra',name='Extra'} end)", new Host(), new JsonObject()); late.tick(); check(!late.running() && late.modules.size()==1, "Late registration was allowed");
        var restricted = runtime("assert(io==nil and os==nil and luajava==nil and debug==nil and package==nil and require==nil and load==nil and coroutine==nil);assert(string.rep==nil and string.dump==nil and string.gsub==nil);companion.module{id='restricted',name='Restricted'}", new Host(), new JsonObject());
        check(restricted.running(), "Restricted environment exposed unsafe library: " + restricted.error);
        var crashes = runtime("local m=companion.module{id='crash',name='Crash'};m:on('tick',function() error('broken') end)", new Host(), new JsonObject()); crashes.tick(); check(!crashes.running() && runtime.error.isEmpty(), "Callback exception not isolated");
        try { AddonPackage.read(archive(Map.of("addon.json", MANIFEST, "main.lua", "", "../outside", "x"))); throw new AssertionError("Path traversal accepted"); } catch (IOException expected) {}
        try { AddonPackage.read(archive(Map.of("addon.json", MANIFEST, "main.lua", "x".repeat(65537)))); throw new AssertionError("Zip expansion limit missing"); } catch (IOException expected) {}
        reject("Unknown permission accepted", () -> AddonManifest.parse(MANIFEST.replace("\"session\"", "\"filesystem\"")));
        reject("Unknown API accepted", () -> AddonManifest.parse(MANIFEST.replace("\"api\":1", "\"api\":2")));
        var pack = AddonPackage.read(archive(Map.of("addon.json", MANIFEST, "main.lua", "companion.module{id='sample',name='Sample'}")));
        var root = new JsonObject(); root.addProperty("schema", 1); root.add("revoked", new JsonObject()); var entries = new JsonArray(); root.add("addons", entries);
        var entry = new JsonObject(); entry.add("manifest", JsonParser.parseString(MANIFEST)); entry.addProperty("sha256", pack.hash()); entry.addProperty("size", pack.archive().length); entry.addProperty("file", "addons/test-addon-1.0.0.zip"); entries.add(entry);
        check(AddonCatalogue.parse(root.toString()).entries().size() == 1, "Approved catalogue rejected");
        entry.addProperty("file", "https://evil.example/addon.zip"); reject("Untrusted download URL accepted", () -> AddonCatalogue.parse(root.toString()));
        var sample = Path.of("addon-examples/session-notebook"); var sampleHost = new Host();
        var example = new AddonRuntime(AddonPackage.read(archive(Map.of("addon.json", Files.readString(sample.resolve("addon.json")), "main.lua", Files.readString(sample.resolve("main.lua"))))), new JsonObject(), sampleHost);
        for (int i = 0; i < 25; i++) example.tick(); example.render((kind, values) -> {}, 800, 600); sampleHost.down = true; example.tick();
        check(example.running() && sampleHost.opened == 1, "Documented example failed: " + example.error);
        System.out.println("Add-on lifecycle, permissions, limits, persistence, catalogue integrity and example verified");
    }
}
