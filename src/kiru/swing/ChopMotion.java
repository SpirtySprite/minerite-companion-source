package kiru.swing;

public final class ChopMotion {
    private static final double[] TIMES = {0, .18, .38, .46, .62, .80, 1};
    private static final double[][] KEYS = {
            {0, 0, 0, 0, 0, 0},
            {-.028, .045, .030, 13, -4, 7},
            {.055, -.125, -.075, -40, 7, -11},
            {.060, -.140, -.070, -44, 8, -12},
            {-.012, -.035, .045, -12, -2, 4},
            {-.006, .012, .012, 3, -1, 1.5},
            {0, 0, 0, 0, 0, 0}
    };

    private ChopMotion() { }

    public static Frame sample(double progress, int armSign, double strength) {
        double t = Math.clamp(Double.isFinite(progress) ? progress : 0, 0, 1);
        int index = 0;
        while (index < TIMES.length - 2 && t > TIMES[index + 1]) { index++; }
        double local = (t - TIMES[index]) / (TIMES[index + 1] - TIMES[index]);
        double blend = local * local * local * (local * (local * 6 - 15) + 10);
        double[] result = new double[6];
        double amount = Math.clamp(Double.isFinite(strength) ? strength : 1, 0, 1.5);
        for (int axis = 0; axis < result.length; axis++) {
            result[axis] = (KEYS[index][axis] + (KEYS[index + 1][axis] - KEYS[index][axis]) * blend) * amount;
        }
        return new Frame(result[0] * armSign, result[1], result[2], result[3], result[4] * armSign, result[5] * armSign);
    }

    public record Frame(double x, double y, double z, double pitch, double yaw, double roll) { }
}
