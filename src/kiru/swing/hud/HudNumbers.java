package kiru.swing.hud;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class HudNumbers {
    public static String compact(BigDecimal value) {
        BigDecimal amount = value.abs();
        String[] suffixes = {"", "k", "m", "b", "t", "q"};
        int index = 0;
        while (amount.compareTo(BigDecimal.valueOf(1000)) >= 0 && index < suffixes.length - 1) { amount = amount.movePointLeft(3); index++; }
        amount = amount.setScale(2, RoundingMode.HALF_UP);
        if (amount.compareTo(BigDecimal.valueOf(1000)) >= 0 && index < suffixes.length - 1) { amount = amount.movePointLeft(3).setScale(2, RoundingMode.HALF_UP); index++; }
        return (value.signum() < 0 ? "-" : "") + amount.stripTrailingZeros().toPlainString() + suffixes[index];
    }
}
