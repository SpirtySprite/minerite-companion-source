import java.awt.image.BufferedImage;
import java.util.*;
import static java.lang.Math.*;

/** Each line below is one row of a 16px block face. Mineral positions are independent
 * of the stone shading. The values in each small cut run from dark lip to lit edge. */
class Strata {
    record Ore(String name,String ramp,int cut){
        int[] tones(){return palette(ramp);}
    }

    static final Ore[] CUSTOM={
        new Ore("peu_commun","103c33 137846 20ae5a 48df80 92f6a0 e2ffd0",0),
        new Ore("rare","133e52 13688c 1aa4c4 46d4ed 90f4fb e1fffc",1),
        new Ore("super_rare","192c5d 234a9b 3067df 518ffc 92baff cfecff",2),
        new Ore("epique","63311e a64b19 dd712a fa993a ffcb6e fff2b2",3),
        new Ore("elite","775420 b77b16 e5ad1e ffce43 ffe77e fffacf",4),
        new Ore("legendaire","725117 ab7919 d4a317 f0d42b fff679 fffdcc",5),
        new Ore("mythique","461b50 742d87 9e48ad c45bd3 e791f9 fce2ff",6),
        new Ore("antique","583a2e 905736 b97d51 daa578 f6c99c ffe7be",7),
        new Ore("ancestral","602342 983361 c83c77 ed5f9e ff9ec9 ffe4f4",8),
        new Ore("ultime","672b1c b84818 e77c17 ffa622 ffdd68 fff5bd",9),
        new Ore("astral","2c2264 493795 6751d9 9073ff c1acff ece5ff",10),
        new Ore("celeste","29566c 538fac 76bed5 abe7f0 d1fdff ffffff",11),
        new Ore("divin","796046 b8986c e0c491 ffe6ac fffbd7 fffffb",12),
        new Ore("primordial","733963 a95699 d979bd f292e2 ffbcf9 ffeafc",13),
        new Ore("astrallyth","11463f 197669 1ea08f 33d3b6 87f7dc e1fff9",14),
        new Ore("excellyth","52195c 8c2997 b63cbc dd55df ff99fb ffe0fa",15),
        new Ore("nebullyth","602536 942144 c82b57 f14473 ff889b ffd9dd",16),
        new Ore("pulsar","381855 6324a1 8d40d2 ab56f5 d88ffa f6e2ff",17),
        new Ore("spectral","162f4b 24577c 2878b1 4ba8df 82dafe dffaff",18),
        new Ore("void","100e1d 20162e 42295a 644185 9a7bc6 e7d7fc",19)
    };
    static final Ore[] NATURAL={
        new Ore("coal","0c0d0e 141414 1d1d1d 292929 343436 555557",20),
        new Ore("copper","783d32 a74c33 c76e50 e38965 f4ab82 ffc39c",21),
        new Ore("iron","674c3c 8c6652 aa816a cb9d84 e3bc9c ffddbc",22),
        new Ore("gold","81451a b9750a e7a913 ffd626 ffe873 fffbd7",23),
        new Ore("lapis","162753 1a3374 264aa2 315fc4 5c88ed 87adff",24),
        new Ore("redstone","690c0d a21011 c61118 e51d1e ff4941 ff9083",25),
        new Ore("emerald","0b4423 0c712f 109944 21d25b 6bf98b abffcc",26),
        new Ore("diamond","11474d 16757d 24a8ac 46d8d1 8ef6e8 d4fffa",27),
        new Ore("quartz","704537 946d5a bc9d8b e0cbbc f3e5d7 fffdf9",28),
        new Ore("ancient_debris","342120 503229 6b493c 936a55 b9907e e5c2a8",29)
    };
    static int[] palette(String p){
        return Arrays.stream(p.split(" ")).mapToInt(s->Integer.parseInt(s,16)|0xff000000).toArray();
    }
    static int blend(int a,int b,double t){
        int k=0xff000000;
        for(int i=0;i<24;i+=8)k|=(int)round((a>>i&255)*(1-t)+(b>>i&255)*t)<<i;
        return k;
    }
    static final int[] STONE=palette("444446 515152 5c5c5d 666667 727273 807f7f"),
        SLATE=palette("252528 303034 39393e 434349 505056 5f5f64"),
        ASH=palette("3f3c3a 514e4b 5c5955 6a6863 767570 85827a"),
        DARK=palette("292329 353138 413c44 4a464f 58535b 69656b"),
        DEBRIS=palette("271a18 382321 503630 62443a 8b6656 aa8870"),
        PATINA=palette("274943 346254 377967 459783 5cb79d 8ed8bd");
    static final String ROCK="""
        3444332223333443
        3333332233343322
        2223333444443212
        3212224433322233
        3322233332223344
        3443333222333443
        4433322122333333
        3322222333344422
        3333444433333222
        2244433333222333
        2333322222233443
        3332221234444333
        4333322333332222
        3433344443222233
        3332233333223334
        2332222122333443
        """, DEEP="""
        2222112233333332
        3333344332234433
        4443333332222223
        3321112223333221
        2223344333333333
        4444433222111223
        3333222223333344
        2231112333444332
        3333444333322212
        4443332222333323
        3322222233344433
        2112233333222222
        3333334443322333
        4433223332223344
        3221112223344333
        3333444433333322
        """, SEAM="""
        1333332211112222
        3444433322333333
        3332222223444433
        2211112233333222
        1223221112222211
        3344333221111233
        4322334433333334
        2222223344444322
        1112333222222211
        2333443332211222
        3443322344333333
        3222222333344422
        1112221112222221
        3333344333333322
        3444333322344433
        3222222212222223
        """, SPIRAL="""
        1111222233211111
        1233444444433221
        2344322222334432
        2432111111123432
        2431223444212433
        2431234323212433
        2421343123212433
        2421342123212432
        3421343222212432
        3421244443212422
        3421122222112421
        2432111111233422
        2344422223443322
        2233444444332221
        1122333322221121
        1111222222111111
        """;
    // Sparse cuts. Hexadecimal coordinates, followed by rows separated with slashes.
    // The stone beneath a deposit stays visible in the gaps. No symbols or center badges.
    static final String[] CUTS={
        "23:12/343 91:.2/43 b4:21/43/3 47:112/2453/33 9a:1223/.453 3c:2/34",
        "22:122/3542 96:112/453 65:2/34 45:12 3a:.122/3543/2 c9:2/43 9d:24 b2:23",
        "32:2/43 75:.2/343 92:112/2453 27:112/3543/.2 ac:12/43 5b:23/34 b8:12/4",
        "23:2/34 72:.112/2452/33 c6:23 37:.12/453 97:1/34 5c:2/43 ab:123/354",
        "42:12/343/3 a3:123/454 36:2/43 87:.12/453 b9:23 3b:112/3542 9d:34",
        "42:2/34/.3 a2:12/43 66:.12/43/3 c7:12/4 29:1/43/3 8b:112/354",
        "22:12/4 82:.12/343/3 45:.1/43/3 b7:123/54 2a:2/34 6b:.12/453/3",
        "62:12/43/3 24:1/34/.2 a5:.12/343 48:123/54 9b:21/43/3 2d:34",
        "33:112/453 b2:2/34/3 85:12/4 27:12/43/.3 6a:..2/.23/34 ba:12/45",
        "32:.12/34 92:12/453/.3 56:12/43/3 c6:2/34 29:12/45/.2 8b:123/54",
        "33:112/.43/.2 92:12/43/3 28:.12/243 87:.12/4523/3 c9:2/4 5c:234",
        "22:2/43 63:.12/43  b2:12/4 37:112/453/2 98:12/43/34 6c:23 cd:3",
        "72:112/3452 34:12/4 b6:21/43 56:.23/34/2 2b:23 9b:112/3542",
        "42:12/34 b2:2/43 26:123/.45 87:12/453/2 4b:.12/43 ba:12/34/2",
        "72:.12/343/2 24:12/43 a5:123/.54 38:12/34/3 9a:2/43/34 5d:23",
        "32:12/343 92:123/.45 57:12/43/34 b6:2/43 2b:123/54 9b:.12/43",
        "62:.12/343 24:12/43/2 a5:.23/45 58:123/.54 3c:23 9a:12/343/2",
        "33:123/54 82:12/43.2/..34 27:.12/43/3 97:12/453 5b:112/.54 cc:23",
        "82:.12/43/2 23:112/.54 c5:12/4 67:12/453/2 2b:12/34 aa:112/.54",
        "32:12/443 92:12/4  b6:12/34 36:.12/43/2 7a:12/453/2 cc:34",
        "23:112/232 92:112/32 66:121/343 b6:12/21 2a:11/232 8b:112/332 cc:21",
        "32:12/435 93:112/.343 26:.12/453 76:12/43 b8:23/4 4b:122/344 9c:43",
        "32:12/243 92:12/34 66:112/3543/.3 b7:12/43 2a:12/34 8b:123/453",
        "22:23 63:.12/245/34 b3:12/34 28:12/45 9a:.12/453 4c:123/54 cc:2",
        "33:12/34 92:123/43 c5:23 47:.12/345/3 97:12/43/32 2c:43 7c:123",
        "23:12/34 82:123/354 55:23 c6:12/4 38:.12/354 99:112/2453/33 6c:23",
        "42:12/34 a2:23/4 25:2/43 76:12/453/3 ba:12/34 3a:12/45 8d:34",
        "22:2/34 82:123/.54 c3:2/43 56:.12/354/3 a7:12/43 29:23 4b:12/43 9b:123/54",
        "32:.1/43/3 82:12/43 b5:.1/43/3 56:12/43 2b:12/4 8a:.1/43/3",
        "22:12/43 92:12/43 57:122/54 b9:12/43 3b:2/34 8d:23",
        "32:2 52:34 a3:2 66:.2/43 38:2 98:3 c9:4 4b:34 8c:2",
        "32:23 b3:4 85:2 47:3 79:12/43 c8:3 2b:4 5c:23 ad:2",
        "62:23 34:2 b5:3 76:12/43 49:2 9a:3 cc:23 3c:4"
    };
    static int[] cuts(int index,boolean top){
        int[] ink=new int[256];Arrays.fill(ink,-1);
        for(String chunk:CUTS[index].split(" +")){
            int x=Character.digit(chunk.charAt(0),16),y=Character.digit(chunk.charAt(1),16);
            for(String row:chunk.substring(3).split("/")){
                for(int j=0;j<row.length();j++)if(row.charAt(j)!='.'){
                    int u=x+j,v=y;
                    if(top){u=y;v=15-x-j;}
                    if(u<1||v<1||u>14||v>14)throw new IllegalArgumentException(index+" "+chunk);
                    ink[v*16+u]=row.charAt(j)-'0';
                }
                y++;
            }
        }
        return ink;
    }
    static BufferedImage paint(Ore ore,boolean deep,boolean top,boolean dust,int frame){
        int id=ore.cut();
        boolean ancient=(id>=5&&id<10)||id==29;
        int[] p=ore.tones(),ink=cuts(dust?id+13:id,top);
        if(id==29)Arrays.fill(ink,-1);
        int[] host=ancient?DEBRIS:deep?SLATE:id>=10&&id<15?ASH:id>=15&&id<=19?DARK:STONE;
        String face=(ancient?(top?SPIRAL:SEAM):deep?DEEP:ROCK).replace("\n","");
        BufferedImage b=new BufferedImage(16,16,BufferedImage.TYPE_INT_ARGB);
        for(int y=0;y<16;y++)for(int x=0;x<16;x++){
            int i=y*16+x,n=face.charAt(i)-'0',k=ink[i],color=host[n];
            if(ancient&&n==4&&y!=0&&face.charAt(i-16)=='3')color=host[5];
            if(k>=0){
                int[] mineral=id==21 && ((x<6&&y>5)||(x>8&&y<6)||(x>9&&y>7))?PATINA:p;
                color=mineral[k];
                if(frame>0){
                    double glint=max(0,1.0-abs(x+y*.62-frame*2)/3.3);
                    color=blend(color,mineral[5],glint*(k==4?.64:k==3?.48:.12));
                }
            }else{
                boolean under=y>1&&ink[i-16]>0,above=y<14&&ink[i+16]>0;
                if(above)color=blend(color,host[0],.72);
                if(under)color=blend(color,host[5],.84);
                if(x<14&&ink[i+1]>0&&n>=3)color=blend(color,host[1],.34);
            }
            if(x==0||x==15||y==0||y==15){
                // One-pixel ore indicator. A quieter border leaves the vein itself brighter.
                int light=x==15||y==15?2:3;
                color=blend(p[light],p[light+1],n*.055);
                if(dust)color=blend(color,host[2],.32);
            }
            b.setRGB(x,y,color);
        }
        return b;
    }
}
