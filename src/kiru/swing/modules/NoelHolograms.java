package kiru.swing.modules;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** Pure text/position matching, shared by armor stand and text display holograms. */
public final class NoelHolograms {
    private static final String EDGE = "[\\p{P}\\p{S}\\p{Co}\\s]*";
    private static final String DAY_LABEL = "(?:[jᴊ][oᴏ][uᴜ][rʀ]|[dᴅ][aᴀ][yʏ])\\s*(?:n[°ºo]\\s*|#\\s*)?(\\d{1,2})";
    private static final Pattern DAY = Pattern.compile("(?iu)^" + EDGE + DAY_LABEL + EDGE + "$");
    private static final Pattern PREFIX = Pattern.compile("(?iu)^[cᴄ][oᴏ][dᴅ][eᴇ]\\s*[:=]\\s*");
    private static final Pattern INLINE = Pattern.compile("(?iu)^(" + EDGE + DAY_LABEL + ")\\s*[:|·–—-]\\s*(.+)$");
    private static final Pattern CODE = Pattern.compile("[\\p{L}\\p{N}][\\p{L}\\p{N}_ '’\\-]*");
    private static final Pattern FORMAT = Pattern.compile("(?i)§[0-9a-fk-orx]|\\p{Cf}");

    public record Line(String text, double x, double y, double z) {}
    public record Found(int day, String code, double x, double y, double z) {}
    public record Scan(List<Found> headers, List<Found> codes) {}
    private record Candidate(Line line, String code, boolean labelled) {}

    public static String clean(String text) {
        return FORMAT.matcher(Normalizer.normalize(text, Normalizer.Form.NFKC)).replaceAll("").strip();
    }
    public static int day(String text) {
        var match = DAY.matcher(clean(text));
        return match.matches() ? validDay(match.group(1)) : 0;
    }
    private static int validDay(String digits) {
        int value = Integer.parseInt(digits);
        return value >= 1 && value <= 24 ? value : 0;
    }
    public static String codeText(String text) { return PREFIX.matcher(clean(text)).replaceFirst("").strip(); }
    public static boolean code(String text) {
        return text.length() <= 64 && CODE.matcher(text).matches() && day(text) == 0;
    }

    private static Found at(int day, String code, Line line) {
        return new Found(day, code, line.x(), line.y(), line.z());
    }

    public static Scan scan(List<Line> lines) {
        var headers = new ArrayList<Found>();
        var singles = new ArrayList<Found>();
        var candidates = new ArrayList<Candidate>();
        var found = new ArrayList<Found>();
        for (var line : lines) {
            var parts = clean(line.text()).lines().map(String::strip).filter(s -> !s.isEmpty()).toList();
            if (parts.isEmpty()) continue;
            String first = parts.getFirst();
            int number = day(first);
            if (number != 0) {
                var header = at(number, "", line);
                headers.add(header);
                if (parts.size() == 1) singles.add(header);
                if (parts.size() == 2) {
                    String value = codeText(parts.get(1));
                    if (code(value)) found.add(at(number, value, line));
                }
            } else if (parts.size() == 1) {
                var inline = INLINE.matcher(first);
                if (inline.matches()) {
                    int inlineDay = validDay(inline.group(2));
                    String value = codeText(inline.group(3));
                    if (inlineDay != 0 && PREFIX.matcher(inline.group(3)).find() && code(value)) {
                        headers.add(at(inlineDay, "", line));
                        found.add(at(inlineDay, value, line));
                    }
                } else {
                    String value = codeText(first);
                    if (code(value)) candidates.add(new Candidate(line, value, PREFIX.matcher(first).find()));
                }
            }
        }
        // Give each code a unique owning day before choosing between that day's candidates.
        var byHeader = new java.util.IdentityHashMap<Found, List<Candidate>>();
        for (var candidate : candidates) {
            Found owner = null;
            double best = Double.POSITIVE_INFINITY;
            for (var header : headers) {
                double d = score(header, candidate);
                if (!Double.isFinite(d)) continue;
                if (d < best - 1e-12) { best = d; owner = header; }
                else if (Math.abs(d - best) <= 1e-12) owner = null;
            }
            if (owner != null) byHeader.computeIfAbsent(owner, key -> new ArrayList<>()).add(candidate);
        }
        for (var header : singles) {
            var eligible = byHeader.get(header);
            if (eligible == null) continue;
            boolean labelled = eligible.stream().anyMatch(Candidate::labelled);
            double best = Double.POSITIVE_INFINITY;
            Candidate nearest = null;
            for (var candidate : eligible) {
                if (labelled && !candidate.labelled()) continue;
                double d = score(header, candidate);
                if (d < best - 1e-12) { best = d; nearest = candidate; }
                else if (Math.abs(d - best) <= 1e-12) nearest = null;
            }
            if (nearest != null) found.add(new Found(header.day(), nearest.code(), header.x(), header.y(), header.z()));
        }
        return new Scan(List.copyOf(headers), List.copyOf(found));
    }
    private static double score(Found header, Candidate candidate) {
        var line = candidate.line();
        double dx = line.x() - header.x(), dz = line.z() - header.z(), down = header.y() - line.y();
        double lateral = dx * dx + dz * dz;
        if (down < 0 || down > 1.25 || lateral > .16) return Double.POSITIVE_INFINITY;
        if (down == 0 && !(candidate.labelled() && lateral < 1e-12)) return Double.POSITIVE_INFINITY;
        return lateral + down * down;
    }
    public static List<Found> headers(List<Line> lines) { return scan(lines).headers(); }
    public static List<Found> detect(List<Line> lines) { return scan(lines).codes(); }
    private NoelHolograms() {}
}
