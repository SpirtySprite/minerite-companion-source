package kiru.swing.update;

import com.google.gson.*;
import java.util.function.Function;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.metadata.version.VersionPredicate;

public final class UpdateCompatibility {
    public static boolean matches(JsonObject metadata,Function<String,String> installed){
        try{
            var dependencies=metadata.getAsJsonObject("depends");if(dependencies==null)return false;
            for(var entry:dependencies.entrySet()){
                String actual=installed.apply(entry.getKey());if(actual==null)return false;
                var version=Version.parse(actual);var requirement=entry.getValue();boolean accepted=false;
                if(requirement.isJsonArray()){
                    for(var alternative:requirement.getAsJsonArray())if(VersionPredicate.parse(alternative.getAsString()).test(version)){accepted=true;break;}
                }else accepted=VersionPredicate.parse(requirement.getAsString()).test(version);
                if(!accepted)return false;
            }
            return true;
        }catch(Exception failure){return false;}
    }
    private UpdateCompatibility(){}
}
