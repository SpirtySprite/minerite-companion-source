import java.util.SplittableRandom;
import static java.lang.Math.*;

/** The seams are periodic. Neighboring blocks never acquire a rectangular outline. */
class Rock extends Pixels {
    Rock(int w,int h){super(w,h);}
    static final Palette[] TIER={
        P("peu_commun",0x0b454d,0x00826b,0x21e685,0xafff99),
        P("rare",0x0f3976,0x0077b5,0x0bdcfb,0x96fff5),
        P("super_rare",0x23166c,0x243cd0,0x367bff,0x87c9ff),
        P("epique",0x721638,0xd63c1e,0xff8824,0xffda73),
        P("elite",0x903912,0xe68811,0xffd534,0xfffa92),
        P("legendaire",0x694014,0xbb8605,0xffdf25,0xf6ff8e),
        P("mythique",0x46137d,0x8723cf,0xcd50ff,0xffa4ff),
        P("antique",0x692c40,0xb85d40,0xeb9959,0xffe399),
        P("ancestral",0x750947,0xba1768,0xff519f,0xffadda),
        P("ultime",0x901932,0xf2530d,0xffad00,0xffef73),
        P("astral",0x291881,0x4720da,0x8260ff,0xcbacff),
        P("celeste",0x165085,0x3e9bdb,0x93edff,0xe0fffe),
        P("divin",0x975552,0xebaf68,0xffe8a0,0xffffee),
        P("primordial",0x70217e,0xc442b4,0xff8aeb,0xffd0fb),
        P("astrallyth",0x004460,0x008c8d,0x00ffd3,0x86ffea),
        P("excellyth",0x480d61,0x9d00a6,0xfb20e9,0xff95f7),
        P("nebullyth",0x750032,0xd70950,0xff3872,0xffa3bf),
        P("pulsar",0x290866,0x5c03ac,0xad32ff,0xe47aff),
        P("spectral",0x132b72,0x1758ae,0x209af1,0x77edff),
        P("void",0x111033,0x372187,0x7850ee,0xc890ff)
    };
    static final Palette COAL=P("coal",0x020411,0x101324,0x293049,0x808db2),
        IRON=P("iron",0x543442,0x93615d,0xe29d79,0xffdab2),
        COPPER=P("copper",0x5b2035,0xb34027,0xf6733f,0xffbf83),
        GOLD=P("gold",0x873215,0xd6640e,0xffca1c,0xfff993),
        RED=P("redstone",0x59092c,0xc40c29,0xff2033,0xff9494),
        LAPIS=P("lapis",0x14125c,0x1e2db5,0x2858ff,0x67a8ff),
        EMERALD=P("emerald",0x01404a,0x008557,0x00ec71,0x7affaa),
        DIAMOND=P("diamond",0x0a4974,0x009dbb,0x13f6fb,0xb5ffff),
        QUARTZ=P("quartz",0x674267,0xab8594,0xffe5dc,0xfffbee),
        NETHER=P("netherite",0x250f26,0x553445,0xa27169,0xf6ba88),
        AMETHYST=P("amethyst",0x401066,0x7946bb,0xb485fb,0xf3c6ff),
        STEEL=P("steel",0x29324e,0x586783,0xaaccdf,0xe6fcff);
    static final Palette[] STANDARD={COAL,IRON,COPPER,GOLD,RED,LAPIS,EMERALD,DIAMOND};
    static final String[] STONES=("stone smooth_stone smooth_stone_slab_side andesite polished_andesite "+
        "granite polished_granite diorite polished_diorite tuff polished_tuff calcite deepslate deepslate_top "+
        "polished_deepslate cobbled_deepslate cobblestone mossy_cobblestone basalt_side basalt_top polished_basalt_side "+
        "polished_basalt_top smooth_basalt blackstone blackstone_top bedrock netherrack end_stone dripstone_block "+
        "stone_bricks cracked_stone_bricks deepslate_bricks cracked_deepslate_bricks deepslate_tiles "+
        "cracked_deepslate_tiles polished_blackstone polished_blackstone_bricks chiseled_deepslate soul_soil soul_sand "+
        "nether_bricks red_nether_bricks crying_obsidian obsidian gravel sandstone sandstone_bottom sandstone_top "+
        "end_stone_bricks tuff_bricks").split(" ");
    static int stoneBase(String id){
        if(id.contains("blackstone"))return 0x242031;
        if(id.contains("obsidian"))return 0x151229;
        if(id.contains("bedrock"))return 0x202433;
        if(id.contains("deepslate"))return 0x202636;
        if(id.contains("basalt"))return 0x292839;
        if(id.contains("cobble"))return 0x383c4b;
        if(id.contains("andesite"))return 0x353d4c;
        if(id.contains("granite"))return 0x513b44;
        if(id.contains("diorite"))return 0x53596c;
        if(id.contains("nether"))return id.startsWith("red")?0x591e30:0x3c1f30;
        if(id.contains("end_stone"))return 0x48435b;
        if(id.contains("sandstone"))return 0x847160;
        if(id.contains("soul_"))return 0x382636;
        if(id.contains("tuff"))return 0x303d43;
        if(id.contains("calcite"))return 0x75768a;
        if(id.contains("dripstone"))return 0x4c3b3b;
        if(id.contains("gravel"))return 0x464552;
        return 0x34394a;
    }
    static int wrap(int k,int scale){return Math.floorMod(k,scale);}
    static int hash(int x,int y,int seed){
        int n=(x*0x10303601+y*0x9e3779b9+seed)*0x21f0aaad;
        n=(n^n>>>17)*0x735a2d97;return (n^n>>>15)&0x7fffffff;
    }
    static int tile(int x,int y,int step,int seed,int span){
        return hash(wrap(x,32)/step,wrap(y,32)/step,seed)%(span*2+1)-span;
    }
    static Pixels rock(String id){
        Pixels b=new Pixels(32,32);
        int root=stoneBase(id);
        boolean cobble=id.contains("cobble"),moss=id.contains("mossy"),slate=id.contains("deepslate"),
            nether=id.equals("netherrack"),basalt=id.endsWith("basalt_side"),smooth=id.startsWith("smooth"),
            polish=id.startsWith("polished"),brick=id.endsWith("bricks")||id.endsWith("tiles"),end=id.startsWith("end_stone"),
            gravel=id.equals("gravel"),hard=id.contains("bedrock"),obs=id.endsWith("obsidian");
        int seed=id.replace("mossy_","").replace("cracked_","").hashCode();
        int cells=cobble?4:gravel?8:hard?6:nether?5:3,rows=basalt?2:slate&&!id.endsWith("top")?6:cells;
        if(basalt)cells=6;
        int n=cells*rows;
        int[] px=new int[n],py=new int[n],t=new int[n],cell=new int[1024];
        var rng=new SplittableRandom(seed);
        for(int i=0;i<n;i++){
            px[i]=ir(32*(i%cells+rng.nextDouble(.06,.94))/cells);
            py[i]=ir(32*(i/cells+rng.nextDouble(.06,.94))/rows);
            t[i]=rng.nextInt(-6,7);
        }
        for(int y=0;y<32;y++)for(int x=0;x<32;x++){
            int u=x+tile(x,y,4,seed,1),v=y+tile(x+2,y,4,seed+7,1);
            double best=1e9;
            for(int i=0;i<n;i++){
                double dx=abs(u-px[i]),dy=abs(v-py[i]);
                dx=min(dx,32-dx)*cells;dy=min(dy,32-dy)*rows;
                double d=dx*dx+dy*dy+.38*dx*dy;
                if(d<best){best=d;cell[y*32+x]=i;}
            }
        }
        for(int y=0;y<32;y++)for(int x=0;x<32;x++){
            int ix=y*32+x,k=cell[ix];
            boolean top=k!=cell[wrap(y-1,32)*32+x],left=k!=cell[y*32+wrap(x-1,32)],
                bottom=k!=cell[wrap(y+1,32)*32+x],right=k!=cell[y*32+wrap(x+1,32)];
            int v=t[k]+tile(x+2,y+2,4,seed+3,4)+tile(x,y,2,seed+11,3)+tile(x,y,1,seed+13,1);
            if(top||left)v+=cobble||hard?13:slate||obs?8:4;
            if(bottom||right)v-=cobble?24:hard?17:slate||obs?10:5;
            if(hard||gravel)v+=tile(x,y,2,seed+29,9);
            if(smooth||polish)v/=2;
            if(brick){
                int bh=id.endsWith("tiles")?8:16,bw=id.endsWith("tiles")?16:32;
                int u=(x+y/bh*bw/2)%bw,r=y%bh;
                if(u==0||r==0)v-=19;
                else if(u==1||r==1)v+=12;
                else if(u==bw-1||r==bh-1)v-=5;
            }else if(polish||id.startsWith("chiseled")){
                if(x==0||y==0)v+=10;
                if(x==31||y==31)v-=13;
            }
            if(id.equals("smooth_stone_slab_side"))v+=y%16==0?10:y%16==15?-13:0;
            int color=add(root,v);
            if(moss&&tile(x+4,y,4,26,10)+tile(x,y,2,762,5)>4)color=mix(color,0x416246,.71);
            if(obs&&(bottom||right)&&k%3==0)color=mix(color,id.startsWith("crying")?0x9935f4:0x483569,.68);
            b.dot(x,y,color);
        }
        // Narrow mineral bands and tiny broken planes, never a noisy full-screen stipple.
        for(int i=0;i<(polish||smooth?4:16);i++){
            int x=rng.nextInt(32), y=rng.nextInt(32);
            int length=rng.nextInt(1,slate?9:6),val=rng.nextBoolean()?5:-7;
            for(int j=0;j<length;j++){
                int u=wrap(x+(basalt?0:j),32),v=wrap(y+(basalt?j:slate?0:j/3),32);
                b.dot(u,v,add(b.at(u,v),val));
            }
        }
        if(end||nether)for(int i=0;i<6;i++){
            int x=rng.nextInt(3,29),y=rng.nextInt(3,29);
            b.rect(x-1,y,3,2,add(root,-11));b.rect(x,y+2,2,1,add(root,7));b.dot(x-1,y,add(root,-18));
        }
        if(id.startsWith("cracked"))b.path(add(root,-19),19,0,15,7,16,10,9,16,11,21,5,26,6,31);
        if(id.equals("soul_sand"))for(int i=0;i<4;i++){
            int x=4+(i%2)*15+i,y=5+(i/2)*15;
            b.oval(x,y,1.3,1.7,c(0x1f1024));b.oval(x+5,y,1.3,1.7,c(0x1f1024));b.oval(x+3,y+4,1.5,2,c(0x261424));
        }
        return b;
    }
}
