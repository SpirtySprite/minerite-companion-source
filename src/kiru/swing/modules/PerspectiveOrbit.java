package kiru.swing.modules;

import net.minecraft.client.CameraType;

/** The orbit owns the camera only for the lifetime of a single hold. */
final class PerspectiveOrbit {
    private CameraType previous;
    private Object owner, level;
    private boolean waitForRelease;
    private float yaw, pitch;

    boolean active() { return previous != null; }
    boolean controls(Object player, Object world, CameraType type) {
        return active() && owner == player && level == world && type == CameraType.THIRD_PERSON_BACK;
    }
    void released() { waitForRelease = false; }
    float yaw() { return yaw; }
    float pitch() { return pitch; }

    CameraType update(boolean down, boolean available, Object player, Object world, CameraType current,
                      float initialYaw, float initialPitch) {
        if (!down) waitForRelease = false;
        if (active() && current != CameraType.THIRD_PERSON_BACK) {
            // F5 or another camera took over. Leave the new view alone.
            end(down);
            return current;
        }
        if (!down || !available || player == null || world == null
                || active() && (player != owner || world != level)) {
            CameraType restore = active() ? previous : current;
            end(down);
            return restore;
        }
        if (waitForRelease || active()) return current;
        previous = current;
        owner = player;
        level = world;
        yaw = initialYaw + (current.isMirrored() ? 180 : 0);
        pitch = current.isMirrored() ? -initialPitch : initialPitch;
        return CameraType.THIRD_PERSON_BACK;
    }

    private void end(boolean held) {
        owner = null;
        level = null;
        previous = null;
        waitForRelease = held;
    }

    void move(double dx, double dy, PerspectiveSettings settings) {
        if (!active() || !Double.isFinite(dx) || !Double.isFinite(dy)) return;
        // MouseHandler has already applied Minecraft's sensitivity, smoothing and inversion.
        float gain = 0.15f * (settings.sensitivity / 100f);
        yaw = (float) ((yaw + dx * gain) % 360.0);
        pitch = (float) Math.clamp(pitch + dy * (settings.invertY ? -gain : gain), -90.0, 90.0);
    }
}
