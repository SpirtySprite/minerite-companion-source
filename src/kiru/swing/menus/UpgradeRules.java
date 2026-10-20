package kiru.swing.menus;

import java.util.List;
import java.util.Comparator;
import java.util.regex.Pattern;

 
public final class UpgradeRules {
    public record Row(PurchaseRules.Cell icon,PurchaseRules.Cell action){}
    private static final Pattern LEVELS=Pattern.compile("([0-9]+(?:[ .,\\u00a0\\u202f][0-9]{3})*)\\s*(?:niveaux?|levels?|lvl)\\b");
    private static final Pattern COST=Pattern.compile("(?:cout|cost|prix)\\s*[:»→-]?\\s*([0-9]+(?:[ .,\\u00a0\\u202f][0-9]{3})*)");
    public static boolean utility(PurchaseRules.Cell cell){return cell.item().equals("minecraft:nether_star");}
    public static String icon(String name){
        String text=MenuRules.normalize(name);
        if(text.contains("distance")||text.contains("reach"))return "mining_distance";
        if(text.contains("vitesse de minage")||text.contains("mining speed"))return "mining_speed";
        if(text.contains("vitesse")||text.contains("speed"))return "speed";
        return "";
    }
    public static List<Row> rows(List<PurchaseRules.Cell> cells,String query){
        var eligible=cells.stream().filter(c->!utility(c)&&!MenuRules.navigation(c.name(),""))
            .filter(c->!PurchaseRules.plainPane(c)).sorted(Comparator.comparingInt(PurchaseRules.Cell::slot)).toList();
        return MenuRules.groups(eligible,MenuRules.Kind.UPGRADES,PurchaseRules.Cell::slot).stream()
            .filter(g->g.size()>1)
            
            .filter(g->g.stream().anyMatch(c->MenuRules.normalize(c.name()+" "+String.join(" ",c.lore())).contains(MenuRules.normalize(query))))
            .map(g->new Row(g.getFirst(),g.getLast())).toList();
    }
    public static boolean maxed(PurchaseRules.Cell action){
        String text=MenuRules.normalize(action.name()+" "+String.join(" ",action.lore()));
        return text.matches(".*(?:max(?:imum)?\\s+atteint|max(?:imum)?\\s+reached|niveau(?:x)?\\s+max(?:imum)?\\s+atteint|amelioration\\s+maximale|maxed(?: out)?).*")
            ||text.matches("(?:niveau(?:x)? |level )?max(?:imum)?[ !.]*");
    }
    public static String label(PurchaseRules.Cell action){
        if(maxed(action))return "Niveau max atteint";
        var lines=new java.util.ArrayList<String>();lines.add(action.name());lines.addAll(action.lore());
        
        for(String line:lines){var match=COST.matcher(MenuRules.normalize(line));if(match.find())return "Améliorer · "+match.group(1)+" niveaux";}
        for(String line:lines){var match=LEVELS.matcher(MenuRules.normalize(line));if(match.find())return "Améliorer · "+match.group(1)+" niveaux";}
        return "Améliorer";
    }
}
