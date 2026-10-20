package kiru.swing.menus;
import java.util.*;
import com.google.gson.*;
 
public final class VanillaRecipeReferences {
    public record Recipe(String output,int count,List<List<String>> ingredients,String station){}
    private static List<Recipe> loaded;
    public static synchronized List<Recipe> all(){
        if(loaded!=null)return loaded;var result=new ArrayList<Recipe>();
        try(var index=VanillaRecipeReferences.class.getResourceAsStream("/assets/kiru/vanilla-recipe-index.json")){
            if(index==null)return List.of();
            var ids=JsonParser.parseReader(new java.io.InputStreamReader(index,java.nio.charset.StandardCharsets.UTF_8)).getAsJsonArray();
            for(var id:ids)try(var stream=VanillaRecipeReferences.class.getResourceAsStream("/data/minecraft/recipe/"+id.getAsString()+".json")){
                if(stream==null)continue;var recipe=parse(JsonParser.parseReader(new java.io.InputStreamReader(stream,java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject());if(recipe!=null)result.add(recipe);
            }catch(RuntimeException ignored){}
        }catch(java.io.IOException ignored){}
        loaded=List.copyOf(result);return loaded;
    }
    public static Recipe parse(JsonObject data){
        if(!data.has("result")||!data.has("type"))return null;
        var result=data.get("result");String output;int count=1;
        if(result.isJsonPrimitive())output=result.getAsString();else{
            var object=result.getAsJsonObject();if(!object.has("id")||object.has("components"))return null;
            output=object.get("id").getAsString();if(object.has("count"))count=object.get("count").getAsInt();
        }
        var ingredients=new ArrayList<List<String>>(Collections.nCopies(9,List.of()));String station;
        switch(data.get("type").getAsString()){
            case "minecraft:crafting_shaped"->{
                var pattern=data.getAsJsonArray("pattern");int height=pattern.size(),width=pattern.get(0).getAsString().length();if(width<1||width>3||height<1||height>3)return null;
                var keys=data.getAsJsonObject("key");for(int row=0;row<height;row++)for(int col=0;col<width;col++){
                    char symbol=pattern.get(row).getAsString().charAt(col);if(symbol==' ')continue;var value=keys.get(String.valueOf(symbol));if(value==null)return null;
                    int slot=MenuRules.recipeGridSlot(row*width+col,width,height,true)-1;ingredients.set(slot,ingredient(value));
                }station="Table de fabrication";
            }
            case "minecraft:crafting_shapeless"->{var list=data.getAsJsonArray("ingredients");if(list.size()>9)return null;for(int i=0;i<list.size();i++)ingredients.set(i,ingredient(list.get(i)));station="Fabrication sans disposition";}
            case "minecraft:smelting","minecraft:blasting","minecraft:smoking","minecraft:campfire_cooking"->{
                ingredients.set(4,ingredient(data.get("ingredient")));ingredients.set(7,List.of("minecraft:coal"));
                station=switch(data.get("type").getAsString()){case "minecraft:blasting"->"Haut fourneau";case "minecraft:smoking"->"Fumoir";case "minecraft:campfire_cooking"->"Feu de camp";default->"Four";};
                if(data.get("type").getAsString().equals("minecraft:campfire_cooking"))ingredients.set(7,List.of());
            }
            case "minecraft:stonecutting"->{ingredients.set(4,ingredient(data.get("ingredient")));station="Tailleur de pierre";}
            case "minecraft:smithing_transform"->{ingredients.set(3,ingredient(data.get("template")));ingredients.set(4,ingredient(data.get("base")));ingredients.set(5,ingredient(data.get("addition")));station="Table de forge";}
            default->{return null;}
        }
        return new Recipe(output,count,List.copyOf(ingredients),station);
    }
    private static List<String> ingredient(JsonElement value){
        if(value==null||value.isJsonNull())return List.of();
        if(value.isJsonPrimitive())return List.of(value.getAsString());
        if(value.isJsonArray()){var result=new ArrayList<String>();for(var option:value.getAsJsonArray())result.addAll(ingredient(option));return List.copyOf(result);}
        var object=value.getAsJsonObject();return object.has("item")?List.of(object.get("item").getAsString()):object.has("tag")?List.of("#"+object.get("tag").getAsString()):List.of();
    }
}
