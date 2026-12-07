package kiru.swing.addons;

import com.google.gson.*;
import java.net.URI;
import java.util.*;
import java.util.function.Function;

public final class NativeAddonCatalogue {
    public static final String API = "https://plugins.voidwake.fr/minerite-companion/api/addons";
    public static final int MAX_JAR = 8 * 1024 * 1024;
    public record Entry(String release, String id, String name, String author, String description, String category, String version, List<String> minecraft, Map<String,List<String>> dependencies, long size, String sha256, URI download, String changelog) {
        public Entry { minecraft=List.copyOf(minecraft); var copy=new LinkedHashMap<String,List<String>>(); dependencies.forEach((key,value)->copy.put(key,List.copyOf(value))); dependencies=Map.copyOf(copy); }
        public JsonObject metadata() { var result=new JsonObject(); result.addProperty("id",id);result.addProperty("version",version);var values=new JsonObject();dependencies.forEach((key,ranges)->{var array=new JsonArray();ranges.forEach(array::add);values.add(key,array);});result.add("depends",values);return result; }
        public URI page() { return URI.create("https://plugins.voidwake.fr/minerite-companion/extension?id="+id); }
    }
    public record Page(List<Entry> entries,String cursor) { public Page { entries=List.copyOf(entries); } }
    private static String string(JsonObject value,String key,int max) {
        var field=value.get(key);if(field==null||!field.isJsonPrimitive()||!field.getAsJsonPrimitive().isString())throw new IllegalArgumentException("Missing catalogue field: "+key);
        var result=field.getAsString();if(result.length()>max||result.indexOf('\0')>=0)throw new IllegalArgumentException("Invalid catalogue field: "+key);return result;
    }
    public static boolean modId(String id) { return id!=null&&id.matches("[a-z][a-z0-9_-]{1,63}")&&!Set.of("minerite_companion","kiru_pickaxe_swing","fabric-api","fabricloader","minecraft","java").contains(id); }
    public static Entry entry(JsonObject row) {
        String release=string(row,"id",36),id=string(row,"modId",64),version=string(row,"version",80);
        if(!release.matches("[a-f0-9]{8}(?:-[a-f0-9]{4}){3}-[a-f0-9]{12}")||!modId(id)||!version.matches("[0-9A-Za-z][0-9A-Za-z.+_-]{0,79}")||!"java".equals(string(row,"type",8))||!"approved".equals(string(row,"status",16)))throw new IllegalArgumentException("Unapproved Java add-on");
        var targets=new ArrayList<String>();for(var value:row.getAsJsonArray("minecraft")){String target=value.getAsString();if(!Set.of("26.2","26.3").contains(target)||targets.contains(target))throw new IllegalArgumentException("Invalid Minecraft target");targets.add(target);}if(targets.isEmpty())throw new IllegalArgumentException("Missing target");
        long size=row.get("size").getAsLong();String hash=string(row,"sha256",64);if(size<1||size>MAX_JAR||!hash.matches("[a-f0-9]{64}"))throw new IllegalArgumentException("Invalid add-on integrity metadata");
        URI download=URI.create("https://plugins.voidwake.fr").resolve(string(row,"download",512));if(!download.equals(URI.create(API+"/files/"+release+"/addon.jar")))throw new IllegalArgumentException("Untrusted add-on URL");
        var dependencies=new LinkedHashMap<String,List<String>>();var raw=row.getAsJsonObject("dependencies");if(raw==null||raw.size()>64||!raw.has("minerite_companion"))throw new IllegalArgumentException("Dépendance requise absente du manifeste : minerite_companion");
        for(var field:raw.entrySet()) { if(!field.getKey().matches("[a-z][a-z0-9_-]{1,63}"))throw new IllegalArgumentException("Invalid dependency ID");var ranges=new ArrayList<String>();var value=field.getValue();if(value.isJsonArray()){if(value.getAsJsonArray().size()>16)throw new IllegalArgumentException("Too many ranges");for(var range:value.getAsJsonArray())ranges.add(range.getAsString());}else ranges.add(value.getAsString());if(ranges.isEmpty())throw new IllegalArgumentException("Missing dependency range");for(String range:ranges){if(range.length()>256)throw new IllegalArgumentException("Range too long");try{net.fabricmc.loader.api.metadata.version.VersionPredicate.parse(range);}catch(Exception failure){throw new IllegalArgumentException("Invalid dependency range",failure);}}dependencies.put(field.getKey(),ranges); }
        return new Entry(release,id,string(row,"name",70),string(row,"author",60),string(row,"description",3000),string(row,"category",16),version,targets,dependencies,size,hash,download,row.has("changelog")?string(row,"changelog",3000):"");
    }
    public static Page parse(String json) {
        if(json.length()>524288)throw new IllegalArgumentException("Catalogue too large");var root=JsonParser.parseString(json).getAsJsonObject();if(root.get("schema").getAsInt()!=1)throw new IllegalArgumentException("Unsupported catalogue");
        var entries=new ArrayList<Entry>();var rows=root.getAsJsonArray("addons");if(rows.size()>40)throw new IllegalArgumentException("Too many catalogue entries");for(var row:rows)try{entries.add(entry(row.getAsJsonObject()));}catch(IllegalArgumentException|IllegalStateException|NullPointerException ignored){}String cursor=root.has("cursor")&&!root.get("cursor").isJsonNull()?root.get("cursor").getAsString():"";if(!cursor.isEmpty()&&!cursor.matches("[a-f0-9-]{36}"))throw new IllegalArgumentException("Invalid catalogue cursor");return new Page(entries,cursor);
    }
    public static boolean compatible(Entry entry,Function<String,String> installed) { return entry.minecraft().contains(kiru.swing.MinecraftTarget.VERSION)&&kiru.swing.update.UpdateCompatibility.matches(entry.metadata(),installed); }
    public static int compare(String a,String b) { try{return net.fabricmc.loader.api.Version.parse(a).compareTo(net.fabricmc.loader.api.Version.parse(b));}catch(Exception ignored){return a.compareTo(b);} }
    private NativeAddonCatalogue() {}
}
