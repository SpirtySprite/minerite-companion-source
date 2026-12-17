import java.awt.image.BufferedImage;
import java.io.*;
import java.util.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.function.IntFunction;
import java.util.zip.*;
import javax.imageio.ImageIO;
import static java.lang.Math.*;

public class Vector16 extends Classic {
    static final String ZIP="Vector 16x - Minerite PvP.zip";
    static final String MC="assets/minecraft/",TEX=MC+"textures/",BL=TEX+"block/",ITEM=TEX+"item/",GUI=TEX+"gui/",
        MIN="assets/minerite/textures/items/",NEX="assets/nexo/textures/atlas/item/minerite/items/",
        ICON="assets/nightfall/textures/item/nightfall/";
    static final Set<String> HIDDEN=Set.of("gold_ore","deepslate_gold_ore","nether_gold_ore","nether_quartz_ore");
    static final String GRAY_WALLS="andesite basalt_side basalt_top bedrock blackstone blackstone_top calcite chiseled_deepslate cobbled_deepslate cobblestone cracked_deepslate_bricks cracked_deepslate_tiles cracked_stone_bricks crying_obsidian deepslate deepslate_bricks deepslate_tiles deepslate_top diorite dripstone_block end_stone end_stone_bricks granite gravel mossy_cobblestone nether_bricks netherrack obsidian polished_andesite polished_basalt_side polished_basalt_top polished_blackstone polished_blackstone_bricks polished_deepslate polished_diorite polished_granite polished_tuff red_nether_bricks sand red_sand sandstone sandstone_bottom sandstone_top smooth_basalt smooth_stone smooth_stone_slab_side soul_sand soul_soil stone stone_bricks tuff tuff_bricks white_concrete";
    static final Map<String,byte[]> files=new TreeMap<>();
    static final Map<String,BufferedImage> art=new HashMap<>();
    static void file(String id,byte[] buf){
        if(files.putIfAbsent(id,buf)!=null)throw new IllegalStateException(id);
    }
    static void text(String id,String data){file(id,data.getBytes(StandardCharsets.UTF_8));}
    static void put(String id,BufferedImage pic){
        var buf=new ByteArrayOutputStream();
        try{ImageIO.write(pic,"png",buf);}catch(IOException e){throw new UncheckedIOException(e);}
        file(id+".png",buf.toByteArray());art.put(id,pic);
    }
    static void tile(String key,IntFunction<BufferedImage> from,boolean animate){
        var tile=from.apply(0);
        if(animate){
            var strip=new Canvas(16,16*12);
            for(int i=0;i<12;i++){
                var f=from.apply(i);
                strip.setRGB(0,i*16,16,16,f.getRGB(0,0,16,16,null,0,16),0,16);
            }
            put(MIN+key,strip);
            text(MIN+key+".png.mcmeta","{\"animation\":{\"frametime\":3,\"frames\":[{\"index\":0,\"time\":28},1,2,3,4,5,6,7,8,9,10,11]}}");
        }else put(MIN+key,tile);
        put(NEX+key,tile);
        if(key.startsWith("ancient_debris_")||key.endsWith("_ore")&&!key.contains("_dust"))put(ICON+key,tile);
    }
    static String face(int i){return i>=5&&i<=9?"ancient_debris_"+RANKS[i].id()+"_side":RANKS[i].id()+"_ore";}
    static void server(){
        for(int i=0;i<20;i++){
            int t=i;
            var p=RANKS[i];
            tile(face(i),f->grade(t,false,false,f),i>=1);
            if(i>=5&&i<=9)tile(face(i).replace("_side","_top"),f->grade(t,true,false,f),true);
            var ingot=item(BAR,p.tones());
            put(MIN+p.id()+"_ingot",ingot);
            if(i>=5)put(ICON+p.id()+"_ingot",ingot);
            put(MIN+p.id()+"_fragment",item(i<5?CHUNK:FRAGMENT,p.tones()));
            if(i>=17){
                tile(p.id()+"_dust_ore",f->grade(t,false,true,f),true);
                put(MIN+p.id()+"_dust",item(DUST,p.tones()));
            }
        }
        tile("feuilles_mortes",f->special(2,f),false);
        tile("soul_bedrock",f->special(0,f),false);
        tile("soul_bedrock_fragile",f->special(1,f),true);
        for(int i:new int[]{4,8,12,19})put(MIN+"radar_"+RANKS[i].id(),radar(RANKS[i].tones()));
        put(MIN+"radar_transcendant",radar(RANKS[14].tones()));
        put(MIN+"soul",item("""
            ................
            .........0......
            ........030.....
            .......0430.....
            .......0420..0..
            ....0.04420020..
            ...03045321330..
            ..034343214420..
            ..034433244320..
            ..034552353320..
            ..023555543210..
            ...0234543210...
            ....01233210....
            .....001100.....
            .......00.......
            ................
            """,RANKS[14].tones()));
        put(MIN+"canne_sucre",item("""
            ................
            ........00000...
            .......0554330..
            ......033004530.
            ......0430.0330.
            .....05430..00..
            .....0330.......
            ....05530.......
            ....0330........
            ...04530........
            ...0330.........
            ..05530.........
            ..0330..........
            ..000...........
            ................
            ................
            """,RAW[5].tones()));
        put(MIN+"gland",item("""
            ................
            ..........0.....
            ........070.....
            ....00007000....
            ...0232323230...
            ..032323232320..
            ..000000000000..
            ...0544333320...
            ...0444333220...
            ...0433332220...
            ....03222210....
            .....021110.....
            ......0110......
            .......00.......
            ................
            ................
            """,STICK));
        put(MIN+"egg_cresus",item(GEM,RAW[3].tones()));
        put(MIN+"bonbon_xp_transcendant",item("""
            ................
            ................
            ............00..
            ..........00430.
            .......00034420.
            .....004432220..
            ....054534210...
            ....043453320...
            ...032334320....
            ..024223320.....
            .034431000......
            .023300.........
            ..000...........
            ................
            ................
            ................
            """,RANKS[14].tones()));
        for(int i:new int[]{0,1,3,5,6}){
            String key=i==0?"commun":RANKS[i].id();
            put(MIN+"ancient_debris_side_"+key,lode(BANDS,LAYER,SIDE,RANKS[i].tones(),1,0));
            put(MIN+"ancient_debris_top_"+key,lode(RINGS,LAYER,TOP,RANKS[i].tones(),1,0));
        }
        put(MIN+"diamant_rare_ore",grade(1,false,false,0));
        put(MIN+"emeraude_epique_ore",grade(0,false,false,0));
        put(MIN+"ketherium_ore",grade(14,false,false,0));
    }
    static void blockModel(String id,String sprite){
        text(MC+"models/block/"+id+".json","{\"parent\":\"minecraft:block/cube_all\",\"textures\":{\"all\":\"minecraft:block/"+sprite+"\",\"particle\":\"vector16:block/blank\"}}");
    }
    static void ores(String id,int i,boolean deep){
        var preview=standard(i,deep,false);
        put(ICON+id,preview);
        if(HIDDEN.contains(id)){
            // Both the model and texture are explicit. Absolute otherwise supplies raised faces.
            put(BL+id,gray());blockModel(id,"stone");
            text(MC+"items/"+id+".json","{\"model\":{\"type\":\"minecraft:model\",\"model\":\"nightfall:item/nightfall/"+id+"\"}}");
        }else{
            put(BL+id,preview);blockModel(id,id);
        }
    }
    static void terrain(){
        var wall=gray();
        for(String id:GRAY_WALLS.split(" "))put(BL+id,wall);
        put("assets/vector16/textures/block/blank",new Canvas(16,16));
        for(String s:List.of("stone","blackstone","netherrack","end_stone","white_concrete"))blockModel(s,s);
        for(int i=0;i<8;i++){
            String base=RAW[i].id();
            ores(base+"_ore",i,false);ores("deepslate_"+base+"_ore",i,true);
            var p=i==2?SILVER:RAW[i].tones();
            put(BL+base+"_block",metalBlock(p,false));blockModel(base+"_block",base+"_block");
            if(i>=1&&i<=3){
                put(BL+"raw_"+base+"_block",metalBlock(RAW[i].tones(),true));
                blockModel("raw_"+base+"_block","raw_"+base+"_block");
                put(ITEM+"raw_"+base,item(CHUNK,RAW[i].tones()));
                put(ITEM+base+"_ingot",item(BAR,p));put(ITEM+base+"_nugget",item(NUGGET,p));
            }
        }
        ores("nether_gold_ore",3,false);ores("nether_quartz_ore",8,false);
        for(String side:List.of("side","top")){
            var b=standard(9,false,side.equals("top"));
            put(BL+"ancient_debris_"+side,b);put(ICON+"ancient_debris_"+side,b);
        }
        text(MC+"models/block/ancient_debris.json","{\"parent\":\"minecraft:block/cube_column\",\"textures\":{\"end\":\"minecraft:block/ancient_debris_top\",\"side\":\"minecraft:block/ancient_debris_side\",\"particle\":\"vector16:block/blank\"}}");
        put(BL+"gilded_blackstone",lode(RACK,LAYER,SPARSE,RAW[3].tones(),0,0));
        put(BL+"netherite_block",metalBlock(RAW[9].tones(),false));
        put(BL+"amethyst_block",metalBlock(RAW[10].tones(),true));
        put(BL+"budding_amethyst",lode(RINGS,RAW[10].tones(),CORE,RAW[10].tones(),0,0));
        for(String side:List.of("side","top","bottom"))put(BL+"tnt_"+side,powderBox(side));
        for(int i=0;i<10;i++){
            var b=new Canvas(16,16);
            int[][] cracks={{8,8,7,8,6,7,5,7,4,6,3,5,2,5,1,5,0,4},{8,7,8,6,9,5,9,4,9,3,8,2,9,1,9,0},
                {8,8,9,9,10,9,11,10,12,10,13,9,14,9,15,9},{7,8,6,9,6,10,6,11,5,12,4,13,4,14,3,15},
                {9,5,10,5,11,6,12,5,13,4,14,3,15,3},{6,11,7,12,8,12,9,13,9,14,10,15},
                {4,6,4,5,4,4,3,3,2,2,2,1,2,0},{11,10,12,11,12,12,13,13,14,14,15,15}};
            for(int n=0;n<cracks.length;n++)for(int j=0;j<cracks[n].length/2;j++){
                if(i+1<j+(n>3?4:n/2))continue;
                int x=cracks[n][j*2],y=cracks[n][j*2+1];
                if(i>=7&&x<15)b.setRGB(x+1,y,0xff929292);
                b.setRGB(x,y,0xff484848);
            }
            put(BL+"destroy_stage_"+i,b);
        }
        put(ITEM+"netherite_ingot",item(BAR,RAW[9].tones()));
        put(ITEM+"netherite_scrap",item(CHUNK,RAW[9].tones()));
        put(ITEM+"coal",item(CHUNK,RAW[0].tones()));put(ITEM+"charcoal",item(FRAGMENT,RAW[0].tones()));
        put(ITEM+"diamond",item(GEM,RAW[7].tones()));put(ITEM+"emerald",item(GEM,RAW[6].tones()));
        put(ITEM+"lapis_lazuli",item(CHUNK,RAW[4].tones()));put(ITEM+"flint",item(FRAGMENT,SLATE));
        put(ITEM+"glowstone_dust",item(DUST,RAW[3].tones()));put(ITEM+"redstone",item(DUST,RAW[5].tones()));
        put(ITEM+"quartz",item(FRAGMENT,RAW[8].tones()));put(ITEM+"amethyst_shard",item(FRAGMENT,RAW[10].tones()));
        put(ITEM+"prismarine_shard",item(FRAGMENT,RANKS[14].tones()));put(ITEM+"prismarine_crystals",item(CHUNK,RANKS[14].tones()));
        int j=0;
        for(int[] p:new int[][]{STICK,GRAY,RAW[1].tones(),SILVER,RAW[3].tones(),RAW[7].tones(),RAW[9].tones()})
            put(ITEM+new String[]{"wooden","stone","copper","iron","golden","diamond","netherite"}[j++]+"_pickaxe",item(PICK,p));
    }
    static void ui(ZipFile lower)throws Exception{
        for(String id:WINDOWS)put(GUI+"container/"+id,window(id));
        for(var e:Collections.list(lower.entries())){
            String path=e.getName();
            if(!path.startsWith(GUI+"sprites/"))continue;
            if(path.endsWith(".png.mcmeta")){
                try(var in=lower.getInputStream(e)){file(path,in.readAllBytes());}
                continue;
            }
            if(!path.endsWith(".png"))continue;
            String key=path.substring(0,path.length()-4),id=key.substring(key.lastIndexOf('/')+1);
            if(key.contains("/heart/"))put(key,badge(id,true));
            else if(id.startsWith("hotbar"))put(key,hotbar(id));
            else if(key.contains("boss_bar/")||id.startsWith("jump_")||id.startsWith("experience_"))put(key,bar(id));
            else if(key.contains("/hud/"))put(key,badge(id,false));
            else if(key.contains("/tooltip/")){
                var b=new Canvas(100,100);
                if(id.equals("background"))b.cut(3,3,94,94,0xf0161518);
                else {b.rim(3,3,94,94,BLACK,BLACK);b.rim(4,4,92,92,0xff796b97,0xff514568);}
                put(key,b);
            }else if(id.equals("slot")){
                var b=new Canvas(18,18);b.slot(0,0,18);put(key,b);
            }else if(id.startsWith("slot_highlight")){
                var b=new Canvas(24,24);
                if(id.endsWith("back"))b.rect(4,4,16,16,0x60ffffff);
                else b.rim(3,3,18,18,0xdfffffff,0xb0ffffff);
                put(key,b);
            }else if(id.startsWith("text_field")){
                var b=new Canvas(110,16);
                b.rect(0,0,110,16,0xff161616);b.rim(0,0,110,16,BLACK,id.endsWith("disabled")?MID:LIGHT);
                put(key,b);
            }else throw new IllegalArgumentException(path);
        }
    }
    static void build(Path nightfall,Path halloween)throws Exception{
        text("pack.mcmeta","""
            {"pack":{"min_format":[88,0],"max_format":[88,0],"description":[
              {"text":"Minerite PvP 16x\\n","color":"aqua"},
              {"text":"Place above Vector Nightfall","color":"gray"}]}}
            """);
        server();terrain();
        try(var base=new ZipFile(nightfall.toFile());var extra=new ZipFile(halloween.toFile())){
            ui(base);
            // The supplied Halloween archive carries original 16px scrolls, XP drops, eggs and portals.
            // Copy only named item sprites that the underlying pack would otherwise supply.
            for(var e:Collections.list(base.entries())){
                String f=e.getName();
                if(!f.startsWith("assets/")||!f.endsWith(".png")||files.containsKey(f))continue;
                if(!f.startsWith(MIN)||extra.getEntry(f)==null)throw new IllegalArgumentException("Uncovered "+f);
                for(String path:List.of(f,f+".mcmeta")){
                    var entry=extra.getEntry(path);
                    if(entry==null)continue;
                    if(entry.getSize()>1024*1024)throw new IOException(path);
                    try(var input=extra.getInputStream(entry)){file(path,input.readAllBytes());}
                }
            }
        }
        var image=new Canvas(64,64);var graphics=image.createGraphics();
        graphics.drawImage(art.get(NEX+face(1)),0,0,64,64,null);graphics.dispose();
        put("pack",image);
    }
    static void save(Path folder)throws Exception{
        Files.createDirectories(folder);
        try(var z=new ZipOutputStream(Files.newOutputStream(folder.resolve(ZIP)))){
            for(var kv:files.entrySet()){
                var ze=new ZipEntry(kv.getKey());
                ze.setTimeLocal(java.time.LocalDateTime.of(2026,12,13,0,0));
                z.putNextEntry(ze);z.write(kv.getValue());z.closeEntry();
            }
        }
        System.out.println("Saved "+files.size()+" entries / "+files.keySet().stream().filter(x->x.endsWith(".png")&&x.startsWith("assets/")).count()+" texture paths");
    }
    public static void main(String[] args)throws Exception{
        build(Path.of(args[0]),Path.of(args[1]));save(Path.of(args[2]));
    }
}
