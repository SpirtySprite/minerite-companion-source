package kiru.swing.mixin;

import kiru.swing.ui.ClientSkin;

import java.util.List;
import com.mojang.brigadier.suggestion.Suggestion;
import kiru.swing.hud.CommandSkin;
import kiru.swing.hud.SuggestionPopupLayout;
import kiru.swing.hud.UiTheme;
import kiru.swing.modules.ModuleSettings;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.minecraft.client.gui.components.CommandSuggestions$SuggestionsList", remap = false)
public abstract class CommandSuggestionsListMixin {
    @Shadow @Final private Rect2i rect;
    @Shadow @Final private List<Suggestion> suggestionList;
    @Shadow @Final private CommandSuggestions this$0;
    @Shadow private int offset;
    @Shadow private int current;
    @Shadow private Vec2 lastMouse;
    @Shadow public abstract void select(int index);
    private CommandSuggestionsAccessor owner() { return (CommandSuggestionsAccessor) this$0; }
    private SuggestionPopupLayout layout() { return new SuggestionPopupLayout(rect.getX(), rect.getY(), rect.getWidth(), rect.getHeight() / SuggestionPopupLayout.ROW); }

    @ModifyConstant(method = {"<init>", "mouseClicked"}, constant = @Constant(intValue = 12))
    private static int kiru$roomForEachCommand(int original) { return CommandSkin.active() ? SuggestionPopupLayout.ROW : original; }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void kiru$popupBounds(CallbackInfo callback) {
        if (!CommandSkin.active()) {
            if (kiru.swing.modules.RemoteModules.chat() && owner().kiru$screen() instanceof net.minecraft.client.gui.screens.ChatScreen) {
                rect.setY(Math.min(rect.getY(), owner().kiru$screen().height - 42 - rect.getHeight()));
            }
            return;
        }
        var screen = owner().kiru$screen(); var font = owner().kiru$font();
        var fit = SuggestionPopupLayout.fit(screen.width, screen.height, rect.getX(), suggestionList.stream().mapToInt(s -> font.width(s.getText())).max().orElse(0), suggestionList.size(), owner().kiru$lineLimit());
        rect.setPosition(fit.x(), fit.y()); rect.setWidth(fit.width()); rect.setHeight(fit.rows() * SuggestionPopupLayout.ROW);
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void kiru$commandPalette(GuiGraphicsExtractor g, int mx, int my, CallbackInfo callback) {
        if (!CommandSkin.active()) { return; } callback.cancel();
        if (suggestionList.isEmpty()) { return; }
        var l = layout(); var font = owner().kiru$font();
        boolean moved = lastMouse.x != mx || lastMouse.y != my;
        if (moved) { lastMouse = new Vec2(mx, my); int row = l.rowAt(mx, my); if (row >= 0 && offset + row < suggestionList.size()) { select(offset + row); } }
        int rows = Math.min(l.rows(), suggestionList.size() - offset), x = l.x(), y = l.y(), w = l.width();
        UiTheme.panel(g, x - 6, y - 30, w + 12, l.rows() * 20 + 54);
        String heading = suggestionList.get(Math.clamp(current, 0, suggestionList.size() - 1)).getRange().getStart() > 1 ? "Arguments"
                : owner().kiru$input().getValue().startsWith("/") ? "Commands" : "Suggestions";
        UiTheme.title(g, font, heading, x + 6, y - 18, .9f, UiTheme.TEXT);
        String count = (current + 1) + " / " + suggestionList.size();
        UiTheme.title(g, font, count, x + w - 5 - (int) (font.width(count) * .75), y - 18, .75f, UiTheme.MUTED);
        for (int row = 0; row < rows; row++) {
            int index = offset + row, ry = y + row * 20; boolean selected = index == current;
            var suggestion = suggestionList.get(index);
            if (selected) { UiTheme.rounded(g, x, ry + 1, w - 4, 18, ClientSkin.RAISED);  }
            kiru.swing.i18n.FrenchUI.draw(g,font, suggestion.getRange().getStart() <= 1 ? "/" : "›", x + 10, ry + 6, selected ? UiTheme.ACCENT : UiTheme.MUTED, false);
            String text = kiru.swing.i18n.FrenchUI.trim(font,suggestion.getText(), w - 66);
            String input = owner().kiru$input().getValue();
            int start = Math.min(input.length(), suggestion.getRange().getStart()), end = Math.min(input.length(), owner().kiru$input().getCursorPosition());
            String typed = end >= start ? input.substring(start, end) : "";
            int matching = text.regionMatches(true, 0, typed, 0, Math.min(text.length(), typed.length())) ? Math.min(text.length(), typed.length()) : 0;
            kiru.swing.i18n.FrenchUI.draw(g,font, text.substring(0, matching), x + 27, ry + 6, UiTheme.ACCENT, false);
            kiru.swing.i18n.FrenchUI.draw(g,font, text.substring(matching), x + 27 + font.width(text.substring(0, matching)), ry + 6, selected ? UiTheme.TEXT : UiTheme.MUTED, false);
            if (selected) { UiTheme.rounded(g, x + w - 32, ry + 5, 23, 11, ClientSkin.CANVAS); UiTheme.title(g, font, "TAB", x + w - 27, ry + 8, .65f, UiTheme.ACCENT); }
        }
        if (suggestionList.size() > l.rows()) {
            int track = l.rows() * 20 - 6, thumb = Math.max(8, track * l.rows() / suggestionList.size());
            int pos = (track - thumb) * offset / Math.max(1, suggestionList.size() - l.rows());
            UiTheme.rounded(g, x + w - 1, y + 3, 2, track, ClientSkin.RAISED); UiTheme.rounded(g, x + w - 1, y + 3 + pos, 2, thumb, UiTheme.MUTED);
        }
        int bottom = y + l.rows() * 20;
        UiTheme.rule(g, x + 3, bottom + 4, w - 6);
        UiTheme.title(g, font, "Tab completes / Arrows select / Esc closes", x + 5, bottom + 12, .65f, UiTheme.MUTED);
        int hover = l.rowAt(mx, my);
        if (hover >= 0 && offset + hover < suggestionList.size()) {
            var suggestion = suggestionList.get(offset + hover);
            var tooltip = kiru.swing.i18n.FrenchUI.component(suggestion.getText());
            if (suggestion.getTooltip() != null) { tooltip.append(kiru.swing.i18n.FrenchUI.component("\n")).append(ComponentUtils.fromMessage(suggestion.getTooltip())); }
            if (suggestion.getTooltip() != null || font.width(suggestion.getText()) > w - 66) { g.setTooltipForNextFrame(font, tooltip, mx, my); }
            g.requestCursor(com.mojang.blaze3d.platform.cursor.CursorTypes.POINTING_HAND);
        }
    }
    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void kiru$consumeChromeClick(int mx, int my, CallbackInfoReturnable<Boolean> callback) {
        if (CommandSkin.active() && layout().chromeContains(mx, my) && layout().rowAt(mx, my) < 0) { callback.setReturnValue(true); }
    }
    @Redirect(method = "mouseScrolled", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/Rect2i;contains(II)Z"))
    private boolean kiru$scrollWholePopup(Rect2i original, int mx, int my) { return CommandSkin.active() ? layout().chromeContains(mx, my) : original.contains(mx, my); }
}
