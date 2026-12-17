package kiru.swing.modules;

import com.google.gson.JsonParser;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Display;
import net.minecraft.world.item.Items;
import kiru.swing.cosmetics.PetSkin;
import kiru.swing.hud.SettingsScreen;

public final class PetStudio {
    private static final Set<UUID> parts=new HashSet<>();
    private static UUID anchor;
    private static String status="Aucun compagnon associé";
    public static boolean enabled(){return ModuleSettings.data.petStudio && RemoteModules.allowed("petstudio");}
    static void toggle(){ModuleSettings.data.petStudio=!ModuleSettings.data.petStudio;ModuleSettings.save();}
    static void reset(){
        parts.clear();anchor=null;status="Aucun compagnon associé";
    }
    static void tick(){
        var mc=Minecraft.getInstance();
        if(anchor!=null && (mc.level==null || mc.level.getEntity(anchor)==null))reset();
    }
    public static int role(Display e){
        if(anchor==null || !enabled() || !parts.contains(e.getUUID()))return 0;
        return e.getUUID().equals(anchor)?1:2;
    }
    private static Map<Integer,String> models(Minecraft mc){
        var result=new HashMap<Integer,String>();
        var resource=mc.getResourceManager().getResource(Identifier.parse("minecraft:items/leather_horse_armor.json"));
        if(resource.isPresent())try(var r=resource.get().openAsReader()){
            var model=JsonParser.parseReader(r).getAsJsonObject().getAsJsonObject("model");
            if(model.has("entries"))for(var item:model.getAsJsonArray("entries")){
                var entry=item.getAsJsonObject();
                var path=entry.getAsJsonObject("model").get("model");
                if(path!=null && path.isJsonPrimitive())result.put(entry.get("threshold").getAsInt(),path.getAsString());
            }
        }catch(Exception ex){result.clear();}
        return result;
    }
    private static String path(Display.ItemDisplay e,Map<Integer,String> models){
        var state=e.itemRenderState();
        if(state==null)return "";
        var stack=state.itemStack();
        var id=stack.get(DataComponents.ITEM_MODEL);
        if(id!=null && id.getNamespace().equals("modelengine"))return id.toString();
        var data=stack.get(DataComponents.CUSTOM_MODEL_DATA);
        if(!stack.is(Items.LEATHER_HORSE_ARMOR)||data==null||data.getFloat(0)==null)return "";
        return models.getOrDefault(data.getFloat(0).intValue(),"");
    }
    static String bind(){
        var mc=Minecraft.getInstance();
        var p=mc.player;
        if(p==null || mc.level==null)return "Rejoignez le serveur";
        if(mc.level.players().stream().anyMatch(other->other!=p && other.distanceToSqr(p)<144))return "Éloignez-vous des autres joueurs (12 blocs)";
        var models=models(mc);
        var selected=new HashSet<UUID>();
        var bones=new HashSet<String>();
        UUID root=null;
        String found=null;
        for(var e:mc.level.getEntitiesOfClass(Display.ItemDisplay.class,p.getBoundingBox().inflate(6))){
            String path=path(e,models);
            if(!path.startsWith("modelengine:cubee-") || !path.contains("/"))continue;
            String name=path.substring("modelengine:cubee-".length(),path.indexOf('/'));
            if((found!=null&&!found.equals(name))||!bones.add(path))return "Plusieurs compagnons possibles";
            found=name;
            selected.add(e.getUUID());
            if(root==null || path.endsWith("/head") || path.endsWith("/body"))root=e.getUUID();
        }
        if(root==null || selected.size()<2)return "Aucun Cubee identifiable à proximité";
        if(!PetSkin.ready())return "Modèle local indisponible";
        parts.clear();parts.addAll(selected);anchor=root;
        ModuleSettings.data.petStudio=true;ModuleSettings.save();
        return found+" · "+parts.size()+" éléments";
    }
    static final class Options extends SettingsScreen {
        Options(){super("Pet Studio","Isolez-vous avec votre Cubee équipé avant de l’associer. Le changement reste local.");}
        @Override protected void describe(){
            group("Compagnon du serveur");
            toggle("Remplacer le modèle","Uniquement le groupe associé",PetStudio::enabled,PetStudio::toggle);
            info("Association","À refaire après une réapparition ou un changement de monde",()->status);
            action("Associer mon Cubee","Un seul compagnon à moins de 6 blocs, sans autre joueur à proximité",()->"Associer",()->message=status=bind());
            action("Apparence","Parcourir les huit modèles animés de Vector",PetSkin::name,PetSkin::next);
            action("Retirer l’association","Rétablir le modèle du serveur",()->"Retirer",PetStudio::reset);
        }
    }
}
