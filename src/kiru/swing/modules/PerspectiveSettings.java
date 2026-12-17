package kiru.swing.modules;

public final class PerspectiveSettings {
    public boolean enabled = true;
    public boolean passThroughBlocks = true;
    public boolean invertY;
    public int sensitivity = 100;
    public int distance = 100;

    public float radius(float vanilla) {
        return vanilla * (distance / 100f);
    }

    public void sanitize() {
        sensitivity = Math.clamp(sensitivity, 10, 200);
        distance = Math.clamp(distance, 40, 150);
    }
}
