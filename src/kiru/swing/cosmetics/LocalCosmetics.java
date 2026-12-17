package kiru.swing.cosmetics;

import java.util.HashSet;
import java.util.HashMap;
import java.util.Map;
import kiru.swing.modules.ModuleSettings;
import kiru.swing.modules.RemoteModules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.resources.Identifier;

public final class LocalCosmetics {
    record Frame(CosmeticMesh mesh, float[] pose, Identifier texture, float x, float y, float z,
                 float scale, CosmeticAsset.Anchor anchor) {}
    private static final Map<String, CosmeticAsset> assets = new HashMap<>();
    private static final Map<String, String> labels = new HashMap<>();
    private static final HashSet<String> known = new HashSet<>(), missing = new HashSet<>();
    private static double petUntil, petStarted, nextCue;
    private static final WingMotion motion = new WingMotion();
    private static net.minecraft.client.player.LocalPlayer observedPlayer;
    private static net.minecraft.client.multiplayer.ClientLevel observedLevel;
    private static String petClip = "idle";
    private static boolean loaded, cue;
    private static String error = "";

    public static CosmeticSettings settings() {
        if (ModuleSettings.data.localCosmetics == null) ModuleSettings.data.localCosmetics = new CosmeticSettings();
        return ModuleSettings.data.localCosmetics;
    }
    public static boolean enabled() { return settings().enabled; }
    public static void toggle() { settings().enabled = !settings().enabled; ModuleSettings.save(); }
    public static String error() { return error; }

    public static void initialize() {
        if (loaded) return;
        loaded = true;
        // Keep the allowlist, but leave unused geometry compressed in the jar.
        known.addAll(CosmeticSettings.COMPANIONS);
        known.addAll(CosmeticSettings.BELTS);
        for (var slot : CosmeticSettings.Slot.values()) known.addAll(slot.styles);
        for (var wing : CosmeticSettings.WingStyle.values()) known.add(wing.id);
        nextCue = clock() + 20;
    }

    static boolean applies(AvatarRenderState state) {
        var player = Minecraft.getInstance().player;
        return player != null && state.id == player.getId() && !state.isInvisible && !state.isSpectator
            && enabled() && RemoteModules.allowed("localcosmetics") && RemoteModules.allowed("cosmetics");
    }

    public static void react(boolean stretch) {
        settings().sleeping = false;
        startReaction(stretch, clock());
        ModuleSettings.save();
    }

    private static void startReaction(boolean stretch, double time) {
        petClip = stretch ? "stretch" : "curious";
        petStarted = time;
        petUntil = time + (stretch ? 3.6 : 4.8);
        nextCue = petUntil + 20;
    }

    static boolean petReactions(String id) {
        var pet = asset(id);
        return pet != null && pet.duration("sleep") > 0 && pet.duration("curious") > 0 && pet.duration("stretch") > 0;
    }

    static Frame pet(double time) {
        initialize();
        var s = settings();
        if (!s.braise) return null;
        var asset = asset(s.companionStyle);
        if (asset == null) return null;
        if (!petReactions(s.companionStyle)) return asset.frame("idle", time, time, true, s.size);
        if (time >= nextCue && !s.sleeping) {
            cue = !cue;
            startReaction(cue, time);
        }
        boolean reacting = time < petUntil && !s.sleeping;
        String clip = s.sleeping ? "sleep" : reacting ? petClip : "idle";
        return asset.frame(clip, reacting ? time - petStarted : time, time, !reacting, s.size);
    }

    static Frame waist(double time, boolean walking) {
        initialize();
        if (!settings().orrery) return null;
        var asset = asset(settings().beltStyle);
        if (asset == null) return null;
        // The belt has a fitted clasp around the segmented player's torso.
        return asset.frame(walking ? "walk" : "idle", time, time, true, 1);
    }

    static Frame accessory(CosmeticSettings.Slot slot, double time, boolean walking) {
        var asset = accessory(slot);
        if (asset == null) return null;
        return asset.frame(walking && asset.duration("walk") > 0 ? "walk" : "idle", time, time, true, 1);
    }

    static CosmeticAsset accessory(CosmeticSettings.Slot slot) {
        return asset(settings().equipped(slot));
    }

    static String label(String id) {
        if (id == null) return "Aucun";
        initialize();
        if (!known.contains(id)) return id;
        return labels.computeIfAbsent(id, key -> {
            try {
                return CosmeticAsset.manifest(key).get("name").getAsString();
            } catch (Exception failure) {
                unavailable(key, failure);
                return key;
            }
        });
    }

    private static void unavailable(String id, Exception failure) {
        if (!missing.add(id)) return;
        error = "Modèles indisponibles : " + String.join(", ", missing);
        System.getLogger("CompanionCosmetics").log(System.Logger.Level.ERROR, "Could not load " + id, failure);
    }

    static CosmeticAsset asset(String id) {
        if (id == null) return null;
        initialize();
        var cached = assets.get(id);
        if (cached != null || !known.contains(id) || missing.contains(id)) return cached;
        try {
            var result = CosmeticAsset.load(id);
            assets.put(id, result);
            labels.put(id, result.label());
            return result;
        } catch (Exception failure) {
            unavailable(id, failure);
            return null;
        }
    }

    static CosmeticAsset selectedWing() {
        return asset(settings().wingStyle);
    }

    private static CosmeticAsset advanceWings(double time, boolean flying) {
        var s = settings();
        var asset = s.enabled && s.nocturne ? selectedWing() : null;
        motion.select(asset == null ? null : asset.id(), time);
        if (asset != null) {
            var player = Minecraft.getInstance().player;
            motion.advance(time, s.spreadWings(flying, player != null && player.isCrouching()), asset.duration("unfurl"));
        }
        return asset;
    }

    public static boolean hasSignature() {
        var asset = settings().enabled && settings().nocturne ? selectedWing() : null;
        return asset != null && asset.duration("flourish") > 0;
    }

    public static boolean playSignature() {
        var player = Minecraft.getInstance().player;
        if (player == null) return false;
        double now = clock();
        var asset = advanceWings(now, player.isFallFlying());
        return asset != null && motion.trigger(now, asset.duration("unfurl"), asset.duration("flourish"), false);
    }

    public static void tick() {
        var client = Minecraft.getInstance();
        var player = client.player;
        double now = clock();
        if (player != observedPlayer || client.level != observedLevel) {
            motion.select(null, now);
            observedPlayer = player;
            observedLevel = client.level;
        }
        if (player == null) return;
        boolean gliding = player.isFallFlying();
        var asset = advanceWings(now, gliding);
        boolean gameplay = asset != null && client.gui.screen() == null && !player.isSpectator()
            && !player.isPassenger() && RemoteModules.allowed("localcosmetics") && RemoteModules.allowed("cosmetics");
        if (motion.takeoff(gameplay, player.onGround(), gliding, player.getDeltaMovement().y)) {
            motion.trigger(now, asset.duration("unfurl"), asset.duration("flourish"), true);
        }
    }

    static Frame wings(double time, boolean flying) {
        var asset = advanceWings(time, flying);
        if (asset == null) return null;
        var pose = motion.pose(time, asset.duration("unfurl"));
        return asset.frame(pose.clip(), pose.seconds(), time, pose.loop(), settings().size);
    }

    public static double wingDeployment() { return motion.deployment(); }
    public static double signatureFraction() { return motion.signatureFraction(clock()); }
    static boolean signatureBusy() { return motion.busy(clock()); }

    static double clock() { return System.nanoTime() / 1e9; }
    private LocalCosmetics() {}
}
