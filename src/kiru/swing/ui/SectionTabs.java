package kiru.swing.ui;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import kiru.swing.front.FrontTheme;
import kiru.swing.hud.UiTheme;
import kiru.swing.stats.StatsScreen;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

/** A single keyboard-accessible row of sections, paged at small GUI widths. */
public final class SectionTabs {
    public record Page(int start, int end, int offset, int width, boolean paged) {}

    public static Page page(int width, int count, int selected, int minWidth) {
        boolean paged = count * minWidth > width;
        int offset = paged ? 24 : 0;
        int capacity = Math.max(1, (width - 2 * offset) / minWidth);
        int start = selected / capacity * capacity;
        int end = Math.min(count, start + capacity);
        return new Page(start, end, offset, (width - 2 * offset) / Math.max(1, Math.min(capacity, count)), paged);
    }

    public static void add(int x, int y, int width, List<String> labels, int selected, int minWidth,
                           IntConsumer choose, Consumer<Button> add) {
        var page = page(width, labels.size(), selected, minWidth);
        if (page.paged()) {
            var previous = new StatsScreen.FlatButton(x, y, 20, "‹", () -> choose.accept(page.start() - 1));
            var next = new StatsScreen.FlatButton(x + width - 20, y, 20, "›", () -> choose.accept(page.end()));
            previous.active = page.start() > 0;
            next.active = page.end() < labels.size();
            add.accept(previous);
            add.accept(next);
        }
        for (int i = page.start(); i < page.end(); i++) {
            int index = i;
            add.accept(new Tab(x + page.offset() + (i - page.start()) * page.width(), y,
                page.width() - 2, labels.get(i), i == selected, () -> choose.accept(index)));
        }
    }

    public static final class Tab extends Button {
        private final boolean selected;

        public Tab(int x, int y, int width, String label, boolean selected, Runnable action) {
            super(x, y, width, 20, Component.literal(label), button -> action.run(), DEFAULT_NARRATION);
            this.selected = selected;
            setTooltip(Tooltip.create(getMessage()));
        }

        @Override protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float dt) {
            int x = getX(), y = getY(), width = getWidth();
            if (isHoveredOrFocused()) UiTheme.rounded(g, x, y, width, getHeight(), ClientSkin.RAISED);
            String label = getMessage().getString();
            int textWidth = Math.min(width - 8, Math.round(FrontTheme.width(label, selected) * .85f));
            UiTheme.label(g, label, x + (width - textWidth) / 2, y + 6, textWidth, .85f,
                selected ? UiTheme.TEXT : UiTheme.MUTED, selected);
            if (selected || isFocused()) g.fill(x + 4, y + 18, x + width - 4, y + 20, selected ? UiTheme.ACCENT : UiTheme.LINE);
        }
    }

    private SectionTabs() {}
}
