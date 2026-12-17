package kiru.swing.mixin;

import kiru.swing.modules.QuietTnt;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value=SoundEngine.class,remap=false)
public abstract class QuietSoundMixin {
    @Inject(method="play(Lnet/minecraft/client/resources/sounds/SoundInstance;)Lnet/minecraft/client/sounds/SoundEngine$PlayResult;",at=@At("HEAD"),cancellable=true)
    private void vector$mute(SoundInstance sound,CallbackInfoReturnable<SoundEngine.PlayResult> ci){
        if(QuietTnt.mute(sound.getIdentifier()))ci.setReturnValue(SoundEngine.PlayResult.NOT_STARTED);
    }
}
