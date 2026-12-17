package kiru.swing.menus;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Locale;
import java.util.regex.Pattern;

/** One whole-coin amount shared by the chat preview and the outgoing command. */
public final class AuctionSellPrice {
    private static final String SUFFIXES = "kmbtq";
    private static final Pattern SERVER = Pattern.compile(
        "(?:[a-z0-9-]+\\.)*minerite\\.fr\\.?(?::[0-9]+)?", Pattern.CASE_INSENSITIVE);
    private static final Pattern SELL = Pattern.compile(
        "(ah[ \\t]+sell[ \\t]+)([0-9]+(?:[.,][0-9]+)?|[.,][0-9]+)([" + SUFFIXES + "])[ \\t]*",
        Pattern.CASE_INSENSITIVE);

    private record Sale(String prefix, BigInteger coins) {}
    private AuctionSellPrice() {}

    private static Sale parse(String command, String server) {
        if (server == null || !command.regionMatches(true, 0, "ah", 0, 2)) return null;
        var match = SELL.matcher(command);
        if (!match.matches() || !SERVER.matcher(server).matches()) return null;
        int power = 3 * (1 + SUFFIXES.indexOf(Character.toLowerCase(match.group(3).charAt(0))));
        try {
            BigInteger coins = new BigDecimal(match.group(2).replace(',', '.'))
                .scaleByPowerOfTen(power).toBigIntegerExact();
            if (coins.signum() <= 0 || match.end(1) + coins.toString().length() > 256) return null;
            return new Sale(match.group(1), coins);
        } catch (ArithmeticException fractionalCoin) {
            // Never round a sale price, even when the fractional part is tiny.
            return null;
        }
    }

    // ChatScreen sends the command without its slash. Leave other input to Minecraft.
    public static String expand(String command, String server) {
        Sale sale = parse(command, server);
        return sale == null ? command : sale.prefix() + sale.coins();
    }

    public static String hint(String input, String server) {
        if (!input.regionMatches(true, 0, "/ah", 0, 3)) return null;
        Sale sale = parse(input.substring(1), server);
        return sale == null ? null : "  → " + String.format(Locale.ROOT, "%,d", sale.coins()).replace(',', ' ');
    }
}
