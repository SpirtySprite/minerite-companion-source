package kiru.swing.modules;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import kiru.swing.alerts.BlockCatalog;
import kiru.swing.modules.mining.MiningTerrain;
import kiru.swing.modules.mining.MiningAim;
import kiru.swing.modules.mining.SweepPilot;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

public final class OreSweep implements SweepPilot.View {
    private static final Direction[] FACES = Direction.values();
    private static KeyMapping shortcut;
    private static OreSweep session;
    private static String lastStatus = "À l’arrêt";

    private final LocalPlayer player;
    private final ClientLevel world;
    private final int slot;
    private final Set<String> selected;
    private final List<BlockCatalog.Entry> catalog;
    private final IdentityHashMap<BlockState, Boolean> matches = new IdentityHashMap<>();
    private final SweepPilot pilot;
    private final int grappleRange;
    private static long lastCast;
    private boolean driving;
    private float fromYaw, fromPitch;

    private OreSweep(Minecraft mc, OreSweepSettings settings) {
        world = mc.level;
        player = mc.player;
        grappleRange = settings.grapple ? settings.grappleRange : 0;
        slot = player.getInventory().getSelectedSlot();
        selected = Set.copyOf(settings.selected);
        catalog = BlockCatalog.entries;
        pilot = new SweepPilot(this, player.getEyePosition(), player.getDirection(), settings.radius, grappleRange > 0);
    }

    public static void initialize(KeyMapping.Category category) {
        shortcut = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.vector.ore_sweep", InputConstants.UNKNOWN.getValue(), category));
    }

    public static String binding() { return shortcut == null || shortcut.isUnbound() ? "Sans touche" : shortcut.getTranslatedKeyMessage().getString(); }
    public static boolean active() { return session != null; }
    public static boolean driving() { return session != null && session.driving; }
    public static String status() {
        return session == null ? lastStatus : session.summary(session.driving ? session.pilot.status() : "En pause");
    }

    private String summary(String message) {
        int count = pilot.confirmed();
        return message + " · " + count + (count > 1 ? " cibles confirmées" : " cible confirmée")
                + (pilot.unresolved() == 0 ? "" : " · À vérifier : " + pilot.unresolved());
    }

    private static String issue(Minecraft mc) {
        var player = mc.player;
        if (!RemoteModules.allowed("oresweep")) return "Collecte désactivée";
        if (player == null || mc.level == null || mc.gameMode == null || !player.isAlive()
                || player.isPassenger() || player.isSpectator() || player != mc.getCameraEntity()) return "Rejoignez une mine";
        if (!player.getAbilities().flying) return "Activez /fly et décollez avant la collecte";
        if (!player.getMainHandItem().is(ItemTags.PICKAXES)) return "Tenez une pioche en main";
        return null;
    }

    public static void toggle() {
        if (active()) { stop("Collecte arrêtée"); return; }
        var mc = Minecraft.getInstance();
        String issue = issue(mc);
        if (issue != null) { stop(issue); return; }
        var settings = ModuleSettings.data.oreSweep;
        BlockCatalog.ensureCurrent();
        if (BlockCatalog.entries.stream().noneMatch(entry -> settings.selected.contains(entry.key()))) {
            stop("Choisissez au moins un minerai disponible");
            return;
        }
        if (AutoMining.active()) AutoMining.stop();
        if (AutoTnt.active()) AutoTnt.stop("Collecte en tunnel activée");
        session = new OreSweep(mc, settings);
        mc.player.sendOverlayMessage(Component.literal("Collecte en tunnel · déplacez-vous pour arrêter"));
    }

    public static void stop(String reason) {
        var mc = Minecraft.getInstance();
        if (session != null) {
            if (session.driving && session.player == mc.player && session.world == mc.level && mc.gameMode != null)
                mc.gameMode.stopDestroyBlock();
            reason = session.summary(reason);
        }
        session = null;
        lastStatus = reason;
        if (mc.player != null) mc.player.sendOverlayMessage(Component.literal(reason));
    }

