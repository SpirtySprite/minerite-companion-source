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
    static final String CLASSIC="file/Vector 16x - Minerite PvP.zip";
    static byte[] readAsset(MultiPackResourceManager manager,String path)throws IOException{
        try(var in=manager.getResource(Identifier.parse(path)).orElseThrow().open()){return in.readAllBytes();}
    }
    static void grayCheck(MultiPackResourceManager manager)throws Exception{
        var plain=readAsset(manager,"minecraft:textures/block/stone.png");
        for(var block:List.of("netherrack","blackstone","end_stone","white_concrete","deepslate","deepslate_top",
                "gold_ore","nether_gold_ore","deepslate_gold_ore","nether_quartz_ore")){
            if(!Arrays.equals(plain,readAsset(manager,"minecraft:textures/block/"+block+".png")))
                throw new AssertionError("Wall mismatch "+block);
            if(!block.endsWith("_ore"))continue;
            var model=new String(readAsset(manager,"minecraft:models/block/"+block+".json"),java.nio.charset.StandardCharsets.UTF_8);
            if(!model.contains("minecraft:block/stone") || model.contains("overlay"))throw new AssertionError(block);
            var item=readAsset(manager,"nightfall:textures/item/nightfall/"+block+".png");
            if(Arrays.equals(item,plain))throw new AssertionError("Invisible inventory art "+block);
            readAsset(manager,"nightfall:models/item/nightfall/"+block+".json");
        }
        for(String name:List.of("coal","iron","copper","diamond","lapis","redstone","emerald"))
            for(String prefix:List.of("","deepslate_"))
                if(Arrays.equals(plain,readAsset(manager,"minecraft:textures/block/"+prefix+name+"_ore.png")))
                    throw new AssertionError("Incorrectly hidden "+name);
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
        int textures=0,animations=0,icons=0;
        var decoder=SpriteResourceLoader.create(Set.of(AnimationMetadataSection.TYPE,GuiMetadataSection.TYPE));
        try(var manager=new MultiPackResourceManager(CLIENT,opened);var pack=new ZipFile(archive.toFile())){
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
                        try(var sprite=decoder.loadSprite(resource,hit.get())){
                            if(sprite==null)throw new AssertionError("PNG decode "+key);
                            boolean hasMeta=pack.getEntry(key+".mcmeta")!=null;
                            if(hasMeta&&key.contains("/gui/")){
                                if(hit.get().metadata().getSection(GuiMetadataSection.TYPE).isEmpty())throw new AssertionError("GUI metadata "+key);
                            }else if(hasMeta){
                                int height=id.equals(CLASSIC)?16:32;
                                int width=key.endsWith("/heavens_portal_diagonal.png")?32:height;
                                if(sprite.getUniqueFrames().size()<2 || sprite.width()!=width || sprite.height()!=height)
                                    throw new AssertionError("Animation "+key);
                                animations++;
                            }else if(sprite.getUniqueFrames().size()>1)throw new AssertionError("Unexpected animation "+key);
                        }
                    }else if(key.startsWith("assets/kiru_library/items/")||key.startsWith("assets/minecraft/items/")){
                        try(var reader=hit.get().openAsReader()){
                            net.minecraft.client.renderer.item.ClientItem.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE,
                                com.google.gson.JsonParser.parseReader(reader)).getOrThrow();
                        }
                        icons++;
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
                if(!provider.equals(id.equals(CLASSIC)?BASE:serverId))throw new AssertionError("Changed original stack");
                if(id.equals(BASE)&&opened.stream().anyMatch(x->x.getClass().getName().equals("vector.nightfall.Nightfall")))throw new AssertionError("Disabled wrapper");
            }else if(id.equals(CLASSIC)){
                grayCheck(manager);
            }
            System.out.printf("PASS %s enabled=%b art=%d animations=%d listed=%d icons=%d%n",tag,enabled,textures,animations,count,icons);
        }
    }
    public static void run(String[] args) throws Exception {
        net.minecraft.SharedConstants.tryDetectVersion();net.minecraft.server.Bootstrap.bootStrap();
        net.minecraft.client.renderer.item.ItemModels.bootstrap();
        var archive=Path.of(args[0]);
        var pack=read(archive,false);
        if(!pack.getCompatibility().isCompatible())throw new AssertionError("Incompatible");
        id=pack.getId();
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
