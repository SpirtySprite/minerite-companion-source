package kiru.swing.clicker;

import com.google.gson.JsonObject;

public final class ClickerArtwork {
    private static final String[] IDS={"ore-quarry","ore-cavern","ore-nether","ore-end","ore-heavens","ore-astral","coins","gems","essence","stars","pickaxe","miner","drill","foundry","portal","golem","prestige","logo","zone-quarry","zone-astral","pack-field","pack-crystal","pack-ancestral"};
    public static java.util.Set<String> required(String zone,String tab){
        var ids=new java.util.LinkedHashSet<>(java.util.List.of("coins","gems","essence","stars","pickaxe","miner","drill","foundry","portal","golem","prestige","logo"));
        ids.add(ore(zone));
        if(tab.equals("camp"))ids.addAll(java.util.List.of("ore-cavern","ore-heavens","ore-end"));
        if(tab.equals("expeditions"))for(var item:ClickerCatalog.ZONES)ids.add(ore(item.id()));
        if(tab.equals("packs"))ids.addAll(java.util.List.of("pack-field","pack-crystal","pack-ancestral"));
        return ids;
    }
    public static String script(java.util.Set<String> requested){
        var art=new JsonObject();
        for(String id:IDS)if(requested.contains(id)){
            String base="/assets/kiru/web/clicker-art/"+id;
            String format=ClickerArtwork.class.getResource(base+".webp")!=null?"webp":"png";
            try(var in=ClickerArtwork.class.getResourceAsStream(base+"."+format)){
                if(in!=null)art.addProperty(id,"data:image/"+format+";base64,"+java.util.Base64.getEncoder().encodeToString(in.readAllBytes()));
            }catch(java.io.IOException ignored){}
        }
        return "(function(a){window.clickerArtwork=window.clickerArtwork||{};Object.keys(a).forEach(function(k){window.clickerArtwork[k]=a[k]});window.clickerArtworkRevision=(window.clickerArtworkRevision||0)+1})("+art+");";
    }
    public static String ore(String zone){return switch(zone){case "copper"->"ore-cavern";case "crystal"->"ore-heavens";case "nether"->"ore-nether";case "end"->"ore-end";case "astral"->"ore-astral";default->"ore-quarry";};}
    public static String icon(String icon){return switch(icon){case "pack-field","pack-crystal","pack-ancestral"->icon;case "coins","coin","chest","cart"->"coins";case "gems","gem","crystal","prism"->"gems";case "essence","spark"->"essence";case "stars","star","crown"->"stars";case "furnace","nether","laser"->"foundry";case "core","sentinel","observatory","end","astral"->"portal";case "drill","foundry","portal","golem","miner","pickaxe","prestige","logo"->icon;default->"pickaxe";};}
    private ClickerArtwork(){}
}
