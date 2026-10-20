package kiru.swing.craft;
import java.util.*;
import kiru.swing.stats.SessionBook;
public final class CraftData {
    public Map<String,Profile> profiles=new LinkedHashMap<>();
    public void sanitize(){
        if(profiles==null)profiles=new LinkedHashMap<>();
        profiles.entrySet().removeIf(entry->entry.getKey()==null||entry.getValue()==null);
        profiles.values().forEach(Profile::sanitize);
    }
    public static final class Profile {
        public String pinned="";public long target=1;
        public Map<String,Long> extra=new LinkedHashMap<>();
        public Map<String,Storage> storage=new LinkedHashMap<>();
        public Map<String,SessionBook.Drop> items=new LinkedHashMap<>();
        public void sanitize(){
            if(!CraftRecipes.ITEMS.containsKey(pinned))pinned="";target=Math.clamp(target,1,1_000_000);
            extra=counts(extra,true);
            if(storage==null)storage=new LinkedHashMap<>();storage.entrySet().removeIf(entry->entry.getKey()==null||entry.getValue()==null);
            storage.values().forEach(Storage::sanitize);while(storage.size()>128)storage.remove(storage.keySet().iterator().next());
            if(items==null)items=new LinkedHashMap<>();items.entrySet().removeIf(entry->!CraftRecipes.ITEMS.containsKey(entry.getKey())||entry.getValue()==null);
            items.forEach((id,item)->{var recipe=CraftRecipes.ITEMS.get(id);if(!identifier(item.item))item.item=recipe.material();if(item.model==null||!item.model.isEmpty()&&!identifier(item.model))item.model=recipe.model();if(item.name==null||item.name.isBlank())item.name=recipe.name();});
        }
    }
    public static final class Storage {
        public String name="",kind="",dimension="";public long position;public long updated;
        public boolean included=true;
        public Map<String,Long> counts=new LinkedHashMap<>();
        public Map<String,Long> direct=new LinkedHashMap<>();
        public String heldIdentity="";
        public Map<String,Long> unknownBoxes=new LinkedHashMap<>();
        public void sanitize(){
            if(name==null)name="";if(kind==null)kind="";if(dimension==null)dimension="";if(heldIdentity==null)heldIdentity="";
            if(!Set.of("ender","world","carried","unlinked").contains(kind))included=false;
            counts=counts(counts,true);direct=counts(direct,true);unknownBoxes=counts(unknownBoxes,false);updated=Math.max(0,updated);
        }
    }
    private static boolean identifier(String value){return value!=null&&value.matches("[a-z0-9_.-]+:[a-z0-9_./-]+");}
    private static Map<String,Long> counts(Map<String,Long> source,boolean known){
        var result=new LinkedHashMap<String,Long>();if(source!=null)source.forEach((key,value)->{if(key!=null&&value!=null&&value>0&&(!known||CraftRecipes.ITEMS.containsKey(key)))result.put(key,Math.min(value,1_000_000_000_000L));});return result;
    }
}
