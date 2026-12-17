package kiru.swing.mixin;

import kiru.swing.ui.ClientSkin;

import kiru.swing.hud.UiTheme;
import kiru.swing.menus.AuctionSellPrice;
import kiru.swing.modules.ModuleSettings;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ChatScreen.class, remap = false)
public abstract class ChatInputAppearanceMixin extends Screen {
    @Shadow protected EditBox input;
    protected ChatInputAppearanceMixin(Component title) { super(title); }
    @Inject(method = "onEdited", at = @At("TAIL"))
    private void kiru$priceHint(String text, CallbackInfo callback) {
        if (!text.regionMatches(true, 0, "/ah", 0, 3)) return;
        var server = minecraft.getCurrentServer();
        if (server == null) return;
        var hint = AuctionSellPrice.hint(text, server.ip);
        if (hint != null) input.setSuggestion(hint);
    }

    // Only change the argument of the existing send. Keep chat history and normal messages intact.
    @ModifyArg(method = "handleChatInput", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/multiplayer/ClientPacketListener;sendCommand(Ljava/lang/String;)V"), index = 0)
    private String kiru$auctionPrice(String command) {
        // Only a command submitted in chat can request a sign here. Background commands
        // from modules also call ClientPacketListener.sendCommand during server joins.
        kiru.swing.modules.JoinScreenGuard.ACTIVE.request(System.nanoTime());
        var server = minecraft.getCurrentServer();
        return server == null ? command : AuctionSellPrice.expand(command, server.ip);
    }

    private int composerWidth() {
        return kiru.swing.hud.ChatVisualRules.composerWidth(width,
                net.minecraft.client.gui.components.ChatComponent.getWidth(minecraft.options.chatWidth().get()), minecraft.options.chatScale().get());
    }
    @Inject(method = "init", at = @At("RETURN"))
    private void kiru$inputLayout(CallbackInfo callback) {
        if (!kiru.swing.modules.RemoteModules.chat()) { return; }
        input.setX(38); input.setY(height - 24); input.setWidth(Math.max(40, composerWidth() - 92));
        input.setTextColor(UiTheme.TEXT); input.setTextShadow(false);
        input.setHint(kiru.swing.i18n.FrenchUI.component("Message or /command"));
    }
    @ModifyArg(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V"), index = 4, require = 0)
    private int kiru$inputBackground(int color) {
        return kiru.swing.modules.RemoteModules.chat() ? 0 : color;
    }
    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void kiru$inputBar(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick, CallbackInfo callback) {
        if (!kiru.swing.modules.RemoteModules.chat()) { return; }
        float opening=kiru.swing.hud.ChatMotion.controls();
        float opacity=(float)ModuleSettings.data.chatStyle.opacity*opening;
        int w=composerWidth(),right=8+w;boolean command=input.getValue().startsWith("/");
        UiTheme.rounded(g,8,height-32,w,28,UiTheme.alpha(0x50000000,opacity));
        UiTheme.rounded(g,8,height-35,w,28,UiTheme.alpha(UiTheme.LINE,opacity));
        UiTheme.rounded(g,9,height-34,w-2,26,UiTheme.alpha(ClientSkin.CANVAS,opacity));
        UiTheme.title(g,font,command?"/":">",21,height-25,1,UiTheme.alpha(UiTheme.MUTED,opening));
        g.fill(32,height-29,33,height-13,UiTheme.alpha(UiTheme.LINE,opacity));
        UiTheme.rounded(g,right-47,height-29,37,16,UiTheme.alpha(ClientSkin.RAISED,opacity));
        UiTheme.title(g,font,"Enter",right-40,height-24,.8f,UiTheme.alpha(UiTheme.MUTED,opening));

    }
}
