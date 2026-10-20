package kiru.swing.modules;

import kiru.swing.ChopMotion;

public final class SwingProfiles {
    public static ChopMotion.Frame sample(String style, double progress, int sign, double strength) {
        if (style.equals("Still")) { return new ChopMotion.Frame(0, 0, 0, 0, 0, 0); }
        if (style.equals("Vanilla")) {
            double t = Math.clamp(Double.isFinite(progress) ? progress : 0, 0, 1);
            double root = Math.sqrt(t) * Math.PI;
            return new ChopMotion.Frame(-.4 * Math.sin(root) * sign, .2 * Math.sin(root * 2), -.2 * Math.sin(t * Math.PI),
                    -80 * Math.sin(root), -20 * Math.sin(t * t * Math.PI) * sign, -20 * Math.sin(root) * sign);
        }
        var base = ChopMotion.sample(progress, sign, strength);
        if (style.equals("Sweep")) { return new ChopMotion.Frame(base.x() * 1.8, base.y() * .65, base.z(), base.pitch() * .55, base.yaw() * 2.8, base.roll() * 1.8); }
        if (style.equals("Snap")) { return new ChopMotion.Frame(base.x() * .45, base.y() * .6, base.z() * 1.4, base.pitch() * .8, base.yaw() * .4, base.roll() * .45); }
        return base;
    }
}
