package kiru.swing.menus;

import java.util.List;
import java.util.regex.Pattern;

public final class AutosellRules {
    public enum State { ENABLED, DISABLED, UNKNOWN }
    public record Rule(State state,String price,boolean opensSettings){}
    private static final Pattern CONFIGURE=Pattern.compile("\\b(?:cliquez|cliquer|clic|click)\\b.*\\b(?:configurer|parametrer|configure|settings|reglages)\\b");
    private static final Pattern STATE=Pattern.compile(
        "^[^a-z0-9]*(?:(?:etat(?: de la vente)?|statut|status|state|vente(?: auto(?:matique)?)?|auto[- ]?sell|automatic sale|selling)\\b[^a-z0-9]*){0,2}"+
        "(activee?|actif|enabled|on|oui|desactivee?|inactive?|inactif|disabled|off|non|non activee?|pas activee?|not enabled|not active)"+
        "(?:[^a-z0-9]*(?:(?:clic|click|cliquez)\\b.*)?)$");

    public static Rule read(List<String> lore){
        State state=State.UNKNOWN;
        boolean opensSettings=false,conflict=false;
        for(String line:lore){
            String text=MenuRules.normalize(line);
            if(CONFIGURE.matcher(text).find())opensSettings=true;
            var match=STATE.matcher(text);
            if(!match.matches())continue;
            State next=switch(match.group(1)){
                case "active","activee","actif","enabled","on","oui" -> State.ENABLED;
                default -> State.DISABLED;
            };
            if(state!=State.UNKNOWN&&state!=next)conflict=true;
            state=next;
        }
        return new Rule(conflict?State.UNKNOWN:state,AuctionRules.terms(lore).price(),opensSettings);
    }

    private AutosellRules(){}
}
