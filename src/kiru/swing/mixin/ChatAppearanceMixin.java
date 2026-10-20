package kiru.swing.mixin;

import java.util.List;
import kiru.swing.hud.ChatVisualRules;
import kiru.swing.hud.UiTheme;
import kiru.swing.modules.ModuleSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ChatComponent.class, remap = false)
public abstract class ChatAppearanceMixin {
    @Shadow @Final private List<GuiMessage.Line> trimmedMessages;
    @Shadow private int chatScrollbarPos;
    @Shadow private int getWidth() { throw new AssertionError(); }
    @Shadow private double getScale() { throw new AssertionError(); }
    @Shadow private int getLineHeight() { throw new AssertionError(); }
    @Shadow public abstract int getLinesPerPage();

    @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;IIILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;Z)V", at = @At("HEAD"))
    private void kiru$chatPanel(GuiGraphicsExtractor g, Font font, int ticks, int mx, int my, ChatComponent.DisplayMode mode, boolean insertion, CallbackInfo callback) {
        if(!kiru.swing.modules.RemoteModules.chat()||Minecraft.getInstance().gui.hud.isHidden())return;
        kiru.swing.hud.ChatFeedRenderer.draw(g,font,trimmedMessages,chatScrollbarPos,getLinesPerPage(),getLineHeight(),(int)Math.ceil(getWidth()/getScale()),(float)getScale(),ticks,mx,my,mode.foreground);
    }


    @ModifyConstant(method = "lambda$extractRenderState$0", constant = @Constant(floatValue = 4f))
    private static float kiru$chatInset(float original) { return kiru.swing.modules.RemoteModules.chat() ? 20 : original; }

    @ModifyArg(method = "lambda$extractRenderState$1", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;fill(IIIII)V"), index = 4)
    private static int kiru$unifiedBackground(int original) { return kiru.swing.modules.RemoteModules.chat() ? 0 : original; }

    @ModifyVariable(method = "extractRenderState(Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;IILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;)V", at = @At("STORE"), ordinal = 0)
    private double kiru$comfortableSpacing(double spacing) {
        return kiru.swing.modules.RemoteModules.chat() ? ChatVisualRules.spacing(spacing, ModuleSettings.data.chatStyle.lineHeight) : spacing;
    }

    @Inject(method = "getLineHeight", at = @At("RETURN"), cancellable = true)
    private void kiru$matchingHitRegions(CallbackInfoReturnable<Integer> callback) {
        if (kiru.swing.modules.RemoteModules.chat()) { callback.setReturnValue(ChatVisualRules.lineHeight(callback.getReturnValue(), ModuleSettings.data.chatStyle.lineHeight)); }
    }

    @Inject(method = "getWidth()I", at = @At("RETURN"), cancellable = true)
    private void kiru$fitChatToViewport(CallbackInfoReturnable<Integer> callback) {
        var mc = Minecraft.getInstance();
        if (kiru.swing.modules.RemoteModules.chat() && mc != null && mc.getWindow() != null) {
            callback.setReturnValue(Math.min(callback.getReturnValue(), Math.max(40, mc.getWindow().getGuiScaledWidth() - (int) Math.ceil(48 * getScale()))));
        }
    }
    @Inject(method="getLinesPerPage",at=@At("RETURN"),cancellable=true)
    private void kiru$roomForHeader(CallbackInfoReturnable<Integer> ci){
        var mc=Minecraft.getInstance();if(kiru.swing.modules.RemoteModules.chat()&&mc!=null&&mc.getWindow()!=null)
            ci.setReturnValue(ChatVisualRules.lineLimit(mc.getWindow().getGuiScaledHeight(),getScale(),getLineHeight(),ci.getReturnValue()));
    }

}
