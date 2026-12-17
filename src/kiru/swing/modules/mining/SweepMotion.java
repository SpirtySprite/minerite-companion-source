package kiru.swing.modules.mining;

import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

/** Bounded, eased turns and ordinary flight input relative to the current view. */
public final class SweepMotion {
    private float turn, tilt;
    private int jumpDelay = 8;
    private boolean ascending;

    public float yaw, pitch;
    public Vec2 movement = Vec2.ZERO;
    public int vertical;

    void releaseInput() {
        movement = Vec2.ZERO;
        vertical = 0;
        ascending = false;
    }

    public void look(float currentYaw, float currentPitch, Vec3 direction) {
        double flat = Math.hypot(direction.x, direction.z);
        float wantedYaw = flat < .001 ? currentYaw : (float)Math.toDegrees(Math.atan2(-direction.x, direction.z));
        float wantedPitch = (float)Math.toDegrees(Math.atan2(-direction.y, flat));
        turn = step(MiningAim.wrap(wantedYaw - currentYaw), turn, 15);
        tilt = step(wantedPitch - currentPitch, tilt, 11);
        yaw = currentYaw + turn;
        pitch = Math.clamp(currentPitch + tilt, -90f, 90f);
    }

    private static float step(float error, float previous, float limit) {
        if (Math.abs(error) < .15f) return error;
        // Ease into the last few degrees without a long tail of small corrections.
        float speed = Math.min(Math.min(Math.abs(error), Math.abs(error) * .62f + 1.8f), limit);
        return Math.copySign(Math.min(speed, Math.max(0, Math.signum(error) * previous) + 7.5f), error);
    }

    public void fly(Vec3 delta, Vec3 velocity, double acceleration) {
        fly(delta, velocity, acceleration, false);
    }

    void fly(Vec3 delta, Vec3 velocity, double acceleration, boolean cruising) {
        double speed = Math.max(.001, acceleration);
        double length = Math.hypot(delta.x, delta.z);
        double limit = cruising ? Math.min(.51, speed * 10.2) : Math.min(.46, speed * 9.2);
        double gain = Math.min(.34, limit / Math.max(.001, length));
        double x = (delta.x * gain - velocity.x) / speed;
        double z = (delta.z * gain - velocity.z) / speed;
        double norm = Math.max(1, Math.hypot(x, z));
        double angle = Math.toRadians(yaw);
        double sin = Math.sin(angle), cos = Math.cos(angle);
        movement = new Vec2((float)((x * cos + z * sin) / norm), (float)((z * cos - x * sin) / norm));

        // In vanilla, two new jump presses within seven ticks toggle flight off.
        if (jumpDelay > 0) jumpDelay--;
        double height = delta.y - velocity.y * 2.5;
        double threshold = Math.max(.26, speed * 5);
        vertical = height > threshold && (ascending || jumpDelay == 0) ? 1 : height < -threshold ? -1 : 0;
        if (vertical > 0 && !ascending) jumpDelay = 8;
        ascending = vertical > 0;
    }
}
