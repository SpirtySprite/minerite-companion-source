package kiru.swing.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import kiru.swing.ChopMotion;
import kiru.swing.MineriteCompanion;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.DataComponentType;
import java.util.Objects;
import java.util.stream.Stream;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ItemInHandRenderer.class, remap = false)
public abstract class ItemInHandRendererMixin {
    @Unique private boolean kiru$eternalInHand;
    @Unique private boolean kiru$authoredAnimation;
    @Unique private int kiru$previousSlot = -1;
    @Unique private boolean kiru$sameSlot;

    @Inject(method = "tick", at = @At("HEAD"))
    private void kiru$trackSlot(CallbackInfo callback) {
        var player = Minecraft.getInstance().player;
        if (player == null) {
            kiru$previousSlot = -1;
            kiru$sameSlot = false;
            return;
        }
        int slot = player.getInventory().getSelectedSlot();
        kiru$sameSlot = slot == kiru$previousSlot;
        kiru$previousSlot = slot;
    }

    @Inject(method = "shouldInstantlyReplaceVisibleItem", at = @At("HEAD"), cancellable = true)
    private void kiru$skipMetadataDip(ItemStack previous, ItemStack updated, CallbackInfoReturnable<Boolean> callback) {
        if (!kiru$sameSlot || previous.isEmpty() || updated.isEmpty()) { return; }
        if (ItemStack.isSameItem(previous, updated) && previous.getCount() == updated.getCount()
                && Stream.concat(previous.getComponents().keySet().stream(), updated.getComponents().keySet().stream())
                .allMatch(component -> kiru$isMetadata(component) || Objects.equals(previous.get(component), updated.get(component)))) {
            callback.setReturnValue(true);
        }
    }

    @Unique
    private static boolean kiru$isMetadata(DataComponentType<?> component) {
        return component == DataComponents.LORE || component == DataComponents.CUSTOM_NAME
                || component == DataComponents.ITEM_NAME || component == DataComponents.CUSTOM_DATA
                || component == DataComponents.DAMAGE || component == DataComponents.REPAIR_COST;
    }

    @Inject(method = "submitArmWithItem", at = @At("HEAD"))
    private void kiru$capture(AbstractClientPlayer player, float partialTick, float pitch, InteractionHand hand,
                              float swingProgress, ItemStack stack, float equippedProgress, PoseStack poses,
                              SubmitNodeCollector collector, int light, CallbackInfo callback) {
        kiru$eternalInHand = kiru.swing.modules.AppearanceMotion.custom(stack);
        kiru$authoredAnimation = kiru.swing.modules.PickaxeLibrary.authoredAnimation(stack);
    }

    @Inject(method = "submitArmWithItem", at = @At("RETURN"))
    private void kiru$release(AbstractClientPlayer player, float partialTick, float pitch, InteractionHand hand,
                              float swingProgress, ItemStack stack, float equippedProgress, PoseStack poses,
                              SubmitNodeCollector collector, int light, CallbackInfo callback) {
        kiru$eternalInHand = false;
        kiru$authoredAnimation = false;
    }

    @Inject(method = "swingArm", at = @At("HEAD"), cancellable = true)
    private void kiru$chop(float progress, PoseStack poses, int armSign, HumanoidArm arm, CallbackInfo callback) {
        if (kiru$authoredAnimation) { callback.cancel(); return; }
        if (!kiru$eternalInHand) { return; }
        var motion = kiru.swing.modules.AppearanceMotion.motion(progress, armSign);
        poses.translate((float) motion.x(), (float) motion.y(), (float) motion.z());
        poses.mulPose(Axis.XP.rotationDegrees((float) motion.pitch()));
        poses.mulPose(Axis.YP.rotationDegrees((float) motion.yaw()));
        poses.mulPose(Axis.ZP.rotationDegrees((float) motion.roll()));
        callback.cancel();
    }

    @Inject(method = "submitArmWithItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)V"))
    private void kiru$handAppearance(AbstractClientPlayer player, float partialTick, float pitch, InteractionHand hand,
                                    float swingProgress, ItemStack stack, float equippedProgress, PoseStack poses,
                                    SubmitNodeCollector collector, int light, CallbackInfo callback) {
        var settings = kiru.swing.modules.ModuleSettings.data.appearance;
        if (!kiru.swing.modules.RemoteModules.allowed("studio") || !settings.enabled || !kiru.swing.modules.PickaxeLibrary.pickaxe(stack)) { return; }
        var arm = hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        kiru.swing.modules.PickaxeTransforms.apply(poses,kiru.swing.modules.PickaxePose.of(settings,false,arm==HumanoidArm.RIGHT?1:-1));
    }
}
