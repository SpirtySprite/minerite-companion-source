package kiru.swing.ui;

import java.util.Locale;

/** Design primitives shared by the Minecraft renderer and the embedded documents. */
public final class ClientSkin {
    public static final int CANVAS = 0xff10101e, PANEL = 0xff19192c, RAISED = 0xff25253d;
    public static final int LINE = 0xff41405d, TEXT = 0xffedf3fb, MUTED = 0xffbcbacf;
    public static final int ACCENT = 0xffa79aff, ON_ACCENT = 0xff10213a, DISABLED = 0xff8998ac;
    public static final int LIBRARY_TILE=0xff18192e, LIBRARY_LINE=0xff292a42, LIBRARY_ACTIVE=0xff2e306c, LIBRARY_ACTIVE_END=0xff242553, LIBRARY_ACTIVE_LINE=0xff40417e;
    public static final int GAP = 8, PAD = 14, ROW = 28, RADIUS = 6;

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
