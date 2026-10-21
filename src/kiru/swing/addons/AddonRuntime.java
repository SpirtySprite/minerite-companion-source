package kiru.swing.addons;

import com.google.gson.*;
import java.util.*;
import java.util.function.Function;
import org.luaj.vm2.*;
import org.luaj.vm2.compiler.LuaC;
import org.luaj.vm2.lib.*;

public final class AddonRuntime {
    public interface Host {
        JsonElement snapshot(String kind);
        void notify(String text);
        void command(String command);
        boolean keyDown(String key);
        default boolean pressed(String key) { return false; }
        void open(Module module, String title, List<Row> rows);
        void stopped(AddonRuntime runtime);
        void changed();
        default void moduleChanged() { changed(); }
    }
    public interface Canvas { void draw(String kind, Varargs arguments); }
    public record Row(String label, String help, Runnable action) {}
    public record Setting(String id, String name, String help, String type, JsonPrimitive fallback, double min, double max) {}
    private record Timer(int interval, LuaValue callback) {}
    private static final Set<String> EVENTS = Set.of("enable", "disable", "tick", "join", "leave", "chat", "actionbar", "inventory_changed", "held_item_changed", "block_mined", "session_changed", "counters_changed", "setting_changed");
    private static final class Limit extends Error { Limit() { super("Budget d’exécution dépassé"); } }
    private final class Budget extends DebugLib {
        int instructions, depth; long deadline;
        final Deque<LuaValue[]> stacks = new ArrayDeque<>();
        void reset() { instructions = 25000; depth = 0; stacks.clear(); deadline = System.nanoTime() + 50_000_000L; }
        @Override public void onInstruction(int pc, Varargs args, int top) {
            if (--instructions < 0 || (instructions % 256 == 0 && System.nanoTime() > deadline)) throw new Limit();
            if (!stacks.isEmpty()) for (var value : stacks.peek()) if (value != null && (value.type() == LuaValue.TSTRING && value.rawlen() > 32768 || value.istable() && value.rawlen() > 4096)) throw new Limit();
        }
        @Override public void onCall(LuaClosure closure, Varargs args, LuaValue[] stack) { if (++depth > 64) throw new Limit(); stacks.push(stack); }
        @Override public void onCall(LuaFunction function) { if (++depth > 64) throw new Limit(); stacks.push(new LuaValue[0]); }
        @Override public void onReturn() { depth--; if (!stacks.isEmpty()) stacks.pop(); }
    }
    public final AddonManifest manifest;
    public final Map<String, Module> modules = new LinkedHashMap<>();
    public final JsonObject state;
    private final Host host;
    private final Budget budget = new Budget();
    private boolean running = true, registering = true, executing;
    private int ticks, calls, effects;
    public String error = "";
    public AddonRuntime(AddonPackage pack, JsonObject state, Host host) {
        this.manifest = pack.manifest(); this.state = state; this.host = host;
        var globals = new Globals();
        globals.load(new BaseLib()); globals.load(new PackageLib()); globals.load(new MathLib()); globals.load(new StringLib()); globals.load(new TableLib()); globals.load(budget);
        LuaC.install(globals);
        for (String key : List.of("dofile", "loadfile", "load", "require", "package", "debug", "collectgarbage", "print", "pcall", "xpcall", "getmetatable", "setmetatable", "rawset")) globals.set(key, LuaValue.NIL);
        globals.finder = name -> null;
        var strings = globals.get("string");
        for (LuaValue key : strings.checktable().keys()) if (!Set.of("byte", "char", "len", "lower", "upper", "sub").contains(key.tojstring())) strings.set(key, LuaValue.NIL);
        var tables = globals.get("table");
        for (LuaValue key : tables.checktable().keys()) tables.set(key, LuaValue.NIL);
        var api = new LuaTable();
        api.set("api_version", AddonManifest.API);
        api.set("module", function(args -> register(args.arg1().checktable())));
        for (String kind : List.of("player", "world", "target", "held", "inventory", "session", "counters")) api.set(kind, function(args -> {
            permit(Set.of("world", "target", "held").contains(kind) ? "player" : kind); return lua(host.snapshot(kind));
        }));
        api.set("notify", function(args -> { effect(); host.notify(text(args.arg1(), 240)); return LuaValue.NONE; }));
        api.set("command", function(args -> { permit("commands"); effect(); host.command(text(args.arg1(), 240)); return LuaValue.NONE; }));
        api.set("contains", function(args -> LuaValue.valueOf(text(args.arg1(), 4096).toLowerCase(Locale.ROOT).contains(text(args.arg(2), 256).toLowerCase(Locale.ROOT)))));
        api.set("time", function(args -> LuaValue.valueOf(System.currentTimeMillis() / 1000.0)));
        globals.set("companion", api);
        guarded(() -> globals.load(pack.script(), "@" + manifest.id() + "/main.lua").call());
        registering = false;
        if (modules.isEmpty() && running) fail("Aucun module déclaré");
        dispatch("enable", new JsonObject());
    }
    private LuaValue register(LuaTable spec) {
        if (!registering || modules.size() >= 8) throw new LuaError("Déclaration de module impossible");
        String id = text(spec.get("id"), 48);
        if (!AddonManifest.identifier(id) || modules.containsKey(id)) throw new LuaError("Identifiant de module invalide ou répété");
        JsonObject saved = state.has(id) && state.get(id).isJsonObject() ? state.getAsJsonObject(id) : new JsonObject(); state.add(id, saved);
        var module = new Module(id, text(spec.get("name"), 64), spec.get("description").optjstring(manifest.description()), saved, spec.get("enabled").optboolean(true));
        modules.put(id, module); return module.api();
    }
    public final class Module {
        public final String id, name, description;
        public final List<Setting> settings = new ArrayList<>();
        public final List<Row> actions = new ArrayList<>();
        public final Map<String, String> appearance = new LinkedHashMap<>();
        private final JsonObject saved;
        private final Map<String, List<LuaValue>> events = new LinkedHashMap<>();
        private final List<Timer> timers = new ArrayList<>();
        private final Map<String, LuaValue> bindings = new LinkedHashMap<>();
        private final Set<String> pressed = new HashSet<>();
        private LuaValue hud = LuaValue.NIL;
        public boolean enabled;
        private Module(String id, String name, String description, JsonObject saved, boolean fallback) {
            this.id = id; this.name = name; this.description = description.length() > 320 ? description.substring(0, 320) : description; this.saved = saved;
            enabled = saved.has("enabled") && saved.get("enabled").isJsonPrimitive() && saved.getAsJsonPrimitive("enabled").isBoolean() ? saved.get("enabled").getAsBoolean() : fallback;
            if (!saved.has("values") || !saved.get("values").isJsonObject()) saved.add("values", new JsonObject());
            if (!saved.has("storage") || !saved.get("storage").isJsonObject()) saved.add("storage", new JsonObject());
        }
        public AddonRuntime owner() { return AddonRuntime.this; }
        public boolean active() { return running && enabled; }
        public void enabled(boolean value) {
            if (enabled == value || !running) return;
            if (!value) guarded(() -> emit("disable", LuaValue.NIL));
            enabled = value && running; saved.addProperty("enabled", enabled); pressed.clear(); host.moduleChanged();
            if (enabled) guarded(() -> emit("enable", LuaValue.NIL));
        }
        public JsonPrimitive value(Setting setting) {
            var values = saved.getAsJsonObject("values");
            var candidate = values.get(setting.id());
            if (candidate == null || !candidate.isJsonPrimitive()) return setting.fallback();
            var primitive = candidate.getAsJsonPrimitive();
            if (setting.type().equals("boolean") && primitive.isBoolean()) return primitive;
            if (setting.type().equals("text") && primitive.isString() && primitive.getAsString().length() <= 240) return primitive;
            if (setting.type().equals("number") && primitive.isNumber() && Double.isFinite(primitive.getAsDouble())) return new JsonPrimitive(Math.clamp(primitive.getAsDouble(), setting.min(), setting.max()));
            return setting.fallback();
        }
        public void change(Setting setting, JsonPrimitive value) {
            saved.getAsJsonObject("values").add(setting.id(), value); var clean = value(setting); saved.getAsJsonObject("values").add(setting.id(), clean); host.changed();
            if (active()) guarded(() -> emit("setting_changed", LuaValue.valueOf(setting.id())));
        }
        private void emit(String event, LuaValue value) { for (var callback : events.getOrDefault(event, List.of())) callback.call(value); }
        private void declaration() { if (!registering) throw new LuaError("Déclaration réservée au chargement"); }
        private LuaTable api() {
            var api = new LuaTable();
            api.set("on", function(args -> {
                declaration(); String event = text(args.arg(2), 32);
                if (!EVENTS.contains(event) || events.values().stream().mapToInt(List::size).sum() >= 32) throw new LuaError("Événement inconnu ou limite atteinte");
                String permission = switch (event) { case "chat", "actionbar" -> "chat"; case "inventory_changed" -> "inventory"; case "session_changed", "block_mined" -> "session"; case "counters_changed" -> "counters"; case "join", "leave", "held_item_changed" -> "player"; default -> ""; };
                if (!permission.isEmpty()) permit(permission);
                events.computeIfAbsent(event, key -> new ArrayList<>()).add(args.arg(3).checkfunction()); return api;
            }));
            api.set("every", function(args -> { declaration(); if (timers.size() >= 16) throw new LuaError("Trop de minuteries"); timers.add(new Timer(Math.clamp(args.checkint(2), 1, 72000), args.arg(3).checkfunction())); return api; }));
            api.set("hud", function(args -> { declaration(); permit("hud"); hud = args.arg(2).checkfunction(); return api; }));
            api.set("bind", function(args -> {
                declaration(); permit("keys"); String key = text(args.arg(2), 48);
                if (!key.matches("key\\.keyboard\\.[a-z0-9.]+") || bindings.size() >= 8) throw new LuaError("Touche invalide ou limite atteinte");
                bindings.put(key, args.arg(3).checkfunction()); return api;
            }));
            api.set("setting", function(args -> { declaration(); setting(args.arg(2).checktable()); return api; }));
            api.set("action", function(args -> {
                declaration(); if(actions.size()>=16)throw new LuaError("Trop d’actions"); String label=text(args.arg(2),64);var callback=args.arg(3).checkfunction();
                actions.add(new Row(label,"",()->{if(active())guarded(callback::call);}));return api;
            }));
            api.set("get", function(args -> { String id = text(args.arg(2), 48); return lua(value(settings.stream().filter(s -> s.id().equals(id)).findFirst().orElseThrow(() -> new LuaError("Réglage inconnu")))); }));
            api.set("store", function(args -> {
                String key = text(args.arg(2), 48); if (!AddonManifest.identifier(key)) throw new LuaError("Clé invalide");
                var storage = saved.getAsJsonObject("storage");
                if (args.narg() < 3) return lua(storage.get(key));
                if (!storage.has(key) && storage.size() >= 64) throw new LuaError("Stockage plein");
                storage.add(key, scalar(args.arg(3))); host.changed(); return args.arg(3);
            }));
            api.set("appearance", function(args -> {
                declaration(); permit("appearance"); var spec = args.arg(2).checktable();
                for (String key : List.of("theme", "accent", "layout", "card_style")) if (!spec.get(key).isnil()) appearance.put(key, text(spec.get(key), 32));
                return api;
            }));
            api.set("open", function(args -> {
                permit("screens"); if (!active()) return LuaValue.NIL; effect(); String title = text(args.arg(2), 64); var rows = new ArrayList<Row>(); var ui = new LuaTable();
                ui.set("label", function(a -> { if (rows.size() >= 64) throw new LuaError("Trop de lignes"); rows.add(new Row(text(a.arg(2), 128), a.arg(3).isnil() ? "" : text(a.arg(3), 240), null)); return LuaValue.NONE; }));
                ui.set("button", function(a -> { if (rows.size() >= 64) throw new LuaError("Trop de lignes"); var callback = a.arg(3).checkfunction(); rows.add(new Row(text(a.arg(2), 128), "", () -> { if (active()) guarded(callback::call); })); return LuaValue.NONE; }));
                args.arg(3).checkfunction().call(ui); host.open(this, title, List.copyOf(rows)); return LuaValue.NONE;
            }));
            return api;
        }
        private void setting(LuaTable spec) {
            String id = text(spec.get("id"), 48), type = text(spec.get("type"), 16);
            if (!AddonManifest.identifier(id) || settings.size() >= 32 || settings.stream().anyMatch(s -> s.id().equals(id)) || !Set.of("boolean", "number", "text").contains(type)) throw new LuaError("Réglage invalide");
            double min = spec.get("min").optdouble(0), max = spec.get("max").optdouble(100);
            var fallback = scalar(spec.get("default"));
            if (!Double.isFinite(min) || !Double.isFinite(max) || min > max || !(fallback instanceof JsonPrimitive primitive) || !(switch (type) { case "boolean" -> primitive.isBoolean(); case "text" -> primitive.isString(); default -> primitive.isNumber() && primitive.getAsDouble() >= min && primitive.getAsDouble() <= max; })) throw new LuaError("Valeur par défaut invalide");
            settings.add(new Setting(id, text(spec.get("name"), 64), spec.get("help").isnil() ? "" : text(spec.get("help"), 240), type, primitive, min, max));
        }
    }
    public boolean running() { return running; }
    public boolean interested(String event) { return running && modules.values().stream().anyMatch(module -> module.enabled && module.events.containsKey(event)); }
    public void tick() {
        if (!running) return;
        ticks++; calls = 0; effects = 0;
        guarded(() -> {
            for (var module : modules.values()) if (module.enabled) {
                module.emit("tick", LuaValue.valueOf(ticks));
                for (var timer : module.timers) if (ticks % timer.interval == 0) timer.callback.call(LuaValue.valueOf(ticks));
                for (var binding : module.bindings.entrySet()) {
                    boolean down = host.keyDown(binding.getKey()) || host.pressed(binding.getKey());
                    if (down && module.pressed.add(binding.getKey())) binding.getValue().call();
                    if (!down) module.pressed.remove(binding.getKey());
                }
            }
        });
    }
    public void dispatch(String event, JsonElement payload) {
        if (!running) return;
        if ((event.equals("chat") || event.equals("actionbar")) && !manifest.permissions().contains("chat")) return;
        guarded(() -> { LuaValue value = lua(payload); for (var module : modules.values()) if (module.enabled) module.emit(event, value); });
    }
    public void render(Canvas canvas, int width, int height) {
        if (!running) return;
        guarded(() -> {
            int[] operations = {0}; var draw = new LuaTable(); draw.set("width", width); draw.set("height", height);
            for (String kind : List.of("text", "panel", "rect", "bar", "item")) draw.set(kind, function(args -> { if (++operations[0] > 128) throw new LuaError("Trop d’éléments HUD"); canvas.draw(kind, args.subargs(2)); return LuaValue.NONE; }));
            for (var module : modules.values()) if (module.enabled && !module.hud.isnil()) module.hud.call(draw);
        });
    }
    public void stop() {
        if (!running) return;
        guarded(() -> { for (var module : modules.values()) if (module.enabled) module.emit("disable", LuaValue.NIL); });
        running = false; host.stopped(this);
    }
    private void fail(String message) {
        error = message == null ? "Erreur d’exécution" : message.substring(0, Math.min(message.length(), 360)); running = false; host.stopped(this);
    }
    private void guarded(Runnable action) {
        if (!running || executing) return;
        if (++calls > 80) { fail("Trop de rappels dans un même tick"); return; }
        executing = true; budget.reset();
        try { action.run(); } catch (Limit | StackOverflowError | RuntimeException failure) { fail(failure.getMessage()); }
        finally { executing = false; }
    }
    private void permit(String permission) { if (!manifest.permissions().contains(permission)) throw new LuaError("Permission requise : " + permission); }
    private void effect() { if (++effects > 4) throw new LuaError("Trop d’actions dans un même tick"); }
    private static LuaValue function(Function<Varargs, Varargs> body) { return new VarArgFunction() { @Override public Varargs invoke(Varargs args) { return body.apply(args); } }; }
    public static String text(LuaValue value, int max) { String text = value.checkjstring(); if (text.length() > max) throw new LuaError("Texte trop long"); return text; }
    private static JsonElement scalar(LuaValue value) {
        if (value.isnil()) return JsonNull.INSTANCE;
        if (value.type() == LuaValue.TBOOLEAN) return new JsonPrimitive(value.toboolean());
        if (value.type() == LuaValue.TNUMBER && Double.isFinite(value.todouble())) return new JsonPrimitive(value.todouble());
        if (value.type() == LuaValue.TSTRING) return new JsonPrimitive(text(value, 240));
        throw new LuaError("Seuls les textes, nombres et booléens sont acceptés");
    }
    public static LuaValue lua(JsonElement value) {
        if (value == null || value.isJsonNull()) return LuaValue.NIL;
        if (value.isJsonPrimitive()) { var p = value.getAsJsonPrimitive(); return p.isBoolean() ? LuaValue.valueOf(p.getAsBoolean()) : p.isNumber() ? LuaValue.valueOf(p.getAsDouble()) : LuaValue.valueOf(p.getAsString()); }
        var table = new LuaTable();
        if (value.isJsonArray()) { int index = 1; for (var row : value.getAsJsonArray()) table.set(index++, lua(row)); }
        else value.getAsJsonObject().entrySet().forEach(row -> table.set(row.getKey(), lua(row.getValue())));
        return table;
    }
}
