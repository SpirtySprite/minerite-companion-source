package kiru.swing.menus;

import java.util.List;


public final class PurchaseRules {
    public record Cell(int slot,String item,String name,List<String> lore){}
    public record Controls(Cell product,Cell confirm,Cell cancel,List<Cell> amounts,List<Cell> extras,boolean quantity){}
    public record Prices(String unit,String total,String quoted){}
    public static Prices prices(Cell product,Cell confirm){
        String unit="",total="",quoted="";
        for(var cell:new Cell[]{product,confirm}){
            if(cell==null)continue;
            for(String line:cell.lore()){
                int split=line.replace('：',':').indexOf(':');
                if(split<=0)continue;
                String key=MenuRules.normalize(line.substring(0,split)).replaceFirst("^[^a-z]+","").strip();
                String value=line.substring(split+1).strip();
                switch(key){
                    case "prix unitaire","prix a l'unite","prix a l’unite","unit price","price each" -> {if(unit.isEmpty())unit=value;}
                    case "total","prix total","cout total","total price","total cost" -> {if(total.isEmpty())total=value;}
                    case "prix","prix de vente","price","sale price" -> {if(quoted.isEmpty())quoted=value;}
                }
            }
        }
        if(unit.isEmpty()&&total.isEmpty()&&quoted.isEmpty()){
            if(product!=null)quoted=AuctionRules.terms(product.lore()).price();
            if(quoted.isEmpty()&&confirm!=null)quoted=AuctionRules.terms(confirm.lore()).price();
        }
        return new Prices(unit,total,quoted);
    }
    public static int delta(String name){
        String value=MenuRules.normalize(name).replace('−','-').replace(" ","");
        if(!value.matches("[+-][1-9][0-9]{0,6}"))return 0;
        try{return Integer.parseInt(value);}catch(NumberFormatException invalid){return 0;}
    }
    public static boolean plainPane(Cell cell){
        if(!cell.item().endsWith("_stained_glass_pane")&&!cell.item().equals("minecraft:glass_pane"))return false;
        if(delta(cell.name())!=0||!cell.lore().isEmpty())return false;
        String name=MenuRules.normalize(cell.name()).replace('_',' ');
        String id=cell.item().substring(cell.item().indexOf(':')+1).replace('_',' ');
        return name.isEmpty()||name.equals(id)||name.equals("gray stained glass pane")||name.equals("vitre grise")||name.equals("vitre teintee en gris");
    }
    private static boolean green(Cell cell){return cell.item().matches("minecraft:(?:lime|green)_stained_glass(?:_pane)?");}
    private static boolean red(Cell cell){return cell.item().matches("minecraft:red_stained_glass(?:_pane)?");}
    public static boolean confirmationTitle(String title){
        String text=MenuRules.normalize(title);
        return text.startsWith("achat de ")||text.equals("confirm purchase")||text.equals("confirm purchase?")
            ||text.equals("confirmer l'achat")||text.equals("confirmer l’achat")||text.equals("purchase confirmation");
    }
    private static boolean confirm(Cell cell){
        String name=MenuRules.normalize(cell.name());
        return delta(name)==0&&(green(cell)||name.matches(".*\\b(?:confirmer|confirm|acheter|buy|valider|accept)\\b.*"));
    }
    private static boolean cancel(Cell cell){
        String name=MenuRules.normalize(cell.name());
        return delta(name)==0&&(red(cell)||name.matches(".*\\b(?:annuler|cancel|refuser|decline)\\b.*"));
    }
    public static boolean quantity(List<Cell> cells){return cells.stream().anyMatch(c->delta(c.name())>0)&&cells.stream().anyMatch(c->delta(c.name())<0);}
    public static String quantityText(Cell cell){
        if(cell==null)return "";
        var pattern=java.util.regex.Pattern.compile("(?:quantite|quantity|amount)\\s*[:x×]?\\s*([0-9][0-9 ,.]*)");
        for(String line:cell.lore()){
            var match=pattern.matcher(MenuRules.normalize(line));if(match.find())return match.group(1).strip();
        }
        return "";
    }
    public static Controls controls(List<Cell> cells,int size){
        boolean quantity=quantity(cells);
        var amounts=cells.stream().filter(c->delta(c.name())!=0).toList();
        Cell yes=cells.stream().filter(PurchaseRules::confirm).findFirst().orElse(null);
        Cell no=cells.stream().filter(PurchaseRules::cancel).findFirst().orElse(null);
        Cell product=cells.stream().filter(c->!plainPane(c)&&delta(c.name())==0&&!confirm(c)&&!cancel(c)
            &&!c.item().equals("minecraft:barrier")&&!c.item().equals("minecraft:arrow"))
            .min(java.util.Comparator.comparingInt(c->Math.abs(c.slot()-size/2))).orElse(null);
        Cell target=product;
        var extras=cells.stream().filter(c->c!=target&&!amounts.contains(c)&&!confirm(c)&&!cancel(c)&&!plainPane(c)).toList();
        return new Controls(product,yes,no,amounts,extras,quantity);
    }
}
