package kiru.swing.hud;

public final class GoalProgress {
    private static final java.util.regex.Pattern COUNTER = java.util.regex.Pattern.compile("([0-9][0-9,.\\s]*)\\s*/\\s*([0-9][0-9,.\\s]*)");
    public static boolean complete(String line) { return line.replaceAll("§.", "").stripLeading().matches("^[✓✔☑✅].*"); }
    public static double fraction(String line) {
        if (complete(line)) { return 1; }
        var match = COUNTER.matcher(line.replaceAll("§.", ""));
        if (!match.find()) { return -1; }
        try {
            double current = Double.parseDouble(match.group(1).replaceAll("[^0-9]", ""));
            double target = Double.parseDouble(match.group(2).replaceAll("[^0-9]", ""));
            return target > 0 && Double.isFinite(current) && Double.isFinite(target) ? Math.clamp(current / target, 0, 1) : -1;
        } catch (NumberFormatException ignored) { return -1; }
    }
}
