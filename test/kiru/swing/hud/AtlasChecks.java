package kiru.swing.hud;

import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import kiru.swing.appearance.*;
import kiru.swing.imports.PickaxeImportReader;

public final class AtlasChecks {
    private static void sharedGeometry() {
        var source=com.google.common.collect.ImmutableList.copyOf(java.util.stream.IntStream.range(0,3042).boxed().toList());
        var layer=new SharedGeometry<Integer>();
        var model=new SharedGeometry.Model<>(source);
        layer.prepare(model);
        if(layer.model()!=null)throw new AssertionError("Empty layer exposed a model");
        layer.addAll(source);
        if(layer.model()!=model)throw new AssertionError("Lost model metadata on submit");
        if(!layer.equals(source)||!source.equals(layer))throw new AssertionError("Baked face order changed");
        layer.set(0,-1);
        if(layer.model()!=null)throw new AssertionError("Stale metadata after set");
        layer.remove(1);
        layer.add(1,7);
        layer.addAll(source);
        if(source.get(0)!=0||layer.get(0)!=-1||layer.get(1)!=7||layer.size()!=6084||layer.get(3042)!=0)
            throw new AssertionError("Editing one layer changed the model or the appended section");
        layer.clear();
        layer.addAll(source);
        if(layer.model()!=null)throw new AssertionError("Stale metadata after clear");
        if(!layer.equals(source))throw new AssertionError("A previous frame leaked into a reused layer");
        layer.clear();
        layer.prepare(model);
        layer.addAll(source.reverse());
        if(layer.model()!=null)throw new AssertionError("Metadata used for a different list");
        layer.clear();
        layer.prepare(model);
        layer.addAll(source);
        var iterator=layer.listIterator();
        iterator.next();
        iterator.remove();
        if(layer.model()!=null||layer.getFirst()!=1||model.faces().getFirst()!=0)
            throw new AssertionError("Iterator edit leaked to the source");
        layer.clear();
        layer.prepare(model);
        var mutable=new ArrayList<>(source);
        layer.addAll(mutable);
        if(layer.model()!=null)throw new AssertionError("Exposed mutable model metadata");
        mutable.clear();
        if(!layer.equals(source))throw new AssertionError("Mutable source was aliased");
        layer.clear();
        layer.add(42);
        layer.addAll(source);
        if(layer.size()!=3043||layer.get(0)!=42||!layer.subList(1,3043).equals(source))
            throw new AssertionError("Layer lost existing faces");
    }

    public static void main(String[] args)throws Exception{
        sharedGeometry();
        checkPacking();
        try(var in=Files.newInputStream(Path.of("assets/kiru/launch/valley.png"))){
            var sheet=javax.imageio.ImageIO.read(in);
            if(sheet.getWidth()!=1920||sheet.getHeight()!=1592)throw new AssertionError("Invalid launch atlas");
        }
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
    private record Sprite(int width,int height,int index) implements net.minecraft.client.renderer.texture.Stitcher.Entry {
        public net.minecraft.resources.Identifier name(){return net.minecraft.resources.Identifier.parse("test:icon_"+index);}
    }

    private static void checkPacking(){
        var sprites=new ArrayList<Sprite>();
        for(int i=0;i<7;i++)sprites.add(new Sprite(2048,2048,i));
        for(int i=7;i<400;i++)sprites.add(new Sprite(i%5==1?128:16,i%7==0?64:16,i));
        for(int pad:new int[]{1,2,8,16}){
            var packed=CompactAtlas.pack(sprites,pad);
            if(packed.size()!=sprites.size()||!packed.equals(CompactAtlas.pack(sprites,pad)))throw new AssertionError("Layout incomplete or unstable");
            var seen=new HashSet<Sprite>();
            var occupied=new ArrayList<java.awt.Rectangle>();
            for(var p:packed){
                var rect=new java.awt.Rectangle(p.x(),p.y(),p.sprite().width+pad*2,p.sprite().height+pad*2);
                if(!seen.add(p.sprite())||rect.x<0||rect.y<0||rect.getMaxX()>8192||rect.getMaxY()>8192
                    ||occupied.stream().anyMatch(rect::intersects))throw new AssertionError("Overlapping item or gutter "+p);
                occupied.add(rect);
            }
        }
        if(!CompactAtlas.pack(List.of(new Sprite(8192,1,1)),1).isEmpty()
            ||!CompactAtlas.pack(Collections.nCopies(10,new Sprite(2048,2048,2)),1).isEmpty())
            throw new AssertionError("Large packs must use vanilla packing when they cannot fit");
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
