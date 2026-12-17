package kiru.swing.modules;

import java.util.LinkedHashSet;
import java.util.Set;

/** Only filters and geometry persist. A flight is always started explicitly. */
public final class OreSweepSettings {
    public static final int DEFAULT_RADIUS = 16, MIN_RADIUS = 4, MAX_RADIUS = 16;
    public boolean grapple;
    public int grappleRange = 15;
    public int radius = DEFAULT_RADIUS;
    public Set<String> selected = new LinkedHashSet<>();

    public void sanitize() {
        grappleRange = Math.clamp(grappleRange, 3, 32);
        radius = Math.clamp(radius, MIN_RADIUS, MAX_RADIUS);
        if (selected == null) selected = new LinkedHashSet<>();
        selected.removeIf(id -> id == null || !(id.startsWith("model:") || id.startsWith("block:")));
    }
}
