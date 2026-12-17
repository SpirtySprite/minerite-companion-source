package kiru.swing.mixin;

import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessageSource;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MessageSignature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ChatComponent.class, remap = false)
public abstract class AddonChatMixin {
    @Inject(method = "addMessage", at = @At("HEAD"))
    private void companion$addonChat(Component message, MessageSignature signature, GuiMessageSource source, GuiMessageTag tag, CallbackInfo callback) {
        String text=message.getString();
        if(source==GuiMessageSource.SYSTEM_SERVER)kiru.swing.modules.ChunkAtlas.message(message,text);
        kiru.swing.addons.AddonManager.message("chat", text);
    }
}
