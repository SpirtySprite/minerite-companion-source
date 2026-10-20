package kiru.swing.craft;
import java.util.*;
public final class StorageTotals {
    public record Totals(Map<String,Long> storage,Map<String,Long> owned,int unknown){}
    public static Totals combine(CraftData.Profile profile,Map<String,Long> live,Map<String,Long> unknownLive){
        var cache=new LinkedHashMap<String,Long>();var boxes=new LinkedHashMap<>(unknownLive);var carried=new HashMap<String,CraftData.Storage>();
        for(var source:profile.storage.values())if(source.included&&source.kind.equals("carried")){if(carried.containsKey(source.heldIdentity))carried.put(source.heldIdentity,null);else carried.put(source.heldIdentity,source);}
        for(var source:profile.storage.values())if(source.included&&!source.kind.equals("carried")){
            if(source.counts!=null)source.counts.forEach((k,v)->cache.merge(k,v,Long::sum));
            if(source.unknownBoxes!=null)source.unknownBoxes.forEach((k,v)->boxes.merge(k,v,Long::sum));
        }
        int unknown=0;
        for(var box:boxes.entrySet()){
            var source=carried.get(box.getKey());
            if(box.getValue()==1&&source!=null)source.counts.forEach((k,v)->cache.merge(k,v,Long::sum));else unknown=(int)Math.min(Integer.MAX_VALUE,(long)unknown+Math.min(Integer.MAX_VALUE,Math.max(0,box.getValue())));
        }
        var total=new LinkedHashMap<>(live);cache.forEach((k,v)->total.merge(k,v,Long::sum));profile.extra.forEach((k,v)->{if(CraftRecipes.ITEMS.containsKey(k)&&v>0)total.merge(k,Math.min(v,1_000_000_000_000L),Long::sum);});
        return new Totals(Map.copyOf(cache),Map.copyOf(total),unknown);
    }
}
