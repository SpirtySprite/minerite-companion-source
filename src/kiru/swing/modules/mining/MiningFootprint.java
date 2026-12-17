package kiru.swing.modules.mining;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

public record MiningFootprint(int width,int height,int depth) {
    private static final Pattern LEVEL=Pattern.compile("^minage\\s*(?:[:»=\\-]\\s*)?(1|2|3|iii|ii|i)(?![a-z0-9])");
    private static final Pattern DIMENSIONS=Pattern.compile("(?:zone(?: de minage)?|minage|mining(?: area)?|gabarit)\\s*[:=»\\-]?\\s*(\\d+)\\s*[x×]\\s*(\\d+)\\s*[x×]\\s*(\\d+)(?!\\d)");
    public MiningFootprint {
        if(width<1||width>9||height<1||height>9||depth<1||depth>5)throw new IllegalArgumentException("Invalid mining dimensions");
    }
    public static MiningFootprint fromLore(List<String> lines){
        MiningFootprint fallback=new MiningFootprint(1,1,1);
        for(String line:lines){
            String clean=Normalizer.normalize(line.replaceAll("(?i)§[0-9a-fk-or]",""),Normalizer.Form.NFD).replaceAll("\\p{M}","").replaceAll("[\\p{Co}\\p{Cf}]"," ").toLowerCase(Locale.ROOT).strip().replaceFirst("^[^a-z0-9]+","");
            var dimensions=DIMENSIONS.matcher(clean);
            if(dimensions.find())try{return new MiningFootprint(Integer.parseInt(dimensions.group(1)),Integer.parseInt(dimensions.group(2)),Integer.parseInt(dimensions.group(3)));}catch(IllegalArgumentException ignored){/* Untrusted or unsupported dimensions use the conservative fallback. */}
            var match=LEVEL.matcher(clean);
            if(match.find())fallback=switch(match.group(1)){case "1","i"->new MiningFootprint(3,1,1);case "2","ii"->new MiningFootprint(3,3,2);default->fallback;};
        }
        return fallback;
    }
}
