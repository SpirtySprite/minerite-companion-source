package kiru.swing.hud;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;


public final class ServerCounterRules {
    public enum Counter { MONEY, GEMS, PRESTIGE }
    // One boss bar can be read by the native overlay, Ultralight, wallet and planner in the same frame.
    // Key by its full text so in-place component updates invalidate immediately.
    private static final LinkedHashMap<String,Map<Counter,String>> recent=new LinkedHashMap<>(16,.75f,true);
    private static final Pattern STYLE=Pattern.compile("§.");
    private static final Pattern LEADING=Pattern.compile("^[\\s:»|$€]+");
    private static final Pattern TRAILING=Pattern.compile("[\\s|$€]+$");
    private static final Pattern WHOLE_BALANCE=Pattern.compile("[0-9]+(?:[,. \u00a0\u202f][0-9]{3})*");
    public static String displayBalance(String raw){
        if(raw.length()<4 || !WHOLE_BALANCE.matcher(raw).matches())return raw;
        String digits=raw.replace(",","").replace(".","").replace(" ","").replace("\u00a0","").replace("\u202f","");
        return HudNumbers.compact(new java.math.BigDecimal(digits));
    }
    private static final Pattern VALUE=Pattern.compile("[0-9]+(?:[,. \\u00a0\\u202f][0-9]+)*(?:[kKmMbBtT])?");
    public static int[] position(int screenWidth,int cellWidth,int cellHeight,int index){
        int columns=Math.clamp((screenWidth-16)/(cellWidth+6),1,3);
        int row=index/columns,count=Math.min(columns,3-row*columns);
        return new int[]{(screenWidth-count*cellWidth-(count-1)*6)/2+(index%columns)*(cellWidth+6),row*(cellHeight+6)};
    }
    public static Counter icon(int cp){return switch(cp){
        case 0xa447,0xa419,0xa5c0,0xa491 -> Counter.MONEY;
        case 0xe01d,0xa43b -> Counter.GEMS;
        case 0xa437,0xa5ba -> Counter.PRESTIGE;
        default -> null;
    };}
    public static Map<Counter,String> parse(String text){
        if(text.length()>512)return decode(text);
        synchronized(recent){
            var hit=recent.get(text);
            if(hit!=null)return hit;
            var parsed=decode(text);
            if(recent.size()>=16)recent.pollFirstEntry();
            recent.put(text,parsed);
            return parsed;
        }
    }
    private static Map<Counter,String> decode(String text){
        var result=new EnumMap<Counter,String>(Counter.class);
        String plain=text.indexOf('§')<0?text:STYLE.matcher(text).replaceAll("");
        for(int i=0;i<plain.length();i++){
            Counter counter=icon(plain.charAt(i));if(counter==null)continue;
            int end=i+1;while(end<plain.length()&&icon(plain.charAt(end))==null)end++;
            var cleaned=new StringBuilder(end-i);
            for(int j=i+1;j<end;){
                int cp=plain.codePointAt(j);
                j+=Character.charCount(cp);
                int category=Character.getType(cp);
                if((cp<0xb001||cp>0xb014)&&category!=Character.PRIVATE_USE&&category!=Character.FORMAT)
                    cleaned.appendCodePoint(cp);
            }
            String segment=LEADING.matcher(cleaned.toString().strip()).replaceFirst("");
            segment=TRAILING.matcher(segment).replaceFirst("");
            if(!VALUE.matcher(segment).matches()||result.put(counter,segment)!=null)return Map.of();
            i=end-1;
        }
        return Map.copyOf(result);
    }
}
