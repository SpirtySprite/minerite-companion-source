package kiru.swing.hud;

import java.util.HashMap;
import java.util.Map;
import kiru.swing.stats.SessionBook;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import com.mojang.serialization.JsonOps;
import com.google.gson.JsonParser;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Font;

 
public final class DropTitleRenderer {
    private static final Map<String, Component> CACHE = new HashMap<>();
    private static final Map<Component, String> ENCODED = new HashMap<>();
    public static String encode(Component title) {
        String existing = ENCODED.get(title);
        if (existing != null) { return existing; }
        String json = ComponentSerialization.CODEC.encodeStart(JsonOps.INSTANCE, title).result().map(Object::toString).orElse(null);
        if (json != null) { if (ENCODED.size() >= 512) { ENCODED.clear(); } ENCODED.put(title.copy(), json); }
        return json;
    }
    public static Component title(SessionBook.Drop drop) {
        String raw = drop.titleJson;
        if (raw == null || raw.isBlank()) { return kiru.swing.i18n.FrenchUI.component(drop.name == null ? "Unknown item" : drop.name); }
        if (CACHE.size() > 512) { CACHE.clear(); }
        var original=CACHE.computeIfAbsent(raw, key -> {
            try { return ComponentSerialization.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(key)).result().orElseGet(() -> kiru.swing.i18n.FrenchUI.component(drop.name)); }
            catch (Exception ignored) { return kiru.swing.i18n.FrenchUI.component(drop.name); }
        });
        return kiru.swing.i18n.FrenchItemNames.drop(drop,original);
    }
    public static void draw(GuiGraphicsExtractor g, Font font, SessionBook.Drop drop, int x, int y, int width) {
        var title = title(drop);
        float scale = TitleFit.scale(font.width(title), width);
        g.pose().pushMatrix();
        try {
            g.pose().translate(x, y + (9 - 9 * scale) / 2); g.pose().scale(scale, scale);
            kiru.swing.i18n.FrenchUI.draw(g,font, title, 0, 0, UiTheme.TEXT, false);
        } finally { g.pose().popMatrix(); }
    }
}
