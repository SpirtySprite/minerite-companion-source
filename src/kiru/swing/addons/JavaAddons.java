package kiru.swing.addons;

import com.google.gson.*;
import fr.minerite.companion.api.*;
import java.nio.file.*;
import java.util.*;
import java.util.function.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

public final class JavaAddons {
    private static final List<Context> contexts = new ArrayList<>();
    private static List<NativeModule> registered = List.of();
    private static final Set<Integer> keys = new HashSet<>();
    private static boolean started, stopping, dirty, appearanceDirty;
    private static long ticks, nextCommand;
    private static final Path ROOT = FabricLoader.getInstance().getConfigDir().resolve("minerite-companion/java-addons");
    private static final kiru.swing.modules.SettingsWriter writer = new kiru.swing.modules.SettingsWriter(ROOT.resolve("settings.json"), failure -> log("Cannot save Java add-on settings", failure));
    private static JsonObject preferences = new JsonObject();

    public static void initialize() {
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STARTED.register(client -> start());
    }
    private static void start() {
        if (started) return;
        started = true;
        try {
            Files.createDirectories(ROOT);
            Path file = ROOT.resolve("settings.json");
            if (Files.isRegularFile(file) && Files.size(file) <= 1048576) preferences = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
        } catch (Exception failure) { log("Cannot read Java add-on settings", failure); }
        for (var entry : FabricLoader.getInstance().getEntrypointContainers(CompanionApi.ENTRYPOINT, CompanionAddon.class)) {
            String id = entry.getProvider().getMetadata().getId();
            if (contexts.stream().anyMatch(context -> context.id.equals(id))) { log("Duplicate Java add-on entrypoint: " + id, null); continue; }
            var context = new Context(id, entry.getProvider().getMetadata().getName(), entry.getProvider().getMetadata().getVersion().getFriendlyString());
            contexts.add(context);
            try {
                Files.createDirectories(context.configDirectory());
                entry.getEntrypoint().initialize(context);
                context.registering = false;
                for (var module : context.modules) module.reconcile();
            } catch (Throwable failure) {
                fatal(failure);
                context.registering = false;
                context.error = "Initialisation impossible : " + failure.getClass().getSimpleName();
                for (var module : context.modules) module.fail(failure);
                log("Java add-on initialization failed: " + id, failure);
            }
        }
        changed();
    }
    public static List<Context> installed() { return List.copyOf(contexts); }
    public static List<NativeModule> modules() { return registered; }
    public static NativeModule module(String id) { return modules().stream().filter(module -> module.id().equals(id)).findFirst().orElse(null); }
    private static void clientThread() {
        if (!Minecraft.getInstance().isSameThread()) throw new IllegalStateException("Use CompanionApi.execute from background threads");
    }
    private static void changed() { dirty = true; appearanceDirty = true; AddonManager.revision++; }
    private static void log(String message, Throwable error) { System.getLogger("Companion Java API").log(System.Logger.Level.WARNING, message, error); }
    private static void fatal(Throwable failure) {
        if (failure instanceof VirtualMachineError fatal) throw fatal;
    }
    public static void tick() {
        if (!started || stopping) return;
        ticks++;
        for (var module : modules()) {
            module.reconcile();
            if (!module.active()) continue;
            for (var timer : List.copyOf(module.timers)) if (ticks % timer.interval == 0) module.run(timer.callback);
            for (var key : List.copyOf(module.keys)) if (keys.contains(key.code)) module.run(key.callback);
        }
        keys.clear();
        event(CompanionApi.Event.TICK, JsonNull.INSTANCE);
        if (appearanceDirty) { appearanceDirty=false; kiru.swing.ui.InterfaceTheme.apply(); }
        if (dirty && ticks % 40 == 0) save();
    }
    public static boolean interested(String name) {
        try { var event = CompanionApi.Event.valueOf(name.toUpperCase(Locale.ROOT)); return modules().stream().anyMatch(module -> module.active() && module.events.containsKey(event) && !module.events.get(event).isEmpty()); }
        catch (IllegalArgumentException ignored) { return false; }
    }
    public static void event(String name, JsonElement value) {
        try { event(CompanionApi.Event.valueOf(name.toUpperCase(Locale.ROOT)), value); }
        catch (IllegalArgumentException ignored) {}
    }
    private static void event(CompanionApi.Event event, JsonElement value) {
        if (stopping) return;
        for (var module : modules()) for (var callback : List.copyOf(module.events.getOrDefault(event, List.of()))) module.run(() -> callback.accept(value.deepCopy()));
    }
    public static void keyPressed(int key) { if (Minecraft.getInstance().gui.screen() == null && keys.size() < 64) keys.add(key); }
    public static void render(net.minecraft.client.gui.GuiGraphicsExtractor graphics) {
        var frame = new CompanionApi.HudFrame(graphics, graphics.guiWidth(), graphics.guiHeight());
        for (var module : modules()) for (var callback : List.copyOf(module.hud)) module.run(() -> callback.accept(frame));
    }
    private static void save() { writer.submit(preferences.toString()); dirty = false; }
    public static void shutdown() {
        if (stopping) return;
        stopping = true;
        for (var module : modules()) module.deactivate();
        save(); writer.flush();
    }
    public static kiru.swing.ui.UiOptions appearance(kiru.swing.ui.UiOptions base) {
        var result = base;
        for (var module : modules()) if (module.active() && module.appearance != null) {
            if (result == base) result = new Gson().fromJson(new Gson().toJson(base), kiru.swing.ui.UiOptions.class);
            var value = module.appearance;
            if (value.theme() != null) result.theme = kiru.swing.ui.UiOptions.Theme.valueOf(value.theme());
            if (value.layout() != null) result.layout = kiru.swing.ui.UiOptions.Layout.valueOf(value.layout());
            if (value.cardStyle() != null) result.cardStyle = kiru.swing.ui.SurfaceStyle.valueOf(value.cardStyle());
            if (value.accent() != null) result.accent = kiru.swing.ui.UiOptions.hex(value.accent(), result.accent);
        }
        return result;
    }
    public static Map<CompanionApi.HudWidget, CompanionApi.HudPlacement> hudLayout() {
        clientThread();
        var result = new EnumMap<CompanionApi.HudWidget, CompanionApi.HudPlacement>(CompanionApi.HudWidget.class);
        for (var widget : kiru.swing.hud.HudLayout.Widget.values()) {
            var panel = kiru.swing.hud.HudLayout.panel(widget);
            if (panel.positioned) result.put(CompanionApi.HudWidget.valueOf(widget.name()), new CompanionApi.HudPlacement(panel.x,panel.y,panel.scale));
        }
        for (var module : modules()) if (module.active()) result.putAll(module.hudLayout);
        return Map.copyOf(result);
    }
    public static boolean hasHudLayout() {
        var all=modules();
        for(int i=0;i<all.size();i++)if(!all.get(i).hudLayout.isEmpty())return true;
        return false;
    }
    public static kiru.swing.hud.PanelLayout hudPanel(kiru.swing.hud.HudLayout.Widget widget, kiru.swing.hud.PanelLayout base) {
        CompanionApi.HudPlacement placement = null;
        var key = CompanionApi.HudWidget.valueOf(widget.name());
        for (var module : modules()) if (module.active() && module.hudLayout.containsKey(key)) placement = module.hudLayout.get(key);
        if (placement == null) return base;
        var result = new kiru.swing.hud.PanelLayout();
        result.visible=base.visible;result.background=base.background;result.border=base.border;result.rounded=base.rounded;result.opacity=base.opacity;result.style=base.style;
        result.positioned=true;result.x=placement.x();result.y=placement.y();result.scale=placement.scale();
        return result;
    }
    public static final class Context implements CompanionApi {
        public final String id, name, version;
        public String error = "";
        private boolean registering = true;
        private final List<NativeModule> modules = new ArrayList<>();
        private Context(String id, String name, String version) { this.id=id; this.name=name; this.version=version; }
        public int apiVersion() { return VERSION; }
        public String addonId() { return id; }
        public String minecraftVersion() { return kiru.swing.MinecraftTarget.VERSION; }
        public Minecraft client() { return Minecraft.getInstance(); }
        public CompanionApi.Ui ui() { return JavaAddonUi.INSTANCE; }
        public Path configDirectory() { return ROOT.resolve(id); }
        public JsonElement snapshot(Data kind) { clientThread(); return AddonSnapshots.read(Objects.requireNonNull(kind).name().toLowerCase(Locale.ROOT)).deepCopy(); }
        public CompanionApi.Module register(Definition definition) {
            clientThread();
            Objects.requireNonNull(definition);
            if (!registering) throw new IllegalStateException("Register modules inside initialize");
            if (!AddonManifest.identifier(definition.id()) || definition.name() == null || definition.name().isBlank() || definition.name().length() > 100 || definition.description() == null || definition.description().length() > 512) throw new IllegalArgumentException("Invalid module definition");
            if (modules.size() >= 64 || modules.stream().anyMatch(module -> module.definition.id().equals(definition.id()))) throw new IllegalArgumentException("Duplicate module or module limit reached");
            if(definition.iconItem()!=null&&!net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(net.minecraft.resources.Identifier.parse(definition.iconItem())))throw new IllegalArgumentException("Unknown icon item: "+definition.iconItem());
            var module = new NativeModule(this, new Definition(definition.id(), definition.name(), definition.description(), definition.icon() == null ? net.minecraft.world.item.ItemStack.EMPTY : definition.icon().copy(), definition.enabledByDefault(), definition.iconItem()));
            modules.add(module); registered=contexts.stream().flatMap(context -> context.modules.stream()).toList(); changed(); return module;
        }
        public void execute(Runnable callback) {
            Objects.requireNonNull(callback);
            client().execute(() -> { if (!stopping && error.isEmpty()) try { callback.run(); } catch (Throwable failure) { fatal(failure); log("Java add-on task failed: " + id, failure); } });
        }
    }
    private record Timer(int interval, Runnable callback) {}
    private record Key(int code, Runnable callback) {}
    public record Action(String name, String description, Runnable callback) {}

