package kiru.swing.hud;

public final class GoalProgress {
    private static final java.util.regex.Pattern COUNTER = java.util.regex.Pattern.compile("([0-9][0-9,.\\h]*)\\s*/\\s*([0-9][0-9,.\\h]*)");
    private static final java.util.regex.Pattern STYLE = java.util.regex.Pattern.compile("§.");
    private static final java.util.regex.Pattern NON_DIGITS = java.util.regex.Pattern.compile("[^0-9]");
    private static String plain(String line) { return line.indexOf('§')<0 ? line : STYLE.matcher(line).replaceAll(""); }
    private static boolean checked(String text) {
        int i=0;
        while(i<text.length()&&Character.isWhitespace(text.charAt(i)))i++;
        if(i==text.length()||"✓✔☑✅".indexOf(text.charAt(i))<0)return false;
        for(i++;i<text.length();i++)if("\n\r\u0085\u2028\u2029".indexOf(text.charAt(i))>=0)return false;
        return true;
    }
    public static boolean complete(String line) { return checked(plain(line)); }
    public static double fraction(String line) {
        var text=plain(line);
        if (checked(text)) { return 1; }
        if (text.indexOf('/')<0) return -1;
        var match = COUNTER.matcher(text);
        if (!match.find()) { return -1; }
        try {
            double current = Double.parseDouble(NON_DIGITS.matcher(match.group(1)).replaceAll(""));
            double target = Double.parseDouble(NON_DIGITS.matcher(match.group(2)).replaceAll(""));
            return target > 0 && Double.isFinite(current) && Double.isFinite(target) ? Math.clamp(current / target, 0, 1) : -1;
        } catch (NumberFormatException ignored) { return -1; }
    }
}
