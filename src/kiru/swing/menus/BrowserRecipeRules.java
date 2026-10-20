package kiru.swing.menus;
import java.util.*;
 
public final class BrowserRecipeRules {
    private static final List<Set<String>> FAMILIES=List.of(
        Set.of("coal","coal_block"),Set.of("iron_ingot","iron_nugget","iron_block"),Set.of("gold_ingot","gold_nugget","gold_block"),
        Set.of("copper_ingot","copper_nugget","copper_block"),Set.of("diamond","diamond_block"),Set.of("emerald","emerald_block"),
        Set.of("lapis_lazuli","lapis_block"),Set.of("redstone","redstone_block"),Set.of("netherite_ingot","netherite_block"),
        Set.of("raw_iron","raw_iron_block"),Set.of("raw_gold","raw_gold_block"),Set.of("raw_copper","raw_copper_block"),Set.of("quartz","quartz_block"),Set.of("amethyst_shard","amethyst_block")
    );
    public static boolean custom(String item,String model,boolean metadata){return metadata||model!=null&&!model.isBlank()&&!model.equals(item);}
    public static boolean conversion(String output,List<String> ingredients){
        if(output.equals("minecraft:netherite_ingot")&&ingredients.stream().allMatch(i->i.equals("minecraft:gold_ingot")||i.equals("minecraft:netherite_scrap")))return !ingredients.isEmpty();
        for(var family:FAMILIES)if(family.contains(path(output))&&!ingredients.isEmpty()&&ingredients.stream().allMatch(i->i.startsWith("minecraft:")&&family.contains(path(i)))&&ingredients.stream().anyMatch(i->!i.equals(output)))return true;
        return false;
    }
    private static String path(String id){return id.startsWith("minecraft:")?id.substring(10):"";}
}
