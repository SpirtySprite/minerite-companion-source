package kiru.swing.stats;

import java.util.Locale;
import java.util.regex.Pattern;

 
public final class MiningDropRules {
    private static final Pattern TOOL = Pattern.compile("(?:^|[/_-])(?:pickaxe|pickaxes|cisaille|cisailles)(?:$|[/_-])");
    public static boolean excluded(String item,String model){
        String base=path(item),custom=path(model);
        if(base.equals("shulker_box")||base.endsWith("_shulker_box")||base.endsWith("_pickaxe"))return true;
        if(custom.equals("shulker_box")||custom.contains("shulker_box/")||custom.endsWith("_shulker_box"))return true;
        if(TOOL.matcher(custom).find())return true;
        
        return model!=null&&model.startsWith("kiru_library:")&&(custom.startsWith("imports/")||custom.startsWith("astrea/")||custom.startsWith("minerite/")||custom.startsWith("skins/"));
    }
    private static String path(String identifier){
        if(identifier==null)return "";
        int colon=identifier.indexOf(':');return identifier.substring(colon+1).toLowerCase(Locale.ROOT);
    }
}
