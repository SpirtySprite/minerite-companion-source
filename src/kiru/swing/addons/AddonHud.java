package kiru.swing.addons;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.luaj.vm2.*;

public final class AddonHud {
    public static void draw(GuiGraphicsExtractor g) {
        var mc = Minecraft.getInstance();
        if (!AddonManager.allowed() || mc.player == null || mc.gui.hud.isHidden() || !kiru.swing.hud.HudLayout.gameplay(mc.gui.screen())) return;
        JavaAddons.render(g);
        for (var item : AddonManager.installed()) if (item.runtime != null) item.runtime.render((kind, args) -> draw(g, kind, args), g.guiWidth(), g.guiHeight());
    }
    private static int coordinate(Varargs args, int index) { return Math.clamp(args.checkint(index), -8192, 8192); }
    private static int size(Varargs args, int index) { return Math.clamp(args.checkint(index), 0, 2048); }
    private static int colour(LuaValue value, int fallback) {
        if (value.isnil()) return fallback;
        String text = value.checkjstring().replaceFirst("^#", "");
        if (!text.matches("[a-fA-F0-9]{6}|[a-fA-F0-9]{8}")) throw new LuaError("Couleur invalide : utilisez RRGGBB ou AARRGGBB");
        return (int)Long.parseLong(text.length() == 6 ? "FF" + text : text, 16);
    }
    private static void draw(GuiGraphicsExtractor g, String kind, Varargs args) {
        int x = coordinate(args, 1), y = coordinate(args, 2);
        switch (kind) {
            case "text" -> kiru.swing.hud.UiTheme.label(g, AddonRuntime.text(args.arg(3), 512), x, y, 2048, 1, colour(args.arg(4), kiru.swing.hud.UiTheme.TEXT), false);
            case "panel", "rect" -> {
                int width = size(args, 3), height = size(args, 4), colour = colour(args.arg(5), 0xDD15171C);
                if (kind.equals("panel")) kiru.swing.hud.UiTheme.roundedRaw(g, x, y, width, height, colour); else g.fill(x, y, x + width, y + height, colour);
            }
            case "bar" -> {
                int width = size(args, 3), height = size(args, 4); double fraction = args.checkdouble(5);
                if (!Double.isFinite(fraction)) throw new LuaError("Progression invalide");
                g.fill(x, y, x + width, y + height, colour(args.arg(7), 0xFF30343B)); g.fill(x, y, x + (int)(width * Math.clamp(fraction, 0, 1)), y + height, colour(args.arg(6), kiru.swing.hud.UiTheme.ACCENT));
            }
            case "item" -> {
                String id = AddonRuntime.text(args.arg(3), 128); var key = Identifier.tryParse(id);
                if (key == null || !BuiltInRegistries.ITEM.containsKey(key)) throw new LuaError("Objet inconnu");
                g.item(new ItemStack(BuiltInRegistries.ITEM.getValue(key)), x, y);
            }
        }
    }
    private AddonHud() {}
}
