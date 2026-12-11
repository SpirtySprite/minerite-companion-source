package kiru.swing.menus;

import java.util.List;
import java.util.Comparator;
import java.util.regex.Pattern;


public final class UpgradeRules {
    public record Rank(int current,int maximum,boolean inTitle){}
    public record Row(PurchaseRules.Cell icon,PurchaseRules.Cell action,Rank rank,String cost,String condition,boolean maxed,String searchable){}
    private static final Pattern COST=Pattern.compile("(?iu)^[^\\p{L}\\p{N}]*(?:co[uû]t|cost|prix|price)(?:\\s*[:：»→-]\\s*|\\s+(?=[0-9$€]))(.+)$");
    private static final Pattern LEVEL_COST=Pattern.compile("(?iu)^(?:(?:améliorer|upgrade)\\s*[·:»-]\\s*)?([0-9]+(?:[ .,\\u00a0\\u202f][0-9]{3})*\\s+(?:niveaux?|levels?|lvl))$");
    private static final Pattern RANK=Pattern.compile("(\\d{1,8})\\s*/\\s*(\\d{1,8})$");
    private static final Pattern CONDITION=Pattern.compile("(?iu)^[^\\p{L}\\p{N}]*(?:conditions?|pr[ée]requis|requis|niveau requis|requirements?|requires)\\s*[:：»]\\s*(.+)$");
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
        var rows=MenuRules.groups(eligible,MenuRules.Kind.UPGRADES,PurchaseRules.Cell::slot).stream()
            .filter(g->g.size()>1)

            .map(g->{
                var icon=g.getFirst();var action=g.getLast();
                var text=g.stream().map(c->c.name()+" "+String.join(" ",c.lore())).collect(java.util.stream.Collectors.joining(" "));
                return new Row(icon,action,rank(icon),cost(action),condition(action),maxed(action),MenuRules.normalize(text));
            }).toList();
        return filter(rows,query);
    }
    public static List<Row> filter(List<Row> rows,String query){
        String phrase=MenuRules.normalize(query);
        if(phrase.isEmpty())return rows;
        var tokens=AuctionRules.searchTokens(phrase);
        return rows.stream().filter(row->AuctionRules.matchesSearch(row.searchable(),tokens))
            .sorted(Comparator.comparing(row->!row.searchable().contains(phrase))).toList();
    }
    private static Rank rank(PurchaseRules.Cell icon){
        var title=MenuRules.normalize(icon.name());
        var end=RANK.matcher(title);
        if(end.find()&&(end.start()==0||" -·:»–—".indexOf(title.charAt(end.start()-1))>=0))return rank(end,true);
        for(var line:icon.lore()){
            String text=MenuRules.normalize(line).replaceFirst("^[^a-z0-9]+","");
            if(!text.matches("(?:niveau(?: actuel)?|(?:current )?level|progression)\\s*[:»]?\\s*\\d+\\s*/\\s*\\d+"))continue;
            var pair=RANK.matcher(text);if(pair.find())return rank(pair,false);
        }
        return null;
    }
    private static Rank rank(java.util.regex.Matcher pair,boolean inTitle){
        int current=Integer.parseInt(pair.group(1)),maximum=Integer.parseInt(pair.group(2));
        return maximum>0&&current<=maximum?new Rank(current,maximum,inTitle):null;
    }
    private static String condition(PurchaseRules.Cell action){
        for(var line:action.lore()){
            var match=CONDITION.matcher(line.replaceAll("§.","").strip());
            if(match.matches())return match.group().strip();
        }
        return "";
    }
    public static boolean maxed(PurchaseRules.Cell action){
        String text=MenuRules.normalize(action.name()+" "+String.join(" ",action.lore()));
        return text.matches(".*(?:max(?:imum)?\\s+atteint|max(?:imum)?\\s+reached|niveau(?:x)?\\s+max(?:imum)?\\s+atteint|amelioration\\s+maximale|maxed(?: out)?).*")
            ||text.matches("(?:niveau(?:x)? |level )?max(?:imum)?[ !.]*");
    }
    public static String cost(PurchaseRules.Cell action){
        var lines=new java.util.ArrayList<String>();lines.add(action.name());lines.addAll(action.lore());
        for(String line:lines){var match=COST.matcher(line.replaceAll("§.","").strip());if(match.matches())return match.group(1).strip();}
        for(String line:lines){var match=LEVEL_COST.matcher(line.replaceAll("§.","").strip());if(match.matches())return match.group(1);}
        return "";
    }
    public static String label(PurchaseRules.Cell action){
        if(maxed(action))return "Niveau max atteint";
        String price=cost(action);
        return price.isEmpty()?"Améliorer":"Améliorer · "+price;
    }
}
