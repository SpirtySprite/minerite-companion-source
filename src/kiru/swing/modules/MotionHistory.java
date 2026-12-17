package kiru.swing.modules;

import java.nio.ByteBuffer;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;

/** Tracks continuity between world frames. The classic filter uses time, the directional one uses reprojection. */
final class MotionHistory {
    enum Action { SKIP, SEED, BLEND, DIRECTIONAL }
    // std140. mat4 followed by two vec4s.
    static final int BYTES = 96;
    private static final long CUT_NS = 100_000_000L;
    private final Matrix4f previous = new Matrix4f();
    private final Matrix4f unproject = new Matrix4f();
    private final Matrix4f reprojection = new Matrix4f();
    private double lastX, lastY, lastZ;
    private int width, height;
    private long time;
    private boolean ready;
    private MotionBlurSettings.Style style;
    private float persistence, lastFocalLength;
    private float shutter, depthScale, farPlane, maxRadius;
    private int pairs;

    void reset() { ready = false; }

    Action advance(long now, int w, int h, double x, double y, double z, Matrix4fc projection,
                   Matrix4fc rotation, boolean zeroToOne, MotionBlurSettings settings) {
        boolean classic = settings.style == MotionBlurSettings.Style.CLASSIC;
        if (w <= 0 || h <= 0 || !Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)
                || !projection.isFinite() || !rotation.isFinite() || settings.strength <= 0
                || (!classic && projection.m23() != -1f)) {
            reset();
            return Action.SKIP;
        }
        // Subtract in double precision before converting to camera-relative float coordinates.
        double dx = x - lastX, dy = y - lastY, dz = z - lastZ;
        long elapsed = now - time;
        double distance2 = dx * dx + dy * dy + dz * dz;
        boolean contiguous = ready && style == settings.style && width == w && height == h && elapsed > 0 && elapsed < CUT_NS
            && distance2 < 64.0 && previous.m02() * rotation.m02() + previous.m12() * rotation.m12()
                + previous.m22() * rotation.m22() > 0.60f;
        boolean rotating = !previous.equals(rotation, 0.000002f);
        Action action = Action.SKIP;
        if (classic) {
            // The whole world contributes equally, even the sky and terrain with no useful depth.
            // Keep at least 8% of the fresh frame at extreme refresh rates.
            boolean zoomCut = Math.abs(projection.m11() - lastFocalLength) > Math.abs(lastFocalLength) * .2f;
            persistence = contiguous && !zoomCut && (settings.movement || rotating)
                ? Math.min(.92f, (float) Math.exp(-elapsed / (settings.strength * 330_000.0))) : 0f;
            action = persistence >= 1f / 255 ? Action.BLEND : Action.SEED;
        } else if (contiguous && (rotating || (settings.movement && distance2 > 1e-10))) {
            // Use this frame's projection twice. FOV changes and zoom never generate zoom streaks.
            unproject.set(projection).mul(rotation).invert();
            reprojection.set(projection).mul(previous);
            if (settings.movement) reprojection.translate((float) dx, (float) dy, (float) dz);
            reprojection.mul(unproject);
            // A fixed exposure stays consistent across frame rates. Limit extrapolation at very high FPS.
            shutter = Math.min(6f, (float) (settings.strength * (1_000_000_000.0 / 6000.0) / elapsed));
            depthScale = zeroToOne ? 1f : 2f;
            farPlane = (-projection.m22() + depthScale - 1f) / depthScale;
            maxRadius = settings.radius * (h / 1080f);
            pairs = settings.pairs();
            if (reprojection.isFinite()) action = Action.DIRECTIONAL;
        }
        previous.set(rotation);
        style = settings.style;
        lastFocalLength = projection.m11();
        width = w;
        height = h;
        lastX = x;
        lastY = y;
        lastZ = z;
        time = now;
        ready = true;
        return action;
    }

    void write(ByteBuffer data) {
        if (style == MotionBlurSettings.Style.CLASSIC) {
            data.putFloat(0, persistence);
            return;
        }
        reprojection.get(0, data);
        data.putFloat(64, width).putFloat(68, height).putFloat(72, shutter).putFloat(76, maxRadius);
        data.putFloat(80, depthScale).putFloat(84, 1f - depthScale).putFloat(88, farPlane).putFloat(92, pairs);
    }
}
