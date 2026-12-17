package kiru.swing.web;

import java.util.ArrayList;
import kiru.swing.hud.HudLayout.Widget;
import kiru.swing.ui.ModuleIdentity;
import kiru.swing.ui.SurfaceStyle;
import kiru.swing.ui.UiOptions;

/** Reuse the JSON of stable panels even when a neighbouring counter changes. */
final class HudDocument {
    private record Theme(UiOptions.Theme theme, String accent, boolean contrast, int radius, boolean motion) {}
    private record Panel(Widget id, int x, int y, int width, int height, String html, SurfaceStyle style,
                         boolean background, double opacity, boolean border, boolean rounded) {
        String encode() {
            return WebUi.object("id", id.name(), "x", x, "y", y, "w", width, "h", height, "html", html,
                "accent", ModuleIdentity.hex(ModuleIdentity.widgetId(id)), "style", style.name(),
                "background", background, "opacity", opacity, "border", border, "rounded", rounded).toString();
        }
    }

    private record Encoded(Panel panel, String json) {}
    private final ArrayList<Encoded> rows = new ArrayList<>();
    private Theme theme;
    private String chrome;
    private String json = "";
    private int index;
    private boolean changed;

    void begin() {
        index = 0;
        var ui = UiOptions.current;
        var next = new Theme(ui.theme, ui.accent, ui.highContrast, ui.radius, ui.animations);
        changed = !next.equals(theme);
        if (changed) {
            theme = next;
            chrome = WebUi.chrome().toString();
        }
    }

    void panel(Widget id, int x, int y, int width, int height, String html, SurfaceStyle style,
               boolean background, double opacity, boolean border, boolean rounded) {
        var next = new Panel(id, x, y, width, height, html, style, background, opacity, border, rounded);
        if (index >= rows.size() || !rows.get(index).panel.equals(next)) {
            var row = new Encoded(next, next.encode());
            if (index == rows.size()) rows.add(row);
            else rows.set(index, row);
            changed = true;
        }
        index++;
    }

    String finish() {
        if (!changed && rows.size() == index) return json;
        while (rows.size() > index) rows.removeLast();
        // Only splice already serialized objects. All text is escaped by Gson.
        var out = new StringBuilder(Math.max(256, json.length()));
        out.append(chrome, 0, chrome.length() - 1).append(",\"panels\":[");
        for (int i = 0; i < index; i++) {
            if (i > 0) out.append(',');
            out.append(rows.get(i).json);
        }
        json = out.append("],\"motion\":").append(theme.motion).append('}').toString();
        return json;
    }

    void clear() {
        rows.clear();
        json = "";
        theme = null;
        chrome = null;
    }
}
