package kiru.swing.mixin;

import kiru.swing.modules.PickaxeLibrary;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ItemModelResolver.class, remap = false)
public abstract class PickaxeModelMixin {
    @Shadow @Final private ModelManager modelManager;
    @Unique private static final Identifier vector$special = Identifier.parse(kiru.swing.weapons.ButterflyKnife.ID);
    @Inject(method = "appendItemLayers", at = @At("HEAD"), cancellable = true)
    private void kiru$appearance(ItemStackRenderState state, ItemStack stack, ItemDisplayContext context, Level level, ItemOwner owner, int seed, CallbackInfo callback) {
        boolean localHand = (context.firstPerson() || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND
            || context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND) && owner == Minecraft.getInstance().player;
        var explicit = stack.get(net.minecraft.core.component.DataComponents.ITEM_MODEL);
        // Other players, item displays, drops and GUI slots only need special handling
        // if they explicitly reference one of the bundled animated models.
        if (!localHand && (explicit == null || !explicit.getNamespace().equals("kiru_library"))) return;
        var selected = kiru.swing.modules.PlayerPickaxePreview.isCandidate(stack) ? explicit
            : localHand ? PickaxeLibrary.selectedModel(stack) : null;
        var effective = selected == null ? explicit : selected;
        if (effective != null && effective.getPath().startsWith("skins/")
                && kiru.swing.modules.PrismPickaxes.append(state,context,effective)) {
            if (selected != null && !context.firstPerson()) {
                ((kiru.swing.modules.PickaxePoseState)state).kiru$setPickaxePose(kiru.swing.modules.PickaxePose.of(
                    kiru.swing.modules.ModuleSettings.data.appearance,true,context.leftHand()?-1:1));
            }
            callback.cancel();
            return;
        }
        var weaponOverride=selected;
        if((vector$special.equals(weaponOverride) || vector$special.equals(explicit))
                && kiru.swing.weapons.ButterflyKnife.append(state,stack,context,weaponOverride)){
            if(weaponOverride!=null&&!context.firstPerson())((kiru.swing.modules.PickaxePoseState)state).kiru$setPickaxePose(kiru.swing.modules.PickaxePose.of(kiru.swing.modules.ModuleSettings.data.appearance,true,context.leftHand()?-1:1));
            callback.cancel();return;
        }
        if (!localHand) return;
        var appearance=kiru.swing.modules.ModuleSettings.data.appearance;
        if(!context.firstPerson() && appearance.enabled && kiru.swing.modules.RemoteModules.allowed("studio") && PickaxeLibrary.pickaxe(stack)) {
            ((kiru.swing.modules.PickaxePoseState)state).kiru$setPickaxePose(kiru.swing.modules.PickaxePose.of(appearance,true,context==ItemDisplayContext.THIRD_PERSON_LEFT_HAND?-1:1));
        }
        if (selected == null) { return; }
        if (PickaxeLibrary.animated(selected)) {
            var frame = appearance.authoredAnimation ? kiru.swing.imports.CisaillePlayback.sample(selected, context) : new kiru.swing.imports.CisailleAnimation.Frame(0,0);
            stack = stack.copy();
            stack.set(net.minecraft.core.component.DataComponents.CUSTOM_MODEL_DATA,
                new net.minecraft.world.item.component.CustomModelData(java.util.List.of(frame.frame(), frame.cooldown()), java.util.List.of(), java.util.List.of(), java.util.List.of()));
        }
        state.setOversizedInGui(modelManager.getItemProperties(selected).oversizedInGui());
        modelManager.getItemModel(selected).update(state, stack, (ItemModelResolver) (Object) this, context, level instanceof ClientLevel client ? client : null, owner, seed);
        callback.cancel();
    }
}
