package kiru.swing.modules;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

public final class AutoTnt {
    private static final float PITCH = 17.7f;
    private static final double SLOPE = Math.tan(Math.toRadians(PITCH));
    private static AutoTnt session;
    private static KeyMapping shortcut;
    private static String status = "À l’arrêt";

    private final LocalPlayer player;
    private final ClientLevel world;
    private final Direction heading;
    private final int originalSlot;
    private final double eyeHeight;
    private BlockPos tip;
    private Vec2 flight = Vec2.ZERO;
    private int selected = -1, missingTicks, stagnant, interval = 2;
    private boolean seed;
    private TntShop shop;
    private TntTrash trash;
    private net.minecraft.world.item.ItemStack spent;

    private AutoTnt(Minecraft mc, BlockHitResult hit) {
        player = mc.player;
        world = mc.level;
        originalSlot = player.getInventory().getSelectedSlot();
        tip = hit.getBlockPos();
        seed = hit.getDirection() == Direction.UP && !world.getBlockState(tip).is(net.minecraft.world.level.block.Blocks.TNT);
        heading = hit.getDirection().getAxis().isHorizontal() ? hit.getDirection().getOpposite() : player.getDirection();
        double rowCenter = tip.getY() + (seed ? 1.5 : .5);
        double cruiseEye = rowCenter + Math.clamp(player.getEyeY() - rowCenter, .83, 1.3);
        eyeHeight = player.onGround() ? Math.max(cruiseEye, player.getEyeY() + .14) : cruiseEye;
    }

    public static void initialize(KeyMapping.Category category) {
        shortcut = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.vector.auto_tnt", InputConstants.UNKNOWN.getValue(), category));
    }

    public static boolean active() { return session != null; }
    public static String status() { return status; }
    public static String binding() { return shortcut.getTranslatedKeyMessage().getString(); }
    public static Vec2 flightInput() { return session == null ? null : session.flight; }

    public static void toggle() {
        var mc = Minecraft.getInstance();
        if (active()) { stop("Pose de TNT arrêtée"); return; }
        if (!RemoteModules.allowed("autotnt") || mc.player == null || mc.gameMode == null || !mc.player.isAlive() || mc.player.isSpectator()) return;
        if (!mc.player.getAbilities().mayfly) { stop("Le serveur doit vous autoriser à voler."); return; }
        var target = mc.player.pick(mc.player.blockInteractionRange(), 1, false);
        if (!(target instanceof BlockHitResult hit) || target.getType() != HitResult.Type.BLOCK || hit.getDirection() == Direction.DOWN) {
            stop("Visez le sol ou le bout de la rangée de TNT."); return;
        }
        if(OreSweep.active()) OreSweep.stop("Pose de TNT activée");
        AutoMining.stop();
        session = new AutoTnt(mc, hit);
        if (mc.player.onGround()) mc.player.jumpFromGround();
        if (!mc.player.getAbilities().flying) {
            mc.player.getAbilities().flying = true;
            mc.player.onUpdateAbilities();
        }
        status = "Pose de TNT démarrée · alignement sur la rangée";
        mc.player.sendOverlayMessage(Component.literal(status));
    }

    public static void stop(String reason) {
        var mc = Minecraft.getInstance();
        if (session != null && session.player == mc.player && session.world == mc.level) {
            if (session.shop != null) session.shop.closeOwned(mc);
            if (mc.player.getInventory().getSelectedSlot() == session.selected) mc.player.getInventory().setSelectedSlot(session.originalSlot);
        }
        session = null;
        status = reason;
        if (mc.player != null) mc.player.sendOverlayMessage(Component.literal(reason));
    }

    public static void tick() {
        var mc = Minecraft.getInstance();
        while (shortcut != null && shortcut.consumeClick()) if (active() || mc.gui.screen() == null) toggle();
        if (session == null) return;
        if (session.world != mc.level || session.player != mc.player || mc.gameMode == null || !mc.player.isAlive()
                || mc.player.isSpectator() || !mc.player.getAbilities().flying || !RemoteModules.allowed("autotnt")) {
            stop("Pose interrompue · vol ou session terminé"); return;
        }
        if (!mc.isPaused()) session.advance(mc);
    }

