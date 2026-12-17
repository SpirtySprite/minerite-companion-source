package test.nightfall;

import java.util.*;
import java.nio.file.*;
import java.io.*;
import java.util.zip.ZipFile;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.*;
import net.minecraft.server.packs.repository.*;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import net.minecraft.resources.Identifier;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.client.resources.metadata.gui.GuiMetadataSection;
import net.minecraft.client.renderer.texture.atlas.SpriteResourceLoader;

public class LoadCheck {
    static final PackType CLIENT=PackType.CLIENT_RESOURCES;
    static String id;
    static final String BASE="file/Vector Nightfall 32x - Minerite 26.2.zip";
    static byte[] readAsset(MultiPackResourceManager manager,String path)throws IOException{
        try(var in=manager.getResource(Identifier.parse(path)).orElseThrow().open()){return in.readAllBytes();}
    }
    static final Map<Identifier,byte[]> original=new TreeMap<>();
    static final Map<Identifier,byte[]> baseline=new TreeMap<>();
    static void compare(MultiPackResourceManager manager,String server,boolean enabled)throws Exception{
        var group=manager.listResources("textures",k->{
            String path=k.getPath();
            return k.getNamespace().equals("minerite")&&path.matches("textures/items/.*_(ingot|fragment)\\.png(\\.mcmeta)?")
                || k.getNamespace().equals("minecraft")&&path.startsWith("textures/gui/")
                || k.getNamespace().equals("nexo")&&path.startsWith("textures/atlas/item/minerite/items/");
        });
        if(!enabled)baseline.clear();
        else if(!baseline.keySet().equals(group.keySet()))throw new AssertionError("Inventory or GUI paths changed");
        int materials=0,aliases=0,gui=0;
        for(var e:group.entrySet()){
            var key=e.getKey();
            byte[] data=readAsset(manager,key.toString());
            if(!enabled)baseline.put(key,data);
            else if(!Arrays.equals(baseline.get(key),data))throw new AssertionError("Changed "+key);
            if(!key.getPath().endsWith(".png"))continue;
            switch(key.getNamespace()){
                case "minerite" -> {
                    if(!original.containsKey(key))continue;
                    if(!e.getValue().sourcePackId().equals(server)||!Arrays.equals(original.get(key),data))
                        throw new AssertionError("Replaced "+key);
                    materials++;
                }
                case "minecraft" -> gui++;
                case "nexo" -> aliases++;
            }
        }
        if(materials!=40||aliases<23||gui==0)throw new AssertionError("Missing controls "+materials+" / "+aliases+" / "+gui);
        System.out.printf("Unmodified: %d ingots/fragments, %d item sprites, %d GUI textures%n",materials,aliases,gui);
    }
    static Pack read(Path path,boolean server){
        String name=server?"server/1":"file/"+path.getFileName();
        var location=new PackLocationInfo(name,Component.literal("Test"),server?PackSource.SERVER:PackSource.DEFAULT,Optional.empty());
        Pack.ResourcesSupplier source=Files.isDirectory(path)? new PathPackResources.PathResourcesSupplier(path):new FilePackResources.FileResourcesSupplier(path);
        Pack p=Pack.readMetaAndCreate(location,source,CLIENT,new PackSelectionConfig(server, Pack.Position.TOP,server));
        if(p==null)throw new AssertionError(path.getFileName());
        return p;
    }
    static void stack(List<Pack> all,Path archive,String tag,boolean enabled)throws Exception{
        var repo=new PackRepository(out->all.forEach(out));
        repo.reload();repo.setSelected(all.stream().filter(p->!p.isRequired()&&(enabled||!p.getId().equals(id))).map(Pack::getId).toList());
        var opened=repo.openAllSelected();
        String serverId=all.getLast().getId();
        int textures=0,animations=0,states=0,models=0,walls=0;
        var decoder=SpriteResourceLoader.create(Set.of(AnimationMetadataSection.TYPE,GuiMetadataSection.TYPE));
        try(var manager=new MultiPackResourceManager(CLIENT,opened);var pack=new ZipFile(archive.toFile())){
            boolean merged=pack.getEntry("assets/minecraft/textures/block/stone.png")!=null;
            byte[] flat=enabled&&merged?readAsset(manager,"minecraft:textures/block/stone.png"):null;
            var entries=pack.entries();
            while(entries.hasMoreElements()){
                var entry=entries.nextElement();
                String key=entry.getName();
                if(!key.startsWith("assets/"))continue;
                var resource=Identifier.parse(key.substring(7).replaceFirst("/",":"));
                var hit=manager.getResource(resource);
                if(enabled){
                    if(hit.isEmpty()||!hit.get().sourcePackId().equals(id))throw new AssertionError("Wrong source "+resource+" "+hit.map(r->r.sourcePackId()));
                    try(var actual=hit.get().open();var expected=pack.getInputStream(entry)){
                        if(!Arrays.equals(actual.readAllBytes(),expected.readAllBytes()))throw new AssertionError("Bytes "+resource);
                    }
                    if(key.endsWith(".png")){
                        textures++;
                        if(key.startsWith("assets/minecraft/textures/block/")){
                            if(!Arrays.equals(flat,readAsset(manager,resource.toString())))
                                throw new AssertionError("Wall mismatch "+key);
                            walls++;
                        }
                        try(var sprite=decoder.loadSprite(resource,hit.get())){
                            if(sprite==null)throw new AssertionError("PNG decode "+key);
                            boolean hasMeta=pack.getEntry(key+".mcmeta")!=null;
                            if(sprite.width()!=16||sprite.height()!=16)throw new AssertionError("Dimensions "+key);
                            if(hasMeta){
                                if(sprite.getUniqueFrames().size()!=12)throw new AssertionError("Animation "+key);
                                animations++;
                            }else if(sprite.getUniqueFrames().size()>1)throw new AssertionError("Unexpected animation "+key);
                        }
                    }else if(key.endsWith(".json")){
                        try(var reader=hit.get().openAsReader()){
                            if(key.startsWith("assets/minecraft/blockstates/")){
                                net.minecraft.client.renderer.block.dispatch.BlockStateModelDispatcher.CODEC.parse(
                                    com.mojang.serialization.JsonOps.INSTANCE,com.google.gson.JsonParser.parseReader(reader)).getOrThrow();
                                states++;
                            }else if(key.startsWith("assets/vector_ores/models/block/")||key.startsWith("assets/minecraft/models/block/")){
                                net.minecraft.client.resources.model.cuboid.CuboidModel.fromStream(reader);
                                models++;
                            }else throw new AssertionError("Unexpected JSON "+key);
                        }
                    }
                }else if(hit.isPresent()&&hit.get().sourcePackId().equals(id))throw new AssertionError("Inactive pack used");
            }
            var listed=manager.listResources("textures",k->k.getPath().endsWith(".png"));
            long count=listed.values().stream().filter(r->r.sourcePackId().equals(id)).count();
            if(count!=textures)throw new AssertionError("Mismatch in atlas enumeration "+count+" vs "+textures);
            for(String file:List.of("minerite:models/minerais/astral_ore.json","nexo:items/astral_ore.json","minerite:textures/items/void_item.png")){
                var provider=manager.getResource(Identifier.parse(file)).orElseThrow().sourcePackId();
                if(!provider.equals(serverId))throw new AssertionError("Wrong server asset "+file);
            }
            if(!enabled){
                var provider=manager.getResource(Identifier.parse("minerite:textures/items/astral_ore.png")).orElseThrow().sourcePackId();
                if(!provider.equals(serverId))throw new AssertionError("Changed original stack");
                if(manager.listPacks().anyMatch(x->Set.of("vector.nightfall.Nightfall","kiru.swing.NightfallResources")
                        .contains(x.getClass().getName())))throw new AssertionError("Disabled wrapper");
            }else if(states!=19||models!=(merged?20:15)||textures!=(merged?98:44)||walls!=(merged?53:0)||animations!=27)
                throw new AssertionError("Missing artwork");
            compare(manager,serverId,enabled);
            System.out.printf("PASS %s enabled=%b art=%d animations=%d listed=%d states=%d models=%d walls=%d%n",tag,enabled,textures,animations,count,states,models,walls);
        }
    }
    public static void run(String[] args) throws Exception {
        net.minecraft.SharedConstants.tryDetectVersion();net.minecraft.server.Bootstrap.bootStrap();
        net.minecraft.client.renderer.item.ItemModels.bootstrap();
        try(var source=new ZipFile(args[2])){
            var entries=source.entries();
            while(entries.hasMoreElements()){
                var entry=entries.nextElement();
                var name=entry.getName();
                if(!name.matches("assets/minerite/textures/items/.*_(ingot|fragment)\\.png"))continue;
                var key=Identifier.parse(name.substring(7).replaceFirst("/",":"));
                try(var in=source.getInputStream(entry)){original.put(key,in.readAllBytes());}
            }
        }
        var archive=Path.of(args[0]);
        var pack=read(archive,false);
        if(!pack.getCompatibility().isCompatible())throw new AssertionError("Incompatible");
        id=pack.getId();
        if(!id.equals(BASE))throw new AssertionError("Unsupported pack ID "+id);
        var preload=new ArrayList<Pack>();
        kiru.swing.MineritePack.preload(Path.of(args[1]),preload::add);
        if(preload.size()!=1)throw new AssertionError("No compatible Minerite pack");
        List<Pack> local=new ArrayList<>();
        for(int i=3;i<args.length;i++)local.add(read(Path.of(args[i]),false));
        local.add(pack);
        for(boolean live:new boolean[]{false,true}){
            var all=new ArrayList<>(local);
            all.add(live?read(Path.of(args[2]),true):preload.getFirst());
            for(boolean on:new boolean[]{false,true})stack(all,archive,live?"server":"preload",on);
        }
    }
}
