package kiru.swing.modules;

public final class ViewTarget {
    public boolean configured;
    public double yaw;
    public double pitch;
    public static double wrapYaw(double value) { return ((value % 360) + 540) % 360 - 180; }
    public void sanitize() {
        if (!Double.isFinite(yaw) || !Double.isFinite(pitch)) { configured = false; yaw = 0; pitch = 0; }
        yaw = wrapYaw(yaw); pitch = Math.clamp(pitch, -90, 90);
    }
}
