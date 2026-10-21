package kiru.swing.imports;

import kiru.swing.modules.PickaxeLibrary;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.phys.HitResult;


public final class CisaillePlayback {
    private static final CisailleAnimation.Playback[] players = {new CisailleAnimation.Playback(), new CisailleAnimation.Playback()};
    private static final String[] models = {"", ""};
    private static Object level;
    private static int lastMiningTick = Integer.MIN_VALUE;
    public static void mining() {
        var mc = Minecraft.getInstance();
        if (mc.player != null) { lastMiningTick = mc.player.tickCount; }
    }
    public static CisailleAnimation.Frame sample(Identifier selected, ItemDisplayContext context) {
        var mc = Minecraft.getInstance();
        boolean left = context == ItemDisplayContext.FIRST_PERSON_LEFT_HAND || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND;
        int hand = left ? 1 : 0;
        if (level != mc.level) {
            level = mc.level; lastMiningTick = Integer.MIN_VALUE;
            for (var player : players) { player.reset(); }
        }
        if (!models[hand].equals(selected.toString())) { models[hand] = selected.toString(); players[hand].reset(); }
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
        boolean main = left == (mc.player.getMainArm() == HumanoidArm.LEFT);
        boolean active = main && mc.gui.screen() == null && !mc.isPaused()
            && ((mc.options.keyAttack.isDown() && mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.BLOCK)
                || (long) mc.player.tickCount - lastMiningTick <= 1
                || kiru.swing.compat.MinecraftAccess.swing(mc.player,partial) > 0);
        return players[hand].sample(mc.player.tickCount + partial, active, PickaxeLibrary.breakFrames(selected));
    }
}
