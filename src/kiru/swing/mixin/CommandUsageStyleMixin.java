package kiru.swing.mixin;

import java.util.List;
import kiru.swing.hud.CommandSkin;
import kiru.swing.hud.SuggestionPopupLayout;
import kiru.swing.hud.UiTheme;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = CommandSuggestions.class, remap = false)
public abstract class CommandUsageStyleMixin {
    @Shadow @Final private Screen screen;
    @Shadow @Final private Font font;
    @Shadow @Final private List<FormattedCharSequence> commandUsage;
    @Shadow @Final @Mutable private int suggestionLineLimit;
    @Inject(method = "<init>", at = @At("RETURN"))
    private void kiru$fitCompletionRows(CallbackInfo callback) {
        if (CommandSkin.active() && screen instanceof ChatScreen) { suggestionLineLimit = SuggestionPopupLayout.limit(screen.height, suggestionLineLimit); }
    }
    @ModifyConstant(method = "extractUsage", constant = @Constant(intValue = 27))
    private int kiru$nativeHelpAboveComposer(int original) {
        return kiru.swing.modules.ModuleSettings.data.chatStyle.enabled && screen instanceof ChatScreen ? 52 : original;
    }
    @Inject(method = "extractUsage", at = @At("HEAD"), cancellable = true)
    private void kiru$usageCard(GuiGraphicsExtractor g, CallbackInfo callback) {
        if (!CommandSkin.active() || !(screen instanceof ChatScreen)) { return; } callback.cancel();
        if (commandUsage.isEmpty()) { return; }
        int count = Math.min(commandUsage.size(), Math.max(1, (screen.height - 110) / 15));
        int w = Math.min(screen.width - 24, Math.max(220, commandUsage.stream().mapToInt(font::width).max().orElse(0) + 26));
        int h = 33 + count * 15, x = 12, y = screen.height - 41 - h;
        UiTheme.panel(g, x, y, w, h);
        UiTheme.title(g, font, "Command help", x + 12, y + 11, .75f, UiTheme.MUTED);
        g.enableScissor(x + 10, y + 28, x + w - 10, y + h - 4);
        for (int i = 0; i < count; i++) { kiru.swing.i18n.FrenchUI.draw(g,font, commandUsage.get(i), x + 12, y + 28 + i * 15, UiTheme.TEXT, false); }
        g.disableScissor();
    }
}
