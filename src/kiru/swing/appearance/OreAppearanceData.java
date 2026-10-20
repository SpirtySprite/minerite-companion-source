package kiru.swing.appearance;

import java.util.LinkedHashMap;
import java.util.Map;

public final class OreAppearanceData {
    public boolean enabled = true;
    public Map<String, Entry> entries = new LinkedHashMap<>();
    public static final class Entry {
        public OreStyle block = new OreStyle();
        public OreStyle icon = new OreStyle();
        public void sanitize() {
            if (block == null) { block = new OreStyle(); }
            if (icon == null) { icon = new OreStyle(); }
            block.sanitize(); icon.sanitize();
        }
    }
    public void sanitize() {
        if (entries == null) { entries = new LinkedHashMap<>(); }
        entries.entrySet().removeIf(e -> e.getKey() == null || e.getValue() == null);
        entries.values().forEach(Entry::sanitize);
    }
}
