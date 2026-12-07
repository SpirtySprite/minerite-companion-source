package kiru.swing.cosmetics;

/** Shared deployment and one-shot playback clock for the local player's equipped wings. */
final class WingMotion {
    record Pose(String clip, double seconds, boolean loop) {}

    private String style;
    private double lastTime;
    private double deployment;
    private double signatureStart;
    private double signatureEnd = Double.NEGATIVE_INFINITY;
    private double nextAutomatic;
    private boolean observed, grounded, gliding;

    void select(String next, double now) {
        if (java.util.Objects.equals(style, next)) return;
        style = next;
        lastTime = now;
        signatureEnd = Double.NEGATIVE_INFINITY;
        nextAutomatic = Double.NEGATIVE_INFINITY;
        observed = false;
        if (next == null) deployment = 0;
    }

    boolean takeoff(boolean gameplay, boolean onGround, boolean fallFlying, double verticalSpeed) {
        boolean edge = gameplay && observed && ((!gliding && fallFlying)
            || (grounded && !onGround && verticalSpeed > .08));
        observed = gameplay;
        grounded = onGround;
        gliding = fallFlying;
        return edge;
    }

    void advance(double now, boolean naturallyOpen, double unfoldDuration) {
        if (style == null || unfoldDuration <= 0 || now <= lastTime) return;
        // A whole flourish can elapse between renders, e.g. in first person.
        double forced = Math.clamp(signatureEnd - lastTime, 0, now - lastTime);
        deployment = Math.min(1, deployment + forced / unfoldDuration);
        double free = (now - lastTime - forced) / unfoldDuration;
        deployment = Math.clamp(deployment + (naturallyOpen ? free : -free), 0, 1);
        lastTime = now;
    }

    boolean trigger(double now, double unfoldDuration, double signatureDuration, boolean automatic) {
        if (style == null || signatureDuration <= 0 || unfoldDuration <= 0 || busy(now)
            || (automatic && now < nextAutomatic)) return false;
        signatureStart = now + (1 - deployment) * unfoldDuration;
        signatureEnd = signatureStart + signatureDuration;
        nextAutomatic = signatureEnd + 3;
        return true;
    }

    boolean busy(double now) { return now < signatureEnd; }

    double signatureFraction(double now) {
        return busy(now) && now >= signatureStart
            ? (now - signatureStart) / (signatureEnd - signatureStart) : -1;
    }

    double deployment() { return deployment; }

    Pose pose(double now, double unfoldDuration) {
        if (signatureFraction(now) >= 0) return new Pose("flourish", now - signatureStart, false);
        if (deployment == 0) return new Pose("folded_idle", now, true);
        if (deployment == 1) return new Pose("open_idle", now, true);
        return new Pose("unfurl", deployment * unfoldDuration, false);
    }
}
