package kiru.swing.hud;

 
public final class TitleFit {
    public static float scale(int measured, int available) { return Math.min(1, Math.max(1, available) / (float) Math.max(1, measured)); }
}