    public static void tick() {
        while (shortcut != null && shortcut.consumeClick()) {
            var mc = Minecraft.getInstance();
            if (active() || mc.isWindowActive() && mc.gui.screen() == null) toggle();
        }
        if (session != null) session.advance(Minecraft.getInstance());
    }

    private void advance(Minecraft mc) {
        if (world != mc.level || player != mc.player) { stop("Monde modifié"); return; }
        String issue = issue(mc);
        if (issue != null) { stop(issue); return; }
        if (slot != player.getInventory().getSelectedSlot()) { stop("Changement de pioche"); return; }
        if (catalog != BlockCatalog.entries) { stop("Liste des minerais actualisée"); return; }
        if (mc.gui.overlay() != null || mc.isPaused()) {
            if (driving) mc.gameMode.stopDestroyBlock();
            driving = false;
            return;
        }
        var keys = mc.options;
        // Menu clicks and chat keystrokes belong to the screen, not to the pilot.
        boolean gameplay = mc.gui.screen() == null && mc.isWindowActive() && mc.mouseHandler.isMouseGrabbed();
        if (gameplay && (keys.keyUp.isDown() || keys.keyDown.isDown() || keys.keyLeft.isDown() || keys.keyRight.isDown()
                || keys.keyJump.isDown() || keys.keyShift.isDown() || keys.keyAttack.isDown() || keys.keyUse.isDown()
                || (grappleRange == 0 && player.isUsingItem()))) {
            stop("Contrôle manuel");
            return;
        }
        driving = true;
        fromYaw = player.getYRot();
        fromPitch = player.getXRot();
        if (!pilot.tick(player.getEyePosition(), player.getDeltaMovement(), fromYaw, fromPitch,
                grappleRange > 0 ? grappleRange : player.blockInteractionRange(), player.getAbilities().getFlyingSpeed())) {
            stop(pilot.status());
            return;
        }
        player.setYRot(pilot.motion().yaw);
        player.setXRot(pilot.motion().pitch);
    }

    public static Vec2 flightInput() { return session.pilot.motion().movement; }

    // LocalPlayer normally returns the latest mouse angle without interpolating between game ticks.
    public static float view(net.minecraft.client.Camera camera, float original, float partialTick, boolean yaw) {
        if (!driving() || camera.entity() != session.player || camera != Minecraft.getInstance().gameRenderer.mainCamera()) return original;
        float start = yaw ? session.fromYaw : session.fromPitch;
        float delta = yaw ? MiningAim.wrap(original - start) : original - start;
        return start + delta * Math.clamp(partialTick, 0f, 1f);
    }

    public static boolean movement(KeyMapping key) {
        var keys = Minecraft.getInstance().options;
        int vertical = session.pilot.motion().vertical;
        return key == keys.keyJump && vertical > 0 || key == keys.keyShift && vertical < 0;
    }

    // Invoked at vanilla continueAttack after Minecraft has picked the block for this tick.
    public static boolean shouldMine() {
        return driving() && ready() && (session.pilot.usePickaxe(session.player.getBoundingBox()) || session.pilot.tryNormalBreak())
                && session.onTarget(Minecraft.getInstance().hitResult, session.player.blockInteractionRange());
    }

    private static boolean ready() {
        if (!session.pilot.attacking()) return false;
        var mc = Minecraft.getInstance();
        if (mc.isPaused() || mc.gui.overlay() != null || mc.player != session.player || mc.level != session.world
                || mc.player.isUsingItem() || mc.player.getInventory().getSelectedSlot() != session.slot
                || !mc.player.getMainHandItem().is(ItemTags.PICKAXES) || !mc.player.getAbilities().flying
                || mc.hitResult == null || mc.hitResult.getType() == HitResult.Type.ENTITY) return false;
        return true;
    }

