package kiru.swing.wiki;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import net.fabricmc.loader.api.FabricLoader;

 
public final class WikiLibrary {
    private static WikiCatalog catalog;
    private static final Set<String> favourites=new LinkedHashSet<>();
    private static boolean loaded;
    private static final Path FILE=FabricLoader.getInstance().getGameDir().resolve("kiru/wiki-favourites.json");
    public static String error="";
    public static WikiCatalog catalog(){
        if(catalog==null)try(var stream=WikiLibrary.class.getResourceAsStream("/assets/kiru/wiki.json")){
            if(stream==null)throw new IllegalStateException("Missing wiki snapshot");
            catalog=WikiCatalog.read(new java.io.InputStreamReader(stream,StandardCharsets.UTF_8));
        }catch(Exception failure){throw new IllegalStateException("Cannot load bundled wiki",failure);}
        return catalog;
    }
    public static Set<String> favourites(){
        if(!loaded){loaded=true;try{if(Files.isRegularFile(FILE)){
            var ids=new com.google.gson.Gson().fromJson(Files.readString(FILE),String[].class);
            if(ids!=null)for(String id:ids)if(catalog().entry(id)!=null)favourites.add(id);
        }}catch(Exception failure){error="Favoris illisibles ; les fiches restent disponibles.";}}
        return Collections.unmodifiableSet(favourites);
    }
    public static void toggle(String id){
        favourites();if(catalog().entry(id)==null)return;
        if(!favourites.remove(id))favourites.add(id);
        try{Files.createDirectories(FILE.getParent());var temp=FILE.resolveSibling(FILE.getFileName()+".tmp");Files.writeString(temp,new com.google.gson.Gson().toJson(favourites));Files.move(temp,FILE,StandardCopyOption.REPLACE_EXISTING);error="";}
        catch(Exception failure){error="Impossible d'enregistrer les favoris.";}
    }
}
