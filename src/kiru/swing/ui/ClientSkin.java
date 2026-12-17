package kiru.swing.ui;

import java.util.Locale;

/** Design primitives shared by the Minecraft renderer and the embedded documents. */
public final class ClientSkin {
    public static final int CANVAS = 0xff080e19, PANEL = 0xff101b2a, RAISED = 0xff1b2c40;
    public static final int LINE = 0xff354459, TEXT = 0xfff5f8ff, MUTED = 0xffb3c1d3;
    public static final int ACCENT = 0xff80b0ff, ON_ACCENT = 0xff091d3c, DISABLED = 0xff8998ac;
    public static final int LIBRARY_TILE=0xff111c2c, LIBRARY_LINE=0xff2c3b4f, LIBRARY_ACTIVE=0xff223f62, LIBRARY_ACTIVE_END=0xff122139, LIBRARY_ACTIVE_LINE=0xff628fc6;
    public static final int GAP = 8, PAD = 14, ROW = 28, RADIUS = 3;

    public static String hex(int color) {
        return String.format(Locale.ROOT, "%06X", color & 0xffffff);
    }

    public static String css() {
        return ":root{--library-tile:#"+hex(LIBRARY_TILE)+";--library-line:#"+hex(LIBRARY_LINE)
            +";--library-active:#"+hex(LIBRARY_ACTIVE)+";--library-active-end:#"+hex(LIBRARY_ACTIVE_END)
            +";--library-active-line:#"+hex(LIBRARY_ACTIVE_LINE)+";--skin-canvas:#" + hex(CANVAS) + ";--skin-panel:#" + hex(PANEL)
            + ";--skin-raised:#" + hex(RAISED) + ";--skin-line:#" + hex(LINE)
            + ";--skin-text:#" + hex(TEXT) + ";--skin-muted:#" + hex(MUTED)
            + ";--skin-accent:#" + hex(ACCENT) + ";--skin-on-accent:#" + hex(ON_ACCENT)
            + ";--skin-disabled:#" + hex(DISABLED) + ";--skin-gap:" + GAP + "px;--skin-pad:"
            + PAD + "px;--skin-row:" + ROW + "px;--skin-radius:" + RADIUS + "px}";
    }

    private ClientSkin() {}
}
