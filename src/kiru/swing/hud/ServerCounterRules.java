package kiru.swing.hud;

import java.util.EnumMap;
import java.util.Map;
import java.util.regex.Pattern;

 
public final class ServerCounterRules {
    public enum Counter { MONEY, GEMS, PRESTIGE }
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
        var result=new EnumMap<Counter,String>(Counter.class);
        String plain=text.replaceAll("§.","");
        for(int i=0;i<plain.length();i++){
            Counter counter=icon(plain.charAt(i));if(counter==null)continue;
            int end=i+1;while(end<plain.length()&&icon(plain.charAt(end))==null)end++;
            String segment=plain.substring(i+1,end).codePoints()
                
                
                .filter(c->!(c>=0xb001&&c<=0xb014)&&Character.getType(c)!=Character.PRIVATE_USE&&Character.getType(c)!=Character.FORMAT)
                .collect(StringBuilder::new,StringBuilder::appendCodePoint,StringBuilder::append).toString().strip();
            
            segment=segment.replaceAll("^[\\s:»|$€]+","").replaceAll("[\\s|$€]+$","");
            if(!VALUE.matcher(segment).matches()||result.put(counter,segment)!=null)return Map.of();
            i=end-1;
        }
        return Map.copyOf(result);
    }
}
