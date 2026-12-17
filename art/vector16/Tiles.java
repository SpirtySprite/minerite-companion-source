import java.awt.image.*;
import java.util.*;
import static java.lang.Math.*;

/** Each character is one texel. The palettes are ordered from shadow to highlight. */
class Tiles {
    static final String STONE="""
            3333322223333444
            3444332333344433
            3333333344444333
            3322212233333333
            3223333333222333
            3333444432222223
            3344443333333322
            2333333322233332
            3222233221234443
            3332233333333333
            4433333344433222
            3333444443322233
            2333333333223333
            2222212223333344
            3343322333444443
            3333333333333333
            """;
    static final String[] LODES={"""
            ................
            .........12.....
            ..1233..1452....
            .14542...23.....
            ..321.......12..
            .......12..1453.
            ......153...32..
            .......2........
            ..122.....123...
            .1543....14542..
            ..32......33....
            .......12.....2.
            ...12.1453...43.
            ..143..32.......
            ................
            ................
            ""","""
            ................
            ....12......12..
            ...1453....1452.
            ....32......32..
            .12.....123.....
            .43....1452.....
            ........33..12..
            ...122.....143..
            ..1453......2...
            ..343...12......
            .......153..122.
            ..12....3..1453.
            .1452......32...
            ..32..123.......
            ......43........
            ................
            ""","""
            ................
            ..12...123......
            .143..1453.12...
            .......32.1452..
            ...12......32...
            ..1452..12......
            ...32...43...12.
            ............153.
            .12...122....2..
            .43..14543......
            ......32..123...
            ...12....1452...
            ..1452....32.12.
            ...32..12....43.
            .......43.......
            ................
            """};
    static final int[] GRAY=pal("303136 3d3f43 47484c 505154 57585b 616265");
    static final int[][] SAMPLE={
        pal("063e44 096b5b 1da46a 39d67d 80f59b d6ffcb"),
        pal("0b3860 0b6999 219cca 32d6ef 79f4fa d6ffff"),
        pal("652030 932f21 d45c27 f89136 ffc262 fff4c4"),
        pal("331863 591da4 8835d0 ae58fa de8aff fbe4ff"),
        pal("724016 a76514 de9823 ffc72f ffe46a fffbb3")};
    static int[] pal(String hex){
        return Arrays.stream(hex.split(" ")).mapToInt(s->0xff000000|Integer.parseInt(s,16)).toArray();
    }
    static int shade(int a,int b,double t){
        int k=0xff000000;
        for(int shift=0;shift<=16;shift+=8)k|=clamp(round(((a>>shift)&255)*(1-t)+((b>>shift)&255)*t),0,255)<<shift;
        return k;
    }
    static String grid(String s){
        s=s.replace("\n","");if(s.length()!=256)throw new IllegalArgumentException(s.length()+" pixels "+s.substring(0,16));return s;
    }
    static BufferedImage draw(String s,int[] colors){
        s=grid(s);var b=new BufferedImage(16,16,2);
        for(int i=0;i<256;i++)if(s.charAt(i)!='.')b.setRGB(i%16,i/16,colors[Character.digit(s.charAt(i),16)]);
        return b;
    }
    static BufferedImage lode(String base,int[] rock,String design,int[] ore,int style,int phase){
        base=grid(base);var b=draw(base,rock);design=grid(design);
        for(int y=0;y<16;y++)for(int x=0;x<16;x++){
            int i=y*16+x;
            int k=design.charAt(i)-'0',c=b.getRGB(x,y);
            if(style==2){
                int f=base.charAt(i)-'0';
                c=shade(ore[3],ore[f],.11);
                if(x==0||y==0)c=shade(c,ore[5],.14);
                if(x==15||y==15)c=shade(c,ore[0],.2);
            }else{
                if(k>=0)c=k==5?shade(ore[4],ore[5],.52):ore[k];
                else if(y<15&&design.charAt(i+16)!='.')c=shade(c,0xff121217,.47);
                else if(y>0&&design.charAt(i-16)!='.')c=shade(c,0xfff5f4ee,.22);
                if(style==1&&(x==0||y==0||x==15||y==15))c=ore[x==15||y==15?2:3];
            }
            // A glint crosses a few facets, then rests. No pulsing stone or flashing borders.
            if(phase>0&&k>=3){
                int d=Math.abs(2*phase-x-y/2);
                if(d<3)c=shade(c,ore[5],(3-d)*.135);
            }
            b.setRGB(x,y,c);
        }
        return b;
    }
}