    public static void actionBar(String line) {
        if (session != null && session.shop == null && TntSupplies.durability(line) == 0) {
            var held = session.player.getMainHandItem();
            if (TntSupplies.placer(held)) session.spent = held;
        }
    }

    private boolean usable(net.minecraft.world.item.ItemStack stack) {
        return stack != spent && TntSupplies.usable(stack);
    }

    private int toolSlot() {
        var inv = player.getInventory();
        if (usable(player.getMainHandItem())) return inv.getSelectedSlot();
        for (int i = 0; i < 36; i++) if (usable(inv.getItem(i))) return i;
        return -1;
    }

    private final boolean[] suppliedBox = new boolean[36];
    private int emptySlot = -1, loadedBoxes, beforePurchase;
    private boolean replacing;

    private boolean scanSupplies() {
        int count = 0;
        loadedBoxes = 0;
        if (emptySlot >= 0 && !TntSupplies.emptyTntBox(player.getInventory().getItem(emptySlot))) {
            suppliedBox[emptySlot] = false;
            emptySlot = -1;
            missingTicks = 0;
        }
        for (int i = 0; i < 36; i++) {
            var stack = player.getInventory().getItem(i);
            int amount = TntSupplies.ammunition(stack);
            count += amount;
            boolean loaded = amount > 0 && kiru.swing.ui.ShulkerPreview.shulker(stack);
            if (loaded && amount >= 3) loadedBoxes++;
            // Keep a second depletion pending while the first box is being replaced.
            if (suppliedBox[i] && !loaded && TntSupplies.emptyTntBox(stack)) {
                if (emptySlot < 0) emptySlot = i;
            } else suppliedBox[i] = loaded;
        }
        return count >= 3;
    }

