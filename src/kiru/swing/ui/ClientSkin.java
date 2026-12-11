package kiru.swing.ui;

import java.util.Locale;

/** Design primitives shared by the Minecraft renderer and the embedded documents. */
public final class ClientSkin {
    public static final int CANVAS = 0xff10101e, PANEL = 0xff19192c, RAISED = 0xff25253d;
    public static final int LINE = 0xff41405d, TEXT = 0xffedf3fb, MUTED = 0xffbcbacf;
    public static final int ACCENT = 0xffa79aff, ON_ACCENT = 0xff10213a, DISABLED = 0xff8998ac;
    public static final int GAP = 8, PAD = 14, ROW = 28, RADIUS = 6;

    public static String hex(int color) {
        return String.format(Locale.ROOT, "%06X", color & 0xffffff);
    }

    public static String css() {
        return ":root{--skin-canvas:#" + hex(CANVAS) + ";--skin-panel:#" + hex(PANEL)
            + ";--skin-raised:#" + hex(RAISED) + ";--skin-line:#" + hex(LINE)
            + ";--skin-text:#" + hex(TEXT) + ";--skin-muted:#" + hex(MUTED)
            + ";--skin-accent:#" + hex(ACCENT) + ";--skin-on-accent:#" + hex(ON_ACCENT)
            + ";--skin-disabled:#" + hex(DISABLED) + ";--skin-gap:" + GAP + "px;--skin-pad:"
            + PAD + "px;--skin-row:" + ROW + "px;--skin-radius:" + RADIUS + "px}";
    }

    private ClientSkin() {}
}