    public static boolean castReady() {
        if (!driving() || session.grappleRange == 0 || !ready()
                || session.pilot.usePickaxe(session.player.getBoundingBox())) return false;
        var mc = Minecraft.getInstance();
        var player = mc.player;
        long now = System.nanoTime();
        if (session.pilot.tryNormalBreak() && session.onTarget(mc.hitResult, player.blockInteractionRange())) return false;
        if (!SweepPilot.cooled(lastCast, now) || mc.gameMode.isDestroying() || player.isHandsBusy()
                || player.getCooldowns().isOnCooldown(player.getMainHandItem())) return false;
        // Check the ability ray separately. Vanilla still receives its original hit result.
        if (!session.onTarget(player.pick(session.grappleRange, 1, false), session.grappleRange)) return false;
        if (mc.hitResult.getType() == HitResult.Type.BLOCK && !session.onTarget(mc.hitResult, session.grappleRange)) return false;
        BlockPos target = session.pilot.target();
        if (session.pilot.castsExhausted()) {
            session.pilot.failedCast();
            return false;
        }
        session.pilot.cast(target);
        lastCast = now;
        return true;
    }

    private boolean onTarget(HitResult result, double reach) {
        if (!(result instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return false;
        return hit.getBlockPos().equals(pilot.target()) && selected(hit.getBlockPos())
                && player.getEyePosition().distanceToSqr(hit.getLocation()) <= reach * reach;
    }

    public static void attempt(BlockPos pos) {
        if (driving()) session.pilot.attempt(pos);
    }

    public static void update(ClientLevel level, BlockPos pos, BlockState replacement) {
        if (session != null && session.world == level && session.pilot.tracks(pos))
            session.pilot.update(pos, !session.matches(replacement));
    }

    private boolean matches(BlockState state) {
        if (state.isAir()) return false;
        Boolean known = matches.get(state);
        if (known != null) return known;
        boolean result = false;
        for (var entry : BlockCatalog.at(state)) {
            if (selected.contains(entry.key())) { result = true; break; }
        }
        matches.put(state, result);
        return result;
    }

    @Override public boolean loaded(BlockPos pos) {
        return MiningTerrain.loaded(Minecraft.getInstance(), pos);
    }

    @Override public boolean selected(BlockPos pos) {
        return matches(world.getBlockState(pos));
    }

    @Override public boolean scanColumn(BlockPos.MutableBlockPos pos, int bottom, int top, List<BlockPos> ores) {
        int x = pos.getX(), z = pos.getZ();
        var chunk = world.getChunkSource().getChunk(x >> 4, z >> 4, ChunkStatus.FULL, false);
        if (chunk == null) return false;
        var sections = chunk.getSections();
        for (int base = bottom & ~15; base <= top; base += 16) {
            int index = world.getSectionIndex(base);
            if (index < 0 || index >= sections.length || sections[index].hasOnlyAir()) continue;
            var section = sections[index];
            int end = Math.min(base + 15, top);
            for (int y = Math.max(bottom, base); y <= end; y++) {
                if (matches(section.getBlockState(x & 15, y & 15, z & 15)) && exposed(pos.set(x, y, z))) {
                    ores.add(pos.immutable());
                }
            }
        }
        return true;
    }

    @Override public boolean exposed(BlockPos pos) {
        for (var face : FACES) {
            var neighbour = pos.relative(face);
            if (world.hasChunkAt(neighbour) && !world.getBlockState(neighbour).canOcclude()) return true;
        }
        return false;
    }

    @Override public boolean visible(BlockPos pos, Vec3 point) {
        var hit = world.clip(new ClipContext(player.getEyePosition(), point, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        return hit.getType() == HitResult.Type.BLOCK && pos.equals(hit.getBlockPos());
    }

    @Override public boolean clear(Vec3 offset, Vec3 travel) {
        var space = player.getBoundingBox().move(offset).expandTowards(travel);
        return world.noCollision(player, space);
    }
}