    private void advance(Minecraft mc) {
        var inv = player.getInventory();
        player.setYRot(heading.toYRot());
        player.setSprinting(false);
        steer(0, 0);
        // Continuous vertical control avoids repeated jump taps toggling vanilla flight off.
        var motion = player.getDeltaMovement();
        double climb = Math.min(.35, player.getAbilities().getFlyingSpeed() * 3);
        double heightError = eyeHeight - player.getEyeY();
        player.setDeltaMovement(motion.x, Math.clamp(heightError * .35, -climb, climb), motion.z);
        if (player.position().distanceToSqr(Vec3.atCenterOf(tip)) > 100) { stop("La rangée est hors de portée."); return; }
        if (trash != null) {
            status = "Poubelle · shulkers de TNT vides";
            String error = trash.tick(mc);
            if (!error.isEmpty()) stop(error);
            else if (trash.finished) {
                trash = null;
                replacing = true;
                suppliedBox[emptySlot] = false;
                emptySlot = -1;
            }
            return;
        }
        int slot = toolSlot();
        boolean ammo = scanSupplies();
        if (shop != null) {
            if (shop.requested == TntSupplies.Product.PLACER ? slot >= 0 : loadedBoxes > beforePurchase) {
                if (shop.requested == TntSupplies.Product.SHULKER) replacing = false;
                shop.closeOwned(mc);
                shop = null;
                missingTicks = 0;
            } else {
                status = shop.status();
                String error = shop.tick(mc);
                if (!error.isEmpty()) stop(error);
                return;
            }
        }
        if (slot < 0 || !ammo || emptySlot >= 0 || replacing) {
            if (++missingTicks < 10) return; // Give server inventory updates time to arrive.
            if (player.containerMenu != player.inventoryMenu || mc.gui.screen() != null) {
                status = "Fermez le menu pour ouvrir la boutique"; return;
            }
            if (!player.inventoryMenu.getCarried().isEmpty()) { status = "Libérez le curseur pour continuer"; return; }
            if (!replacing) {
                // Starting with no usable supply: reclaim just one verified empty box.
                if (!ammo && emptySlot < 0) {
                    for (int i = 0; i < 36; i++) {
                        if (TntSupplies.emptyTntBox(inv.getItem(i))) { emptySlot = i; break; }
                    }
                }
                if (emptySlot >= 0) {
                    trash = new TntTrash(mc, emptySlot);
                    return;
                }
            }
            if (inv.getFreeSlot() < 0) { stop("Libérez une case pour la livraison de la boutique."); return; }
            beforePurchase = loadedBoxes;
            shop = new TntShop(mc, slot < 0 && !replacing ? TntSupplies.Product.PLACER : TntSupplies.Product.SHULKER);
            return;
        }
        missingTicks = 0;
        if (slot >= 9) {
            if (player.containerMenu != player.inventoryMenu || !player.inventoryMenu.getCarried().isEmpty()) {
                status = "Fermez le conteneur pour équiper le poseur"; return;
            }
            mc.gameMode.handleContainerInput(player.inventoryMenu.containerId, slot, inv.getSelectedSlot(), ContainerInput.SWAP, player);
            return;
        }
        selected = slot;
        inv.setSelectedSlot(slot);
        if (seed && !world.getBlockState(tip.above()).isAir()) {
            tip = tip.above(); seed = false; stagnant = 0; interval = 0;
        } else if (!seed && !world.getBlockState(tip.relative(heading.getOpposite())).isAir()) {
            var next = tip.relative(heading.getOpposite());
            if (!world.getBlockState(next).is(net.minecraft.world.level.block.Blocks.TNT)) {
                stop("Obstacle au bout de la rangée"); return;
            }
            tip = next;
            stagnant = 0;
            interval = 0;
        }
        var center = Vec3.atCenterOf(tip);
        double dx = heading.getStepX(), dz = heading.getStepZ();
        double faceHeight = seed ? tip.getY() + 1.0 : center.y;
        double distance = Math.clamp(seed ? 3 : (eyeHeight - faceHeight) / SLOPE, .9, player.blockInteractionRange() - .5);
        double offset = distance + (seed ? 0 : .5);
        double errorX = center.x - dx * offset - player.getX();
        double errorZ = center.z - dz * offset - player.getZ();
        double ahead = dx * (center.x - player.getX()) + dz * (center.z - player.getZ());
        player.setXRot(seed ? (float)Math.toDegrees(Math.atan2(player.getEyeY() - faceHeight, Math.max(.1, ahead))) : PITCH);
        steer(errorX, errorZ);
        status = seed ? "Pose de la première rangée" : "Pose en ligne droite";
        if (++stagnant > 160) { stop("La rangée n’avance plus. Vérifiez le passage et les réserves de TNT."); return; }
        if (interval > 0) { interval--; return; }
        var hit = player.pick(player.blockInteractionRange(), 1, false);
        if (!(hit instanceof BlockHitResult block) || hit.getType() != HitResult.Type.BLOCK || !block.getBlockPos().equals(tip)
                || block.getDirection() != (seed ? Direction.UP : heading.getOpposite())
                || Math.abs(dz * errorX - dx * errorZ) > .18 || Math.abs(heightError) > .35) return;
        mc.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, block);
        kiru.swing.compat.MinecraftAccess.swingMainHand(player);
        interval = 4;
    }

    private void steer(double errorX, double errorZ) {
        var velocity = player.getDeltaMovement();
        double acceleration = Math.max(.001, player.getAbilities().getFlyingSpeed());
        double x = (Math.clamp(.45 * errorX, -.54, .54) - velocity.x) / acceleration;
        double z = (Math.clamp(.45 * errorZ, -.54, .54) - velocity.z) / acceleration;
        double norm = Math.max(1, Math.hypot(x, z));
        int dx = heading.getStepX(), dz = heading.getStepZ();
        flight = new Vec2((float)((x * dz - z * dx) / norm), (float)((x * dx + z * dz) / norm));
    }
}
