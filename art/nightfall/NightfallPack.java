import java.util.*;
import java.util.function.IntFunction;
import java.io.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.zip.*;
import javax.imageio.ImageIO;
import static java.lang.Math.*;

/** The only input to the pack builder is the original drawing code in this directory. */
public class NightfallPack extends InterfaceArt {
    static final String ZIP="Vector Nightfall 32x - Minerite 26.2.zip";
    static final String MC="assets/minecraft/textures/",BLOCK=MC+"block/",ITEM=MC+"item/",GUI=MC+"gui/",SPRITE=GUI+"sprites/",
        HUD=SPRITE+"hud/",MIN="assets/minerite/textures/items/",NEX="assets/nexo/textures/atlas/item/minerite/items/";
    static final Map<String,byte[]> files=new TreeMap<>();
    static final Map<String,Pixels> art=new LinkedHashMap<>();
    static final String[] CONTAINERS="inventory generic_54 shulker_box crafting_table anvil furnace blast_furnace smoker dispenser hopper beacon brewing_stand crafter stonecutter grindstone cartography_table smithing".split(" ");
    static void file(String path,byte[] content){
        if(files.putIfAbsent(path,content)!=null)throw new IllegalArgumentException("Repeated asset "+path);
    }
    static void text(String path,String content){file(path,content.getBytes(StandardCharsets.UTF_8));}
    static void image(String key,Pixels pic){
        var bytes=new ByteArrayOutputStream();
        try{ImageIO.write(pic.image,"png",bytes);}catch(IOException ex){throw new UncheckedIOException(ex);}
        file(key+".png",bytes.toByteArray());art.put(key,pic);
    }
    static void animated(String name,int frames,int ticks,IntFunction<Pixels> generator){
        Pixels strip=null;
        for(int i=0;i<frames;i++){
            Pixels frame=generator.apply(i);
            if(frame.w!=frame.h)throw new IllegalArgumentException(name);
            if(i==0)strip=new Pixels(frame.w,frame.h*frames);
            strip.paste(frame,0,frame.h*i);
        }
        image(name,strip);
        text(name+".png.mcmeta","{\"animation\":{\"frametime\":"+ticks+",\"interpolate\":false}}");
    }
    static void both(String id,IntFunction<Pixels> generator,boolean animate,int ticks){
        if(animate)animated(MIN+id,12,ticks,generator);else image(MIN+id,generator.apply(-1));
        // Nexo reads a different sprite on the items atlas. Keep it still for a steady inventory.
        image(NEX+id,generator.apply(-1));
    }
    static void ores(){
        for(int i=0;i<20;i++){
            final int index=i;
            var p=TIER[i];String key=oreId(i);
            if(i>=5&&i<=9){
                both(key+"_top",f->custom(index,f,true,false),true,5);
                both(key+"_side",f->custom(index,f,false,false),true,5);
            }else both(key,f->custom(index,f,false,false),i>=1,4+i%3);
            image(MIN+p.id+"_fragment",fragment(p,index));
            Pixels bar=ingot(p,i);
            if(i>=10)animated(MIN+p.id+"_ingot",12,6,f->glint(bar,f));
            else image(MIN+p.id+"_ingot",bar);
            if(i>=17){
                image(MIN+p.id+"_dust",dust(p));
                both(p.id+"_dust_ore",f->custom(index,f,false,true),true,6);
            }
        }
        both("feuilles_mortes",f->relic(2,f),false,5);
        both("soul_bedrock",f->relic(0,f),false,6);
        both("soul_bedrock_fragile",f->relic(1,f),true,6);
    }
    static void serverItems(){
        String[] tierIds={"commun","rare","legendaire","mythique","divin","primordial","void","halloween"};
        int[] rank={0,1,5,6,12,13,19,3};
        for(int i=0;i<rank.length;i++)image(MIN+"scroll_"+tierIds[i],scroll(TIER[rank[i]]));
        String[] candies={"20","50","500","2000","5000","10000","25000","transcendant"};
        for(int i=0;i<candies.length;i++)image(MIN+"bonbon_xp_"+candies[i],candy(TIER[new int[]{0,1,4,3,6,8,11,15}[i]],i));
        for(int i:new int[]{4,8,12,19})image(MIN+"radar_"+TIER[i].id,radar(TIER[i]));
        image(MIN+"radar_transcendant",radar(TIER[14]));
        image(MIN+"emeraude",chunk(EMERALD,true));
        image(MIN+"egg",egg(IRON));image(MIN+"egg_alea",egg(TIER[10]));
        image(MIN+"egg_cresus",egg(GOLD));image(MIN+"egg_shiny",egg(DIAMOND));
        for(String id:List.of("gland","canne_sucre","fleche_droite","soul"))image(MIN+id,extra(id));
        for(String id:List.of("overworld_portal","heavens_portal","heavens_portal_diagonal","nether_portal")){
            Palette p=id.startsWith("nether")?TIER[10]:id.startsWith("over")?TIER[0]:TIER[14];
            animated(MIN+id,16,4,f->portal(p,f,id.endsWith("diagonal")));
        }
        // Only the upload's older ore/item identifiers. They are harmless on current servers.
        for(String id:List.of("ketherium","diamant_rare","emeraude_epique")){
            int i=id.equals("ketherium")?14:id.startsWith("diamant")?1:0;
            image(MIN+id+"_ore",custom(i,-1,false,false));
            if(i==14){
                image(MIN+id+"_fragment",fragment(TIER[i],i));image(MIN+id+"_ingot",ingot(TIER[i],i));
            }else image(MIN+id,chunk(i==1?DIAMOND:EMERALD,true));
        }
        for(int i:new int[]{0,1,3,5,6}){
            String key=i==0?"commun":TIER[i].id;
            image(MIN+"netherite_ingot_"+key,ingot(TIER[i],i));
            image(MIN+"netherite_scrap_"+key,fragment(TIER[i],i));
            for(boolean top:new boolean[]{false,true})
                image(MIN+"ancient_debris_"+(top?"top_":"side_")+key,custom(i,-1,top,false));
        }
    }
    static void terrain(){
        for(String id:STONES)image(BLOCK+id,rock(id));
        for(Palette p:STANDARD){
            for(String s:List.of("stone","deepslate")){
                String path=BLOCK+(s.equals("stone")?"":"deepslate_")+p.id+"_ore";
                if(p==DIAMOND||p==EMERALD||p==RED)animated(path,12,6,f->vanilla(s,p,f,false));
                else image(path,vanilla(s,p,-1,false));
            }
            image(BLOCK+p.id+"_block",compact(p==IRON?STEEL:p,false));
        }
        image(BLOCK+"nether_quartz_ore",vanilla("netherrack",QUARTZ,-1,false));
        image(BLOCK+"nether_gold_ore",vanilla("netherrack",GOLD,-1,false));
        image(BLOCK+"gilded_blackstone",vanilla("blackstone",GOLD,-1,false));
        for(String face:List.of("side","top"))
            animated(BLOCK+"ancient_debris_"+face,12,6,f->vanilla("netherrack",NETHER,f,face.equals("top")));
        image(BLOCK+"netherite_block",compact(NETHER,false));
        image(BLOCK+"amethyst_block",compact(AMETHYST,true));
        Pixels budding=compact(AMETHYST,true);
        budding.path(INK,5,5,16,16,26,6);budding.path(INK,5,26,16,16,26,26);budding.jewel(16,16,6,6,AMETHYST);
        image(BLOCK+"budding_amethyst",budding);
        for(Palette p:new Palette[]{IRON,GOLD,COPPER})image(BLOCK+"raw_"+p.id+"_block",compact(p,true));
        for(String face:List.of("side","top","bottom"))image(BLOCK+"tnt_"+face,tnt(face));
        for(int n=0;n<10;n++)image(BLOCK+"destroy_stage_"+n,crack(n));
        for(Palette p:new Palette[]{IRON,GOLD,COPPER,NETHER}){
            Palette metal=p==IRON?STEEL:p;
            image(ITEM+p.id+"_ingot",ingot(metal,-1));
            if(p!=NETHER){
                image(ITEM+"raw_"+p.id,chunk(p,false));
                var nugget=new Mine();nugget.jewel(16,15,7,6,metal);image(ITEM+p.id+"_nugget",nugget.outline(INK));
            }
        }
        image(ITEM+"netherite_scrap",fragment(NETHER,8));
        image(ITEM+"diamond",chunk(DIAMOND,true));image(ITEM+"emerald",chunk(EMERALD,true));
        image(ITEM+"coal",chunk(COAL,false));image(ITEM+"charcoal",fragment(COAL,3));
        image(ITEM+"flint",fragment(STEEL,2));image(ITEM+"lapis_lazuli",chunk(LAPIS,true));
        image(ITEM+"redstone",dust(RED));image(ITEM+"glowstone_dust",dust(GOLD));
        image(ITEM+"amethyst_shard",fragment(AMETHYST,2));image(ITEM+"quartz",fragment(QUARTZ,4));
        image(ITEM+"prismarine_shard",fragment(TIER[14],1));image(ITEM+"prismarine_crystals",chunk(TIER[14],false));
        for(Palette p:new Palette[]{P("wooden",0x3e1f21,0x714124,0xab7247,0xf3be79),P("stone",0x272338,0x51566a,0x858ea5,0xcacdd6),COPPER,IRON,GOLD,DIAMOND,NETHER})
            image(ITEM+(p==GOLD?"golden":p.id)+"_pickaxe",pick(p==IRON?STEEL:p));
    }
    // Vector's ore browser uses private item IDs. Supply independent thumbnails so the
    // user's explicit ORIGINAL texture mode still resolves the mod's unmodified artwork.
    static void catalogIcon(String group,String id,String source,boolean sides){
        boolean bar=group.equals("wiki");
        String path="item/nightfall/"+id;
        String texture="nightfall:"+path;
        text("assets/kiru_library/items/"+group+"/"+id+".json",
            "{\"model\":{\"type\":\"minecraft:model\",\"model\":\""+texture+"\"}}");
        for(String suffix:sides?List.of("_side","_top"):List.of("")){
            var sample=new Mine();
            sample.paste(art.get(source+suffix),0,0);
            image("assets/nightfall/textures/"+path+suffix,sample);
        }
        String base=bar?"item/generated":sides?"block/cube_bottom_top":"block/cube_all";
        String refs=sides?
            "\"side\":\""+texture+"_side\",\"top\":\""+texture+"_top\",\"bottom\":\""+texture+"_top\"":
            "\""+(bar?"layer0":"all")+"\":\""+texture+"\"";
        text("assets/nightfall/models/"+path+".json","{\"parent\":\"minecraft:"+base+"\",\"textures\":{"+refs+"}}");
    }
    static void vectorIcons(){
        for(int i=0;i<20;i++){
            String id=oreId(i),bar=TIER[i].id+"_ingot";
            catalogIcon("ores/custom",id,NEX+id,i>=5&&i<=9);
            if(i>=5)catalogIcon("wiki",bar,MIN+bar,false);
        }
        for(var p:STANDARD)for(String prefix:List.of("","deepslate_")){
            String id=prefix+p.id+"_ore";catalogIcon("ores/vanilla",id,BLOCK+id,false);
        }
        for(String id:List.of("nether_gold_ore","nether_quartz_ore","ancient_debris"))
            catalogIcon("ores/vanilla",id,BLOCK+id,id.equals("ancient_debris"));
    }
    static void ui(){
        for(String name:CONTAINERS)image(GUI+"container/"+name,container(name));
        for(String name:List.of("hotbar","hotbar_selection","hotbar_offhand_left","hotbar_offhand_right"))image(HUD+name,hotbar(name));
        for(String id:"air air_bursting air_empty armor_empty armor_full armor_half food_empty food_empty_hunger food_full food_full_hunger food_half food_half_hunger".split(" "))image(HUD+id,status(id));
        for(String base:new String[]{"","poisoned_","frozen_","absorbing_","withered_"})
            for(String hard:new String[]{"","hardcore_"})for(String value:new String[]{"half","full"})for(String blink:new String[]{"","_blinking"}){
                String id=base+hard+value+blink;image(HUD+"heart/"+id,heart(id));
            }
        for(String id:List.of("container","container_blinking","container_hardcore","container_hardcore_blinking","vehicle_container","vehicle_full","vehicle_half"))
            image(HUD+"heart/"+id,heart(id));
        for(String id:List.of("experience_bar_progress","experience_bar_background","jump_bar_progress","jump_bar_background","jump_bar_cooldown"))image(HUD+id,bar(id));
        for(String id:List.of("yellow_background","yellow_progress"))image(SPRITE+"boss_bar/"+id,bar(id));
        for(String id:List.of("back","front")){
            var b=new Pixels(24,24);
            if(id.equals("back"))b.bevel(3,3,18,18,2,a(0x5acbf8,84));
            else{
                b.bevel(2,2,20,20,2,SKY);b.bevel(3,3,18,18,1,0);
                b.rect(4,2,5,1,WHITE);b.rect(15,21,5,1,WHITE);
            }
            String path=SPRITE+"container/slot_highlight_"+id;
            image(path,b);nine(path,24,4);
        }
        var sl=new Pixels(18,18);slot(sl,0,0,18,false);image(SPRITE+"container/slot",sl);
        for(String id:List.of("text_field","text_field_disabled")){
            var f=new Pixels(110,16);f.bevel(0,0,110,16,3,id.endsWith("disabled")?EDGE:SKY);
            f.bevel(1,1,108,14,2,c(0x0c1327));image(SPRITE+"container/anvil/"+id,f);
        }
        for(String id:List.of("background","frame")){
            var f=new Pixels(100,100);
            if(id.equals("background"))f.bevel(3,3,94,94,4,a(0x0e1426,249));
            else {
                f.bevel(3,3,94,94,4,INK);f.bevel(4,4,92,92,3,c(0x668ac5));f.bevel(5,5,90,90,3,0);
                f.rect(8,4,84,1,SKY);f.rect(8,95,84,1,VIOLET);
            }
            image(SPRITE+"tooltip/"+id,f);nine(SPRITE+"tooltip/"+id,100,10);
        }
    }
    static void nine(String path,int size,int margin){
        text(path+".png.mcmeta","{\"gui\":{\"scaling\":{\"type\":\"nine_slice\",\"width\":"+size+",\"height\":"+size+",\"border\":"+margin+",\"stretch_inner\":true}}}");
    }
    static void write(Path out)throws IOException{
        Files.createDirectories(out);
        try(var zip=new ZipOutputStream(Files.newOutputStream(out.resolve(ZIP)))){
            for(var e:files.entrySet()){
                var ze=new ZipEntry(e.getKey());ze.setTimeLocal(java.time.LocalDateTime.of(2026,12,13,0,0));
                zip.putNextEntry(ze);zip.write(e.getValue());zip.closeEntry();
            }
        }
        var ids=files.keySet().stream().filter(k->k.startsWith("assets/")&&k.endsWith(".png"))
            .map(k->k.substring(7).replaceFirst("/",":")).toList();
        Files.write(out.resolve("nightfall-textures.txt"),ids,StandardCharsets.UTF_8);
        System.out.println(ids.size()+" textures, "+files.values().size()+" files, "+Files.size(out.resolve(ZIP))+" bytes");
    }
    static void generate(){
        text("pack.mcmeta","""
          {"pack":{"min_format":[88,0],"max_format":[88,0],"description":[
              {"text":"NIGHTFALL  ","color":"#84f7ff","bold":true},
              {"text":"32x  /  Minerite\\n","color":"#c5bfff","bold":false},
              {"text":"Crystal ores · Dark stone · HUD","color":"#b3c6df","bold":false}]}}
          """);
        ores();terrain();serverItems();ui();vectorIcons();
        image("pack",Cavern.cover());
    }
    public static void main(String[] args)throws Exception{
        generate();write(Path.of(args.length>0?args[0]:"."));
    }
}
