package kiru.swing;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

public final class ObjectiveLines {
    private static final Pattern FORMATTING = Pattern.compile("§.");
    private static final Pattern COUNTER = Pattern.compile("[\\d., \\u00a0]+\\s*/\\s*[\\d., \\u00a0]+");
    private static final Pattern OBJECTIVE = Pattern.compile("^(?:[✓✔☑✅✗✘×✕✖x]\\s*|(?:miner|posseder|atteindre|recolter|obtenir|mine|hold|reach|collect|own)\\b).*");

    public static List<Integer> select(List<String> lines) {
        var result = new ArrayList<Integer>();
        boolean active = false;
        for (int index = 0; index < lines.size(); index++) {
            String text = normalize(lines.get(index));
            if (!active) {
                if ((text.contains("objectif") || text.contains("objective"))
                        && (text.contains("evol") || text.contains("progress"))) {
                    active = true;
                    result.add(index);
                }
                continue;
            }
            if (text.isBlank()) {
                if (result.size() > 1) { break; }
                continue;
            }
            if (!COUNTER.matcher(text).find() && !OBJECTIVE.matcher(text.strip()).matches()) { break; }
            result.add(index);
            if (result.size() == 13) { break; }
        }
        return result.size() > 1 ? List.copyOf(result) : List.of();
    }

    private static String normalize(String text) {
        return Normalizer.normalize(FORMATTING.matcher(text).replaceAll(""), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }
}
