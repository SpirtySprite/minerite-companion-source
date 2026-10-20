package kiru.swing.modules;

public final class WheelRules {
    public static int sector(double x, double y, double radius) {
        double distance = Math.hypot(x, y);
        if (distance < radius * .30 || distance > radius + 12) { return -1; }
        double angle = (Math.toDegrees(Math.atan2(y, x)) + 90 + 22.5 + 360) % 360;
        return (int) (angle / 45);
    }
    public static String command(String input) {
        if (input == null) { return ""; }
        String text = input.strip().replaceFirst("^/+", "").strip();
        return text.length() > 256 || text.chars().anyMatch(Character::isISOControl) ? "" : text;
    }
}
