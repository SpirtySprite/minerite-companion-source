package kiru.swing.hud;

import java.util.Map;
import kiru.swing.modules.RarityRules;


public record DropDisplayName(String name, String rarity, int color) {
    public static DropDisplayName of(String raw, String model, Map<String, String> glyphs) {
        String name = raw == null ? "" : raw.replaceAll("§.", ""); String key = "";
        for (var glyph : glyphs.entrySet()) {
            if (name.contains(glyph.getKey())) { key = glyph.getValue(); name = name.replace(glyph.getKey(), ""); }
        }
        if (key.isEmpty()) { key = RarityRules.match(model); }
        if (key.isEmpty()) { key = RarityRules.match(name); }
        name = name.replaceAll("[\\p{Co}]", "").strip().replaceAll("[\\s·•⋅»›>|:\\p{Pd}]+$", "").strip();
        if (name.isEmpty()) { name = "Unknown item"; }
        String label = switch (key) {
            case "commun", "common" -> "Common"; case "peu_commun", "uncommon" -> "Uncommon";
            case "epique", "epic" -> "Epic"; case "legendaire", "legendary" -> "Legendary";
            case "mythique", "mythical", "mythic" -> "Mythical"; case "ultime" -> "Ultimate";
            case "celeste", "celestial" -> "Celestial"; case "divin", "divine" -> "Divine";
            default -> key.isEmpty() ? "" : Character.toUpperCase(key.charAt(0)) + key.substring(1).replace('_', ' ');
        };
        return new DropDisplayName(name, label, RarityRules.color(key));
    }
    public String full() { return rarity.isEmpty() ? name : name + " · " + rarity; }
}
