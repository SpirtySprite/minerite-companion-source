package kiru.swing.menus;
import java.util.Map;
public final class AuctionRules {
    private static final java.util.regex.Pattern EXPIRY=java.util.regex.Pattern.compile(
        "(?:expire dans|expires in|temps restant|time remaining)\\s*:\\s*(?:\\d+\\s*(?:jours?|j|days?|d|heures?|hours?|h|minutes?|min|m|secondes?|seconds?|sec|s)\\s*)+");

    public static boolean expiry(String text){
        return EXPIRY.matcher(MenuRules.normalize(text).replaceFirst("^[^a-z0-9]+", "")).matches();
    }
    public static int direction(String text){
        String n=MenuRules.normalize(text);
        if(n.matches(".*(?:page suivante|next page|suivant|next).*"))return 1;
        if(n.matches(".*(?:page precedente|previous page|precedent|previous).*"))return -1;
        return 0;
    }
    public static boolean refresh(String text){String n=MenuRules.normalize(text);return n.contains("actualis")||n.contains("refresh")||n.contains("rafraich");}
    public static boolean matches(String text,String query,Map<String,String> glyphs){
        return matchesSearch(searchText(text,glyphs),searchTokens(query));
    }
    public static String searchText(String text,Map<String,String> glyphs){
        for(var glyph:glyphs.entrySet())text=text.replace(glyph.getKey()," "+glyph.getValue().replace('_',' ')+" ");
        return MenuRules.normalize(text).replace('_',' ');
    }
    public static String[] searchTokens(String query){return MenuRules.normalize(query).split("\\s+");}
    public static boolean matchesSearch(String haystack,String[] tokens){
        for(String token:tokens)if(!haystack.contains(token))return false;
        return true;
    }
}
