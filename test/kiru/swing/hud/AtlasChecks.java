package kiru.swing.hud;

import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import kiru.swing.appearance.*;
import kiru.swing.imports.PickaxeImportReader;

public final class AtlasChecks {
    public static void main(String[] args)throws Exception{
        var bundled=new LinkedHashMap<String,byte[]>();Path root=Path.of("assets");
        try(var files=Files.walk(root)){for(var path:files.filter(Files::isRegularFile).toList()){String name=root.relativize(path).toString().replace('\\','/');int slash=name.indexOf('/');bundled.put(name.substring(0,slash)+":"+name.substring(slash+1),Files.readAllBytes(path));}}
        int sprites=verify(bundled);if(sprites<100)throw new AssertionError("Bundled server sprites missing from atlas coverage");
        var styles=new OreAppearanceData();var ore=new OreAppearanceData.Entry();ore.block.mode=OreStyle.Mode.SOLID;ore.icon.mode=OreStyle.Mode.BORDERED;styles.entries.put("model:test:ore",ore);
        var generated=OreAppearanceCompiler.compile(new OreAppearanceCompiler.Source(){
            public byte[] read(String resource)throws Exception{if(resource.equals("test:items/ore.json"))return "{\"model\":{\"type\":\"minecraft:model\",\"model\":\"test:ore\"}}".getBytes(StandardCharsets.UTF_8);throw new java.io.IOException("Missing "+resource);}
            public List<String> items(){return List.of("test:items/ore.json");}
        },styles);
        if(!generated.errors().isEmpty()||verify(generated.resources())!=2)throw new AssertionError("Generated world/icon textures overlap or are missing: "+generated.errors());
        Path imports=Files.createTempDirectory("companion-import-atlas-");
        try{
            Path folder=imports.resolve("sample");Path model=folder.resolve("assets/kiru_library/models/imports/sample/main.json");Files.createDirectories(model.getParent());
            Files.writeString(folder.resolve("pickaxe.json"),"{\"name\":\"Sample\",\"model\":\"kiru_library:imports/sample/main\"}");Files.writeString(model,"{\"textures\":{\"particle\":\"kiru_library:imports/sample/finish\"},\"elements\":[]}");
            var texture=folder.resolve("assets/kiru_library/textures/imports/sample/finish.png");
            Files.createDirectories(texture.getParent());
            Files.write(texture,bundled.get("kiru_library:textures/imports/vesper/vesper_materials.png"));
            var imported=PickaxeImportReader.read(imports);if(imported.catalog().entries().size()!=1||!imported.catalog().errors().isEmpty())throw new AssertionError("Portable import fixture failed: "+imported.catalog().errors());
            var combined=new LinkedHashMap<>(bundled);combined.putAll(imported.resources());
            if(verify(combined)!=sprites+1)throw new AssertionError("Imported sprite missing from the item atlas");
        }finally{try(var paths=Files.walk(imports)){for(var path:paths.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(path);}}
        System.out.println("ATLAS_CHECKS_PASSED "+sprites+" unique bundled sprites, separate generated world/icon textures and item-only pickaxe imports");
    }
    private static int verify(Map<String,byte[]> resources){
        var sprites=new HashMap<String,String>();
        for(var atlas:resources.entrySet())if(atlas.getKey().contains(":atlases/")&&atlas.getKey().endsWith(".json")){
            var json=com.google.gson.JsonParser.parseString(new String(atlas.getValue(),StandardCharsets.UTF_8)).getAsJsonObject();
            for(var value:json.getAsJsonArray("sources")){
                var source=value.getAsJsonObject();if(!source.get("type").getAsString().equals("minecraft:directory"))continue;
                String directory="textures/"+source.get("source").getAsString()+"/",prefix=source.get("prefix").getAsString();
                for(String texture:resources.keySet()){int colon=texture.indexOf(':');String path=texture.substring(colon+1);if(!path.startsWith(directory)||!path.endsWith(".png"))continue;
                    String sprite=texture.substring(0,colon+1)+prefix+path.substring(directory.length(),path.length()-4);String previous=sprites.putIfAbsent(sprite,atlas.getKey());
                    if(previous!=null&&!previous.equals(atlas.getKey()))throw new AssertionError("Duplicate sprite "+sprite+" in "+previous+" and "+atlas.getKey());
                }
            }
        }
        for(String texture:resources.keySet())if(texture.contains(":textures/kiru_ores/")&&texture.endsWith(".png")){String sprite=texture.replace(":textures/",":").replaceFirst("\\.png$","");if(!sprites.containsKey(sprite))throw new AssertionError("Unregistered generated texture "+texture);}
        for(var entry:resources.entrySet()){
            if(!entry.getKey().startsWith("kiru_library:models/imports/")||!entry.getKey().endsWith(".json"))continue;
            var model=com.google.gson.JsonParser.parseString(new String(entry.getValue(),StandardCharsets.UTF_8)).getAsJsonObject();
            if(!model.has("textures"))continue;
            for(var ref:model.getAsJsonObject("textures").entrySet()){
                if(!ref.getValue().isJsonPrimitive())continue;
                String id=ref.getValue().getAsString();
                if(id.startsWith("kiru_library:imports/")&&!"minecraft:atlases/items.json".equals(sprites.get(id)))
                    throw new AssertionError(entry.getKey()+" references a missing item sprite: "+id);
            }
        }
        return sprites.size();
    }
}
