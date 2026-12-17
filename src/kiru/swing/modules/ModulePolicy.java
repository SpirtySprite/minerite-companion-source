package kiru.swing.modules;

import com.google.gson.*;
import java.util.*;
import kiru.swing.update.UpdateRules;

public final class ModulePolicy {
    public record Rule(String reason,String minimum,String maximum) {
        public boolean matches(String version){return (minimum.isEmpty()||UpdateRules.compare(version,minimum)>=0)&&(maximum.isEmpty()||UpdateRules.compare(version,maximum)<=0);}
    }
    public static Map<String,Rule> parse(String json){
        if(json.length()>32768)throw new IllegalArgumentException("Policy too large");
        var root=JsonParser.parseString(json).getAsJsonObject();
        if(root.get("schema").getAsInt()!=1)throw new IllegalArgumentException("Unknown policy schema");
        var rules=new LinkedHashMap<String,Rule>();
        for(var entry:root.getAsJsonObject("disabled").entrySet()){
            // Older policies can still restrict local cosmetics accessed through the main menu.
            if(!ModuleCatalog.ORDER.contains(entry.getKey())&&!Set.of("addons","cosmetics","localcosmetics").contains(entry.getKey()))continue;
            var value=entry.getValue().getAsJsonObject();
            String reason=value.get("reason").getAsString().strip(),min=text(value,"minimum"),max=text(value,"maximum");
            if(reason.isEmpty()||reason.length()>240||reason.chars().anyMatch(Character::isISOControl)||(!min.isEmpty()&&!UpdateRules.version(min))||(!max.isEmpty()&&!UpdateRules.version(max))||(!min.isEmpty()&&!max.isEmpty()&&UpdateRules.compare(min,max)>0))throw new IllegalArgumentException("Invalid policy rule");
            rules.put(entry.getKey(),new Rule(reason,min,max));
        }
        return Map.copyOf(rules);
    }
    private static String text(JsonObject value,String key){return value.has(key)?value.get(key).getAsString():"";}
    public static Map<String,String> applicable(Map<String,Rule> rules,String version){
        var result=new LinkedHashMap<String,String>();rules.forEach((id,rule)->{if(rule.matches(version))result.put(id,rule.reason());});return Map.copyOf(result);
    }
    private ModulePolicy(){}
}
