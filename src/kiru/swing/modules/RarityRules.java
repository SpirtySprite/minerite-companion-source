package kiru.swing.modules;

import java.text.Normalizer;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public final class RarityRules {
    private static final Map<String, Integer> COLORS = new LinkedHashMap<>();
    private static final java.util.regex.Pattern MARKS=java.util.regex.Pattern.compile("\\p{M}"),SEPARATORS=java.util.regex.Pattern.compile("[^a-z0-9]+");
    static {
        COLORS.put("common", 0xC6CCD5); COLORS.put("commun", 0xC6CCD5);
        COLORS.put("uncommon", 0x55DDA7); COLORS.put("peu_commun", 0x55DDA7);
        COLORS.put("rare", 0x499DFF); COLORS.put("super_rare", 0x706BFF);
        COLORS.put("epic", 0xB66EFF); COLORS.put("epique", 0xB66EFF); COLORS.put("elite", 0xCD6BFF);
        COLORS.put("legendary", 0xFFCB58); COLORS.put("legendaire", 0xFFCB58); COLORS.put("ultime", 0xFFAA49);
        COLORS.put("mythical", 0xFF669E); COLORS.put("mythic", 0xFF669E); COLORS.put("mythique", 0xFF669E);
        COLORS.put("ancient", 0xD99F6A); COLORS.put("antique", 0xD99F6A); COLORS.put("ancestral", 0xFA6387);
        COLORS.put("heroic", 0xF38371); COLORS.put("exalted", 0xF0CE75); COLORS.put("sovereign", 0xE48BFF);
        COLORS.put("transcendent", 0x88BFFF); COLORS.put("ascendant", 0xAA96FF);
        COLORS.put("celestial", 0x8AE4FF); COLORS.put("celeste", 0x8AE4FF); COLORS.put("astral", 0x8AA8FF);
        COLORS.put("stellar", 0xFFF0A2); COLORS.put("galactic", 0xB893FF); COLORS.put("cosmic", 0xD46DFF);
        COLORS.put("divine", 0xFFEAB0); COLORS.put("divin", 0xFFEAB0); COLORS.put("primordial", 0xFFB15C);
        COLORS.put("eternal", 0x8DF5FF); COLORS.put("spectral", 0xB9A2FF); COLORS.put("pulsar", 0x6DE2FF); COLORS.put("void", 0xBD78EF);
        COLORS.put("excellyth", 0xFF9DD7); COLORS.put("astrallyth", 0xBCA2FF); COLORS.put("nebullyth", 0xCB7CFA);
    }
    private static final String[] TOKENS=COLORS.keySet().stream().map(key->"_"+key+"_").toArray(String[]::new);
    private record Match(String input,String rarity){}
    // Bounded per-thread cache of plain text only. Stack data, language and live
    // pack glyphs are still resolved by the caller before each lookup.
    private static final ThreadLocal<Match[]> RECENT=ThreadLocal.withInitial(()->new Match[512]);
    public static String normalize(String text) {
        return SEPARATORS.matcher(MARKS.matcher(Normalizer.normalize(text.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)).replaceAll("")).replaceAll("_");
    }
    public static int color(String text) {
        return COLORS.getOrDefault(match(text), 0);
    }
    public static String match(String text) {
        if (text == null) { return ""; }
        Match[] cache=RECENT.get();
        int slot=text.hashCode()&(cache.length-1);
        Match previous=cache[slot];
        if(previous!=null&&previous.input.equals(text))return previous.rarity;
        String normalized = "_" + normalize(text) + "_";
        String best = ""; int last = -1;
        int index=0;
        for (String rarity : COLORS.keySet()) {
            int position = normalized.lastIndexOf(TOKENS[index++]);
            if (position >= 0 && (rarity.length() > best.length() || rarity.length() == best.length() && position > last)) { best = rarity; last = position; }
        }
        if(text.length()<=256)cache[slot]=new Match(text,best);
        return best;
    }
}
