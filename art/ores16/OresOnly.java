import java.awt.image.BufferedImage;
import java.io.*;
import java.util.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.zip.*;
import javax.imageio.ImageIO;

/** Client-side art layer. Vector uses this filename to identify the selected pack. */
class OresOnly extends Strata {
    static final String ZIP="Vector Nightfall 32x - Minerite 26.2.zip";
    static final String CUSTOM_TEX="assets/minerite/textures/items/";
    static final String SPRITE="assets/vector_ores/textures/block/";
    static final String MODEL="assets/vector_ores/models/block/";
    static final String STATE="assets/minecraft/blockstates/";
    // The original 16x pack also contains HUD and item art. Only import these wall files.
    static final String WALL_TEXTURE="assets/minecraft/textures/block/";
    static final String WALL_MODEL="assets/minecraft/models/block/";
    static final String WALL_PARTICLE="assets/vector16/textures/block/blank.png";
    static final String[] WALLS="""
        andesite basalt_side basalt_top bedrock blackstone blackstone_top calcite chiseled_deepslate
        cobbled_deepslate cobblestone cracked_deepslate_bricks cracked_deepslate_tiles cracked_stone_bricks
        crying_obsidian deepslate deepslate_bricks deepslate_tiles deepslate_top diorite dripstone_block
        end_stone end_stone_bricks granite gravel mossy_cobblestone nether_bricks netherrack obsidian
        polished_andesite polished_basalt_side polished_basalt_top polished_blackstone polished_blackstone_bricks
        polished_deepslate polished_diorite polished_granite polished_tuff red_nether_bricks sand red_sand
        sandstone sandstone_bottom sandstone_top smooth_basalt smooth_stone smooth_stone_slab_side
        soul_sand soul_soil stone stone_bricks tuff tuff_bricks white_concrete
        """.strip().split("\\s+");
    static final Set<String> WALL_FILES=wallFiles();
    static Set<String> wallFiles(){
        var files=new HashSet<String>();
        for(String id:WALLS)files.add(WALL_TEXTURE+id+".png");
        for(String id:List.of("stone","blackstone","netherrack","end_stone","white_concrete"))
            files.add(WALL_MODEL+id+".json");
        files.add(WALL_PARTICLE);
        return Set.copyOf(files);
    }
    static void walls(Path old16)throws IOException{
        try(var src=new ZipFile(old16.toFile())){
            for(String name:WALL_FILES){
                var entry=src.getEntry(name);
                if(entry==null)throw new IOException("Missing wall asset "+name);
                try(var in=src.getInputStream(entry)){file(name,in.readAllBytes());}
            }
        }
    }
    static final Map<String,String> HIDE=Map.of("gold_ore","stone","deepslate_gold_ore","deepslate",
        "nether_gold_ore","netherrack","nether_quartz_ore","netherrack");
    static final SortedMap<String,byte[]> data=new TreeMap<>();
    static void file(String path,byte[] buf){
        if(data.putIfAbsent(path,buf)!=null)throw new IllegalArgumentException(path);
    }
    static void text(String path,String content){file(path,content.getBytes(StandardCharsets.UTF_8));}
    static void image(String path,BufferedImage img)throws IOException{
        var buf=new ByteArrayOutputStream();ImageIO.write(img,"png",buf);file(path+".png",buf.toByteArray());
    }
    static String serverKey(int i){
        return i>=5&&i<=9?"ancient_debris_"+CUSTOM[i].name()+"_side":CUSTOM[i].name()+"_ore";
    }
    static void custom(String id,Ore o,boolean top,boolean dust)throws IOException{
        boolean animated=o.cut()>0;
        var strip=new BufferedImage(16,animated?192:16,BufferedImage.TYPE_INT_ARGB);
        for(int frame=0;frame<strip.getHeight()/16;frame++){
            var sprite=paint(o,false,top,dust,frame);
            strip.setRGB(0,16*frame,16,16,sprite.getRGB(0,0,16,16,null,0,16),0,16);
        }
        image(CUSTOM_TEX+id,strip);
        if(animated){
            int rest=30+(o.cut()*7)%23;
            text(CUSTOM_TEX+id+".png.mcmeta","{\"animation\":{\"frametime\":3,\"frames\":[{\"index\":0,\"time\":"+rest+"},1,2,3,4,5,6,7,8,9,10,11]}}");
        }
    }
    static void redirect(String block,String model){
        text(STATE+block+".json","{\"variants\":{\"\":{\"model\":\""+model+"\"}}}");
    }
    static void placed(String id,Ore metal,boolean deep)throws IOException{
        if(HIDE.containsKey(id)){
            redirect(id,"minecraft:block/"+HIDE.get(id));
            return;
        }
        boolean debris=id.equals("ancient_debris");
        String base=debris?"cube_column":"cube_all";
        String texture="vector_ores:block/"+id;
        String params=debris?"\"side\":\""+texture+"_side\",\"end\":\""+texture+"_top\"":"\"all\":\""+texture+"\"";
        // Keep the selected No Block Break Particles layer's sprite for particle lookup.
        text(MODEL+id+".json","{\"parent\":\"minecraft:block/"+base+"\",\"textures\":{"+params+",\"particle\":\"minecraft:block/blank\"}}");
        redirect(id,texture);
        image(SPRITE+id+(debris?"_side":""),paint(metal,deep,false,false,0));
        if(debris)image(SPRITE+id+"_top",paint(metal,false,true,false,0));
    }
    static void build(Path old16)throws IOException{
        if(old16!=null)walls(old16);
        text("pack.mcmeta","""
            {"pack":{"min_format":[88,0],"max_format":[88,0],"description":[
              {"text":"%s  •  16x","color":"aqua","bold":true},
              {"text":"\\nMinerite  /  World blocks only","color":"gray","bold":false}]}}
            """.formatted(old16==null?"ORES ONLY":"ORES + GRAY WALLS"));
        for(int i=0;i<CUSTOM.length;i++){
            var p=CUSTOM[i];String key=serverKey(i);
            custom(key,p,false,false);
            if(i>=5&&i<=9)custom(key.replace("_side","_top"),p,true,false);
            if(i>=17)custom(p.name()+"_dust_ore",p,false,true);
        }
        for(int i=0;i<8;i++){
            var p=NATURAL[i];
            placed(p.name()+"_ore",p,false);
            placed("deepslate_"+p.name()+"_ore",p,true);
        }
        placed("nether_gold_ore",NATURAL[3],false);
        placed("nether_quartz_ore",NATURAL[8],false);
        placed("ancient_debris",NATURAL[9],false);
        var icon=new BufferedImage(64,64,BufferedImage.TYPE_INT_ARGB);
        var g=icon.createGraphics();g.drawImage(paint(NATURAL[7],false,false,false,0),0,0,64,64,null);g.dispose();
        image("pack",icon);
    }
    public static void main(String[] args)throws Exception{
        if(args.length<1||args.length>2)throw new IllegalArgumentException("OresOnly outputDir [previous16x.zip]");
        build(args.length==2?Path.of(args[1]):null);
        var out=Files.createDirectories(Path.of(args[0])).resolve(ZIP);
        try(var z=new ZipOutputStream(Files.newOutputStream(out))){
            for(var e:data.entrySet()){
                String f=e.getKey();
                if(f.startsWith("assets/")&&!(f.startsWith(CUSTOM_TEX)||f.startsWith(SPRITE)||f.startsWith(MODEL)||f.startsWith(STATE)||WALL_FILES.contains(f)))
                    throw new AssertionError(f);
                if(f.startsWith(CUSTOM_TEX)&&!f.matches(".*/([a-z_]+_ore|ancient_debris_[a-z]+_(side|top))\\.png(\\.mcmeta)?"))
                    throw new AssertionError("Non-ore texture: "+f);
                var entry=new ZipEntry(f);
                entry.setTimeLocal(java.time.LocalDateTime.of(2026,12,13,0,0));z.putNextEntry(entry);
                z.write(e.getValue());z.closeEntry();
            }
        }
        System.out.println("Generated "+data.size()+" entries / "+Files.size(out)+" bytes");
    }
}
