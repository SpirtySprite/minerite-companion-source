package kiru.swing.stats;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.regex.Pattern;

public final class PayoutParser {
    private static final Pattern AMOUNT = Pattern.compile("\\+\\s*([0-9][0-9., \\u00a0\\u202f]*)([kKmMbBtT]?)(?=\\s|[^a-zA-Z0-9]|$)");
    private static final Pattern CURRENCY = Pattern.compile("[$€£]|\\b(?:coins?|money|argent|dollars?)\\b|[\uA447\uA5C0\uA491\uA419]", Pattern.CASE_INSENSITIVE);

    public static Optional<BigDecimal> parse(String raw) {
        String text = raw.replaceAll("§.", "");
        var matcher = AMOUNT.matcher(text);
        while (matcher.find()) {
            if (text.substring(matcher.end()).matches("(?is)^\\s*(?:xp|exp|experience|expérience)\\b.*")) { continue; }
            int next = text.indexOf('+', matcher.end());
            String context = text.substring(Math.max(0, matcher.start() - 2), next < 0 ? text.length() : next);
            if (!CURRENCY.matcher(context).find()) { continue; }
            try {
                String number = matcher.group(1).replaceAll("[ \\u00a0\\u202f]", "");
                int comma = number.lastIndexOf(',');
                int dot = number.lastIndexOf('.');
                int separator = Math.max(comma, dot);
                if (separator >= 0) {
                    int decimals = number.length() - separator - 1;
                    if (decimals == 3 && matcher.group(2).isEmpty()) { number = number.replace(",", "").replace(".", ""); }
                    else { number = number.substring(0, separator).replace(",", "").replace(".", "") + "." + number.substring(separator + 1); }
                }
                int exponent = switch (matcher.group(2).toLowerCase(java.util.Locale.ROOT)) {
                    case "k" -> 3; case "m" -> 6; case "b" -> 9; case "t" -> 12; default -> 0;
                };
                var value = new BigDecimal(number).scaleByPowerOfTen(exponent);
                if (value.signum() >= 0) { return Optional.of(value); }
            } catch (NumberFormatException ignored) { }
        }
        return Optional.empty();
    }
}
