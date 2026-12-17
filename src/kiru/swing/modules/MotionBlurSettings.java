package kiru.swing.modules;

public final class MotionBlurSettings {
    public enum Style { CLASSIC, DIRECTIONAL }
    public Style style = Style.CLASSIC;
    public boolean enabled;
    public boolean movement = true;
    public int strength = 45;
    public int radius = 18;
    public int quality = 1;

    public void sanitize() {
        if (style == null) style = Style.CLASSIC;
        strength = Math.clamp(strength, 0, 100);
        radius = Math.clamp(radius, 4, 48);
        quality = Math.clamp(quality, 0, 2);
    }

    int pairs() { return 2 + quality * 2; }
}
