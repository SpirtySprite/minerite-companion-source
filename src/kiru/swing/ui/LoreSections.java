package kiru.swing.ui;

import java.text.Normalizer;
import java.util.Locale;
import java.util.OptionalDouble;
import java.util.regex.Pattern;

public final class LoreSections {
    public enum Kind { BODY, SEPARATOR, HEADING, STAT, REQUIREMENT, ACTION, ENCHANTMENT }
    private static final Pattern FRACTION=Pattern.compile("(?<![\\d.,])([0-9]+)\\s*/\\s*([0-9]+)(?![\\d.,])");
    public static OptionalDouble progress(String text){
        var match=FRACTION.matcher(text==null?"":text.replaceAll("§.",""));
        if(!match.find())return OptionalDouble.empty();
        try{
            double value=Double.parseDouble(match.group(1)),maximum=Double.parseDouble(match.group(2));
            return Double.isFinite(value)&&Double.isFinite(maximum)&&maximum>0&&value<=maximum?OptionalDouble.of(value/maximum):OptionalDouble.empty();
        }catch(NumberFormatException ignored){return OptionalDouble.empty();}
    }
    public static Kind classify(String text){
        String value=Normalizer.normalize(text==null?"":text,Normalizer.Form.NFD).replaceAll("\\p{M}|§.","").strip().toLowerCase(Locale.ROOT);
        if(value.isEmpty()||value.matches("[\\s─━═_\\-•·]+"))return Kind.SEPARATOR;
        if(value.matches(".*\\b(clic|click|appuyez|maintenir|shift|maj)\\b.*"))return Kind.ACTION;
        if(value.matches(".*\\b(requis|requiert|necessaire|requirements?|objectifs?|evolution|conditions?)\\b.*"))return Kind.REQUIREMENT;
        if(value.endsWith(":")&&!value.matches(".*\\d.*"))return Kind.HEADING;
        if(value.matches(".*\\b(niveau|level|minage|vitesse|fortune|experience|durabilite|prix|cout|solde|degats|bonus|prestige)\\b.*")&&value.matches(".*\\d.*"))return Kind.STAT;
        return Kind.BODY;
    }
    private LoreSections(){}
}