    public static final class NativeModule implements CompanionApi.Module {
        public final Context owner;
        public final CompanionApi.Definition definition;
        public final List<Value<?>> settings = new ArrayList<>();
        public final List<Action> actions = new ArrayList<>();
        private final JsonObject saved, values;
        private boolean enabled, active, transitioning;
        private String error = "";
        private final Map<CompanionApi.Event, List<Consumer<JsonElement>>> events = new EnumMap<>(CompanionApi.Event.class);
        private final List<Timer> timers = new ArrayList<>();
        private final List<Key> keys = new ArrayList<>();
        private final List<Consumer<CompanionApi.HudFrame>> hud = new ArrayList<>();
        private final List<Runnable> enable = new ArrayList<>(), disable = new ArrayList<>();
        private final List<Consumer<CompanionApi.Setting<?>>> settingChanged = new ArrayList<>();
        private CompanionApi.Appearance appearance;
        private Map<CompanionApi.HudWidget, CompanionApi.HudPlacement> hudLayout = Map.of();
        private Screen ownedScreen;
        private long nextNotification;
        private NativeModule(Context owner, CompanionApi.Definition definition) {
            this.owner=owner; this.definition=definition;
            String key = id();
            if (!preferences.has(key) || !preferences.get(key).isJsonObject()) preferences.add(key, new JsonObject());
            saved = preferences.getAsJsonObject(key);
            if(!saved.has("settings")||!saved.get("settings").isJsonObject())saved.add("settings",new JsonObject());
            values=saved.getAsJsonObject("settings");
            enabled = saved.has("enabled") && saved.get("enabled").isJsonPrimitive() && saved.getAsJsonPrimitive("enabled").isBoolean() ? saved.get("enabled").getAsBoolean() : definition.enabledByDefault();
        }
        public String id() { return "java:" + owner.id + ":" + definition.id(); }
        public net.minecraft.world.item.ItemStack icon() {
            if(!definition.icon().isEmpty())return definition.icon();
            return new net.minecraft.world.item.ItemStack(definition.iconItem()==null?net.minecraft.world.item.Items.PAPER:net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse(definition.iconItem())));
        }
        public boolean enabled() { return enabled; }
        public boolean active() { return active && enabled && !stopping && owner.error.isEmpty() && error.isEmpty() && AddonManager.allowed(); }
        public String status() { return !AddonManager.allowed() ? kiru.swing.modules.RemoteModules.reason("addons") : !owner.error.isEmpty() ? owner.error : !error.isEmpty() ? error : active() ? "Actif" : "Désactivé"; }
        public void enabled(boolean value) { clientThread(); enabled=value; saved.addProperty("enabled",value); reconcile(); changed(); kiru.swing.ui.InterfaceTheme.apply(); }
        private void reconcile() {
            boolean desired = enabled && !stopping && owner.error.isEmpty() && error.isEmpty() && AddonManager.allowed() && !owner.registering;
            if (desired == active || transitioning) return;
            if (!desired) { deactivate(); return; }
            active = true; transitioning = true;
            try { for (var callback : List.copyOf(enable)) { run(callback); if (!active()) break; } }
            finally { transitioning = false; }
            if (active && !active()) deactivate();
            appearanceDirty=true; AddonManager.revision++;
        }
        private void deactivate() {
            if (!active) return;
            active = false;
            if (ownedScreen != null && Minecraft.getInstance().gui.screen() == ownedScreen) try { ownedScreen.onClose(); } catch (Throwable failure) { fatal(failure); log("Cannot close Java module screen: " + id(), failure); Minecraft.getInstance().gui.setScreen(null); }
            ownedScreen = null;
            for (var callback : List.copyOf(disable)) try { callback.run(); } catch (Throwable failure) { fatal(failure); log("Java module cleanup failed: " + id(), failure); }
            appearanceDirty=true; AddonManager.revision++;
        }
        private void fail(Throwable failure) { fatal(failure); error="Erreur : " + failure.getClass().getSimpleName(); deactivate(); changed(); log("Java module failed: " + id(), failure); }
        private void run(Runnable callback) { if (active()) try { callback.run(); } catch (Throwable failure) { fail(failure); } }
        private void registration() { clientThread(); if (!owner.registering) throw new IllegalStateException("Define settings and actions inside initialize"); }
        public CompanionApi.Setting<Boolean> toggle(String id, String name, String description, boolean initial) { return setting(id,name,description,CompanionApi.SettingType.BOOLEAN,initial,0,1); }
        public CompanionApi.Setting<Double> number(String id, String name, String description, double initial, double minimum, double maximum) {
            if (!Double.isFinite(minimum) || !Double.isFinite(maximum) || maximum <= minimum) throw new IllegalArgumentException("Invalid setting range");
            return setting(id,name,description,CompanionApi.SettingType.NUMBER,initial,minimum,maximum);
        }
        public CompanionApi.Setting<String> text(String id, String name, String description, String initial) { return setting(id,name,description,CompanionApi.SettingType.TEXT,initial,0,0); }
        private <T> Value<T> setting(String id, String name, String description, CompanionApi.SettingType type, T initial, double min, double max) {
            registration();
            if (!AddonManifest.identifier(id) || name == null || name.isBlank() || description == null || settings.size() >= 64 || settings.stream().anyMatch(value -> value.id().equals(id))) throw new IllegalArgumentException("Invalid or duplicate setting");
            var value = new Value<T>(this,id,name,description,type,initial,min,max); settings.add(value); return value;
        }
        private <T> CompanionApi.Subscription subscribe(List<T> list, T callback) {
            clientThread(); Objects.requireNonNull(callback);
            if (list.size() >= 128) throw new IllegalStateException("Too many subscriptions");
            list.add(callback); return () -> { clientThread(); list.remove(callback); };
        }
        public CompanionApi.Subscription on(CompanionApi.Event event, Consumer<JsonElement> callback) { return subscribe(events.computeIfAbsent(Objects.requireNonNull(event), ignored -> new ArrayList<>()), callback); }
        public CompanionApi.Subscription every(int ticks, Runnable callback) { if (ticks < 1) throw new IllegalArgumentException("Interval must be positive"); return subscribe(timers,new Timer(ticks,Objects.requireNonNull(callback))); }
        public CompanionApi.Subscription hud(Consumer<CompanionApi.HudFrame> callback) { return subscribe(hud,callback); }
        public CompanionApi.Subscription key(String key, Runnable callback) {
            if (key == null || !key.startsWith("key.keyboard.")) throw new IllegalArgumentException("Use a key.keyboard translation key");
            int code=com.mojang.blaze3d.platform.InputConstants.getKey(key).getValue();
            if (code < 0) throw new IllegalArgumentException("Unknown keyboard key");
            return subscribe(keys,new Key(code,Objects.requireNonNull(callback)));
        }
        public CompanionApi.Subscription onEnable(Runnable callback) { return subscribe(enable,callback); }
        public CompanionApi.Subscription onDisable(Runnable callback) { return subscribe(disable,callback); }
        public CompanionApi.Subscription onSettingChanged(Consumer<CompanionApi.Setting<?>> callback) { return subscribe(settingChanged,callback); }
        public void action(String name, String description, Runnable callback) { registration(); actions.add(new Action(Objects.requireNonNull(name),Objects.requireNonNull(description),()->run(Objects.requireNonNull(callback)))); }
        public void openScreen(Supplier<? extends Screen> factory) { clientThread(); if (active()) { var screen=Objects.requireNonNull(factory.get()); ownedScreen=screen; Minecraft.getInstance().gui.setScreen(screen); } }
        public void appearance(CompanionApi.Appearance value) {
            clientThread();
            if(value!=null){
                if(value.theme()!=null)kiru.swing.ui.UiOptions.Theme.valueOf(value.theme());
                if(value.layout()!=null)kiru.swing.ui.UiOptions.Layout.valueOf(value.layout());
                if(value.cardStyle()!=null)kiru.swing.ui.SurfaceStyle.valueOf(value.cardStyle());
                if(value.accent()!=null&&!value.accent().matches("#?[0-9a-fA-F]{6}"))throw new IllegalArgumentException("Use a six-digit RGB accent");
            }
            appearance=value; if(!owner.registering)kiru.swing.ui.InterfaceTheme.apply();
        }
        public void hudLayout(Map<CompanionApi.HudWidget, CompanionApi.HudPlacement> layout) {
            clientThread();
            hudLayout=Map.copyOf(Objects.requireNonNull(layout));
            changed();
        }
        public void notify(String message) {
            clientThread(); var mc=Minecraft.getInstance(); long now=System.currentTimeMillis();
            if(active()&&mc.player!=null&&now>=nextNotification){nextNotification=now+250;mc.player.sendSystemMessage(net.minecraft.network.chat.Component.literal("["+owner.name+"] "+Objects.requireNonNull(message)));}
        }
        public boolean command(String command) {
            clientThread(); var mc=Minecraft.getInstance(); long now=System.currentTimeMillis();
            if(!active()||mc.player==null||command==null||command.isBlank()||command.length()>256||command.chars().anyMatch(Character::isISOControl)||now<nextCommand)return false;
            nextCommand=now+1000;mc.player.connection.sendCommand(command.startsWith("/")?command.substring(1):command);return true;
        }
    }
    public static final class Value<T> implements CompanionApi.Setting<T> {
        private final NativeModule module;
        private final String id,name,description;
        private final CompanionApi.SettingType type;
        private final T initial;
        private T value;
        private final double min,max;
        private Value(NativeModule module,String id,String name,String description,CompanionApi.SettingType type,T initial,double min,double max) {
            this.module=module;this.id=id;this.name=name;this.description=description;this.type=type;this.initial=initial;this.min=min;this.max=max;
            validate(initial);value=initial;
            try { var saved=module.values.get(id); if(saved!=null) { @SuppressWarnings("unchecked") T decoded=(T)switch(type){case BOOLEAN->saved.getAsJsonPrimitive().isBoolean()?saved.getAsBoolean():initial;case NUMBER->saved.getAsJsonPrimitive().isNumber()?saved.getAsDouble():initial;case TEXT->saved.getAsJsonPrimitive().isString()?saved.getAsString():initial;};validate(decoded);value=decoded;} } catch(RuntimeException ignored) {}
        }
        public String id(){return id;} public String name(){return name;} public String description(){return description;} public CompanionApi.SettingType type(){return type;} public T defaultValue(){return initial;} public T get(){return value;} public double minimum(){return min;} public double maximum(){return max;}
        private void validate(T value) { boolean valid=switch(type){case BOOLEAN->value instanceof Boolean;case NUMBER->value instanceof Double number&&Double.isFinite(number)&&number>=min&&number<=max;case TEXT->value instanceof String text&&text.length()<=256;};if(!valid)throw new IllegalArgumentException("Invalid value for "+id); }
        public void set(T value) {
            clientThread();validate(value);if(Objects.equals(this.value,value))return;this.value=value;
            module.values.add(id,new Gson().toJsonTree(value));changed();
            for(var callback:List.copyOf(module.settingChanged))module.run(()->callback.accept(this));
        }
    }
    private JavaAddons() {}
}
