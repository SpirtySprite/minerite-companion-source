package kiru.swing.craft;
import java.util.*;
public final class CraftRecipes {
    public record Ingredient(String id,long amount){}
    public record Item(String id,String name,String material,String model,List<Ingredient> recipe){}
    public static final List<String> TIERS=List.of("legendaire","ultime","antique","mythique","ancestral");
    public static final Map<String,Item> ITEMS=new LinkedHashMap<>();
    static{
        add("gold","Gold ingot","minecraft:gold_ingot","",List.of());add("scrap","Netherite scrap","minecraft:netherite_scrap","",List.of());
        add("netherite","Netherite ingot","minecraft:netherite_ingot","",List.of(new Ingredient("gold",4),new Ingredient("scrap",4)));
        String previous="netherite";String[] names={"Legendary","Ultimate","Antique","Mythical","Ancestral"};
        for(int i=0;i<TIERS.size();i++){String tier=TIERS.get(i),fragment=tier+"_fragment",ingot=tier+"_ingot";
            add(fragment,names[i]+" netherite fragment","minecraft:paper","nexo:"+fragment,List.of());
            add(ingot,names[i]+" netherite ingot","minecraft:paper","nexo:"+ingot,List.of(new Ingredient(previous,4),new Ingredient(fragment,4)));previous=ingot;
        }
    }
    private static void add(String id,String name,String material,String model,List<Ingredient> recipe){ITEMS.put(id,new Item(id,name,material,model,recipe));}
    public static List<Item> crafts(){return ITEMS.values().stream().filter(i->!i.recipe().isEmpty()).toList();}
    public static String identify(String material,String model){
        for(var item:ITEMS.values())if(!item.model().isEmpty()&&item.model().equals(model))return item.id();
        for(var item:ITEMS.values())if(item.model().isEmpty()&&item.material().equals(material)&&(model.isEmpty()||model.equals(material)))return item.id();
        return "";
    }
}
