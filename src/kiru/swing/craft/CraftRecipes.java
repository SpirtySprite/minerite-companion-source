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
        add("gold_block","Bloc d’or","minecraft:gold_block","",List.of(new Ingredient("gold",9)));
        add("commun_ore","Émeraude commune","minecraft:emerald","",List.of());
        for(String tier:List.of("peu_commun","rare","super_rare","epique","elite"))
            custom(tier+"_ore","Minerai "+tier.replace('_',' '),List.of());
        for(String tier:List.of("astrallyth","excellyth","primordial","astral","celeste","divin","nebullyth","spectral","pulsar","void")){
            String part=tier+"_fragment";
            custom(part,"Fragment "+tier,List.of());
            List<Ingredient> cost=switch(tier){
                case "astrallyth","nebullyth" -> List.of(new Ingredient(part,9));
                case "excellyth" -> List.of(new Ingredient("gold_block",4),new Ingredient(part,4));
                case "spectral","pulsar","void" -> List.of(new Ingredient(part,8),new Ingredient(previous,1));
                default -> List.of(new Ingredient(part,2),new Ingredient(previous,2));
            };
            previous=tier+"_ingot";
            custom(previous,"Lingot "+tier,cost);
        }
    }
    private static void custom(String id,String name,List<Ingredient> cost){
        add(id,name,"minecraft:paper","nexo:"+id,cost);
    }
    private static void add(String id,String name,String material,String model,List<Ingredient> recipe){ITEMS.put(id,new Item(id,name,material,model,recipe));}
    public static List<Item> crafts(){return ITEMS.values().stream().filter(i->i.id().equals("netherite")||TIERS.stream().anyMatch(t->i.id().equals(t+"_ingot"))).toList();}
    public static String withGlyphs(String name,Map<String,String> glyphs){
        for(var glyph:glyphs.entrySet())if(name.contains(glyph.getKey()))
            name=name.replace(glyph.getKey()," "+glyph.getValue().replace('_',' ')+" ");
        return name;
    }
    /** Some pack versions encode the tier in the item title rather than the model. */
    static String namedResource(String name,Map<String,String> glyphs){
        String text=kiru.swing.wiki.WikiCatalog.normalize(withGlyphs(name,glyphs).replaceAll("§.",""))
            .replaceAll("[^a-z]+"," ").strip();
        String key;
        if(text.startsWith("fragment "))key=text.replaceFirst("^fragment (?:de netherite |de |d )?","")+"_fragment";
        else if(text.startsWith("lingot "))key=text.replaceFirst("^lingot (?:de netherite |de |d )?","")+"_ingot";
        else if(text.startsWith("minerai ")||text.startsWith("emeraude "))key=text.substring(text.indexOf(' ')+1)+"_ore";
        else return "";
        key=key.replace(' ','_');
        return ITEMS.containsKey(key)?key:"";
    }
    public static String identify(String material,String model){
        for(var item:ITEMS.values())if(!item.model().isEmpty()&&item.model().equals(model))return item.id();
        for(var item:ITEMS.values())if(item.model().isEmpty()&&item.material().equals(material)&&(model.isEmpty()||model.equals(material)))return item.id();
        return "";
    }
}
