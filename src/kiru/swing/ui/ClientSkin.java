package kiru.swing.ui;

import java.util.Locale;

/** Design primitives shared by the Minecraft renderer and the embedded documents. */
public final class ClientSkin {
    public static final int CANVAS = 0xff171e20, PANEL = 0xff212a2c, RAISED = 0xff2c3739;
    public static final int LINE = 0xff485556, TEXT = 0xfff0f2e9, MUTED = 0xffbbc6bf;
    public static final int ACCENT = 0xffa8c9b0, ON_ACCENT = 0xff18271d, DISABLED = 0xff89968f;
    public static final int GAP = 6, PAD = 12, ROW = 26, RADIUS = 5;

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
