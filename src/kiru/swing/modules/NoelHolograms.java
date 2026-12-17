package kiru.swing.modules;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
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
    private record Label(int day, String value, boolean standalone, boolean labelled) {}
    private static final Label IGNORED = new Label(0, "", false, false);
    private static final Scan EMPTY = new Scan(List.of(), List.of());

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

    private static Label parse(String text) {
        var parts = clean(text).lines().map(String::strip).filter(s -> !s.isEmpty()).limit(3).toList();
        if (parts.isEmpty()) return IGNORED;
        String first = parts.getFirst();
        int number = day(first);
        if (number != 0) {
            String value = parts.size() == 2 ? codeText(parts.get(1)) : "";
            return new Label(number, !value.isEmpty() && code(value) ? value : "", parts.size() == 1, false);
        }
        if (parts.size() != 1) return IGNORED;
        var inline = INLINE.matcher(first);
        if (inline.matches()) {
            int inlineDay = validDay(inline.group(2));
            String value = codeText(inline.group(3));
            if (inlineDay != 0 && PREFIX.matcher(inline.group(3)).find() && code(value))
                return new Label(inlineDay, value, false, false);
            return IGNORED;
        }
        String value = codeText(first);
        return code(value) ? new Label(0, value, false, PREFIX.matcher(first).find()) : IGNORED;
    }

    /** Client-thread cache of text only. Positions and ownership are evaluated on each scan. */
    public static final class Scanner {
        private final LinkedHashMap<String, Label> labels = new LinkedHashMap<>(128, .75f, true);

        private Label label(String text) {
            Label cached = labels.get(text);
            if (cached != null) return cached;
            Label next = parse(text);
            if (text.length() <= 512) {
                if (labels.size() >= 512) labels.pollFirstEntry();
                labels.put(text, next);
            }
            return next;
        }
        public void clear() { labels.clear(); }
        public Scan scan(List<Line> lines) {
            if (lines.isEmpty()) return EMPTY;
            var headers = new ArrayList<Found>();
            var singles = new ArrayList<Found>();
            var found = new ArrayList<Found>();
            for (var line : lines) {
                var label = label(line.text());
                if (label.day == 0) continue;
                var header = at(label.day, "", line);
                headers.add(header);
                if (label.standalone) singles.add(header);
                if (!label.value.isEmpty()) found.add(at(label.day, label.value, line));
            }
            if (headers.isEmpty()) return EMPTY;
            if (!singles.isEmpty()) {
                var candidates = new ArrayList<Candidate>();
                for (var line : lines) {
                    var label = label(line.text());
                    if (label.day == 0 && !label.value.isEmpty())
                        candidates.add(new Candidate(line, label.value, label.labelled));
                }
                pair(headers, singles, candidates, found);
            }
            return new Scan(List.copyOf(headers), List.copyOf(found));
        }
    }

    public static Scan scan(List<Line> lines) { return new Scanner().scan(lines); }

    private static void pair(List<Found> headers, List<Found> singles, List<Candidate> candidates, List<Found> found) {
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
