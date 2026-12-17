package kiru.swing.modules;

import com.google.gson.JsonParser;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;

public final class RarityOutlines {

    public static void drawBorder(net.minecraft.client.gui.GuiGraphicsExtractor g,int x,int y,int color){
        if(!RemoteModules.allowed("rarity")||color==0)return;
        if(!ModuleSettings.data.rarityBorder)return;
        int softened=kiru.swing.hud.UiTheme.mix(0xFF919191,0xFF000000|color,(float)Math.clamp(ModuleSettings.data.rarityMuted,0,1));
        float opacity=(float)Math.clamp(ModuleSettings.data.rarityBorderOpacity,0,1);
        int top=kiru.swing.hud.UiTheme.alpha(softened,opacity);
        int side=kiru.swing.hud.UiTheme.alpha(softened,opacity*.72f);
        int bottom=kiru.swing.hud.UiTheme.alpha(softened,opacity*.85f);
        g.fill(x+1,y,x+15,y+1,top);
        g.fill(x,y+1,x+1,y+15,side);
        g.fill(x+15,y+1,x+16,y+15,side);
        g.fill(x+1,y+15,x+15,y+16,bottom);
    }
    public static void drawSlot(net.minecraft.client.gui.GuiGraphicsExtractor g,int x,int y,int color,boolean hovered,boolean selected){
        if(!RemoteModules.allowed("rarity")||color==0)return;var s=ModuleSettings.data;
        float focus=kiru.swing.ui.UiMotion.value(net.minecraft.client.Minecraft.getInstance().gui.screen(),"rarity:"+x+":"+y,hovered?1:0);
        if(s.raritySelectedFill&&(selected||focus>.001f))g.fill(x+1,y+1,x+15,y+15,kiru.swing.hud.UiTheme.alpha(0xFF000000|color,(float)Math.clamp(s.rarityFillOpacity,0,.3)*(selected?1:focus)));
        drawBorder(g,x,y,color);
        if(s.rarityHoverCorners&&focus>.001f){int c=kiru.swing.hud.UiTheme.alpha(0xFF000000|color,focus*.85f);for(int dx:new int[]{0,13})for(int dy:new int[]{0,13}){g.fill(x+dx,y+dy,x+dx+3,y+dy+1,c);g.fill(x+dx+(dx==0?0:2),y+dy,x+dx+(dx==0?1:3),y+dy+3,c);}}
    }
    private static final Map<String, String> GLYPHS = new HashMap<>();
    private static final Map<String, String> VIEW = java.util.Collections.unmodifiableMap(GLYPHS);
    private static Map<String, String> defaults = Map.of();
    public static Map<String, String> glyphNames() { return VIEW; }
    public static void initialize() {
        try (var stream = RarityOutlines.class.getResourceAsStream("/assets/kiru/rarity-glyphs.json")) {
            if (stream != null) { JsonParser.parseReader(new java.io.InputStreamReader(stream, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject().entrySet().forEach(entry -> GLYPHS.put(entry.getKey(), entry.getValue().getAsString())); }
        } catch (Exception ignored) { }
        defaults=Map.copyOf(GLYPHS);
    }
    public static void applyGlyphs(Map<String,String> glyphs) {
        GLYPHS.clear();
        GLYPHS.putAll(defaults);
        GLYPHS.putAll(glyphs);
    }
    public static Map<String,String> readGlyphs(net.minecraft.server.packs.resources.ResourceManager resources) {
        var glyphs=new HashMap<String,String>();
        resources.listResources("font", id -> id.getPath().endsWith(".json")).forEach((id, resource) -> {
            try (var reader = resource.openAsReader()) {
                var root = JsonParser.parseReader(reader).getAsJsonObject();
                if (!root.has("providers")) { return; }
                for (var element : root.getAsJsonArray("providers")) {
                    var provider = element.getAsJsonObject();
                    if (!provider.has("file") || !provider.has("chars")) { continue; }
                    String file = provider.get("file").getAsString();
                    if (!(file.contains("rarit") || file.contains("/rarities/"))) { continue; }
                    String rarity = file.substring(file.lastIndexOf('/') + 1).replace(".png", "");
                    if (RarityRules.color(rarity) == 0) { continue; }
                    for (var row : provider.getAsJsonArray("chars")) {
                        row.getAsString().codePoints().filter(point -> point != 0).forEach(point -> glyphs.put(new String(Character.toChars(point)), rarity));
                    }
                }
            } catch (Exception ignored) { }
        });
        return glyphs;
    }
    public static int color(ItemStack stack) {
        if (!ModuleSettings.data.rarityOutlines || stack.isEmpty()) { return 0; }
        var model = stack.get(DataComponents.ITEM_MODEL);
        if (model != null) {
            int color = RarityRules.color(model.getPath());
            if (color != 0) { return color; }
        }
        String name = stack.getHoverName().getString();
        int color = glyphColor(name);
        if (color != 0) { return color; }
        color = RarityRules.color(name);
        if (color != 0) { return color; }
        var lore = stack.get(DataComponents.LORE);
        if (lore == null) { return 0; }
        for (var line : lore.lines()) {
            String text = line.getString();
            String normalized = RarityRules.normalize(text);
            if (normalized.contains("objectif") || normalized.contains("objective")) { break; }
            color = glyphColor(text);
            if (color != 0) { return color; }
            if (normalized.contains("rarete") || normalized.contains("rarity") || normalized.length() < 40) {
                color = RarityRules.color(text); if (color != 0) { return color; }
            }
        }
        return 0;
    }
    private static int glyphColor(String text) {
        for (var entry : GLYPHS.entrySet()) { if (text.contains(entry.getKey())) { return RarityRules.color(entry.getValue()); } }
        return 0;
    }
}
