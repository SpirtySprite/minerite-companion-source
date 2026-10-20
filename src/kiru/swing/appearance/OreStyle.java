package kiru.swing.appearance;

public final class OreStyle {
    public enum Mode { PACK, ORIGINAL, SOLID, BORDERED, TINTED }
    public Mode mode = Mode.PACK;
    public String color = "65D9F2";
    public String border = "90E8FA";
    public void sanitize() {
        if (mode == null) { mode = Mode.PACK; }
        color = hex(color, "65D9F2"); border = hex(border, "90E8FA");
    }
    public static String hex(String value, String fallback) {
        if (value == null) { return fallback; }
        value = value.strip().replace("#", "").toUpperCase(java.util.Locale.ROOT);
        return value.matches("[0-9A-F]{6}") ? value : fallback;
    }
    public OreStyle copy() { var copy = new OreStyle(); copy.mode = mode; copy.color = color; copy.border = border; return copy; }
}
