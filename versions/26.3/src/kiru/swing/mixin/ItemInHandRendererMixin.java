package kiru.swing.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = FirstPersonHandsAndItemsRenderer.class, remap = false)
public abstract class ItemInHandRendererMixin {
    @Unique private boolean kiru$eternalInHand;
    @Unique private boolean kiru$authoredAnimation;

    @Inject(method = "submitArmWithItem", at = @At("HEAD"))
    private void kiru$capture(net.minecraft.client.renderer.state.level.PlayerRenderState playerState, net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState handsState, float partialTick, float pitch, InteractionHand hand,
                              float swingProgress, ItemStack stack, float equippedProgress, PoseStack poses,
                              SubmitNodeCollector collector, int light, CallbackInfo callback) {
        kiru$eternalInHand = kiru.swing.modules.AppearanceMotion.custom(stack);
        kiru$authoredAnimation = kiru.swing.modules.PickaxeLibrary.authoredAnimation(stack);
    }

    @Inject(method = "submitArmWithItem", at = @At("RETURN"))
    private void kiru$release(net.minecraft.client.renderer.state.level.PlayerRenderState playerState, net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState handsState, float partialTick, float pitch, InteractionHand hand,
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
        poses.rotate(Axis.XP.rotationDegrees((float) motion.pitch()));
        poses.rotate(Axis.YP.rotationDegrees((float) motion.yaw()));
        poses.rotate(Axis.ZP.rotationDegrees((float) motion.roll()));
        callback.cancel();
    }

    @Inject(method = "submitArmWithItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"))
    private void kiru$handAppearance(net.minecraft.client.renderer.state.level.PlayerRenderState playerState, net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState handsState, float partialTick, float pitch, InteractionHand hand,
                                    float swingProgress, ItemStack stack, float equippedProgress, PoseStack poses,
                                    SubmitNodeCollector collector, int light, CallbackInfo callback) {
        var player=Minecraft.getInstance().player;if(player==null)return;
        var settings = kiru.swing.modules.ModuleSettings.data.appearance;
        if (!kiru.swing.modules.RemoteModules.allowed("studio") || !settings.enabled || !kiru.swing.modules.PickaxeLibrary.pickaxe(stack)) { return; }
        var arm = hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        kiru.swing.modules.PickaxeTransforms.apply(poses,kiru.swing.modules.PickaxePose.of(settings,false,arm==HumanoidArm.RIGHT?1:-1));
    }
}
