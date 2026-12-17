// Run "java design/BadgeFont.java" from the repository root to regenerate the bitmap typeface.
import java.awt.image.BufferedImage;
import java.nio.file.*;
import javax.imageio.ImageIO;
import java.util.*;

class BadgeFont {
    // Five rows per character. Each two-digit hex mask describes a row, MSB on the left.
    static final String ABC="ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789 _-+.!?/:#[]<>&'*=()";
    static final String[] masks=("""
        1f1b1f1b1b 1e1b1e1b1e 1f1818181f 1e1b1b1b1e 1f181e181f 1f181e1818
        1f181b1b1f 1b1b1f1b1b 1f0c0c0c1f 1f03031b1f 1b1b1e1b1b 181818181f
        111b1f1b1b 1b1f1f1b19 1f1b1b1b1f 1f1b1f1818 1f1b1b1f03 1f1b1e1b1b
        1f181f031f 1f0c0c0c0c 1b1b1b1b1f 1b1b1b0e04 1b1b1f1f11 1b0e040e1b
        1b1b1f0c0c 1f030e181f
        1f1b1b1b1f 0c1c0c0c1f 1f031f181f 1f030f031f 1b1b1f0303
        1f181f031f 1f181f1b1f 1f03060c0c 1f1b1f1b1f 1f1b1f031f
        0000000000 000000001f 00001f0000 00041f0400 000000000c 0c0c0c000c
        1e030e000c 0103060c18 000c000c00 0a1f0a1f0a 0e0c0c0c0e 0e0606060e
        03060c0603 180c060c18 0c12151a0f 0c0c080000 00150e1500 001f001f00 060c0c0c06 0c0606060c
        """).strip().split("\\s+");
    // Border, highlight, face, midtone, foot, bevel.
    static final String[] palettes={
        "1c1720 ffffff ffffff f0f0f0 cccccc 888888",
        "1e0a0c ff6b6b f43f3f de2828 a0141b 780d15",
        "004916 99ffba 00f73f 00f73f 00f73f 007b25",
        "043a2a a9ffe1 12e6a4 12e6a4 12e6a4 0a7a56",
        "024046 a6e1f2 0edaeb 0edaeb 0edaeb 015f7a",
        "0d1b4a b8ccff 3d7dff 3d7dff 3d7dff 1f3f9e",
        "492c00 f7d7a1 f78900 f78900 f78900 7b4a00",
        "493a00 f4e4a4 f0b208 f0b208 f0b208 7b6200",
        "494800 f1f2a6 e9dc0f e9dc0f e9dc0f 7b7900",
        "3a2b05 ffffff fff3b0 ffd83a c98700 4e3200",
        "2a2218 fff6dc f0dfb0 d9c08a 8a6c3c 34261a",
        "440430 d698c4 a91b87 892179 4a2d5d 1a1b29",
        "4a0a38 eaa2ca d44a9c bb428e 8a3372 34142d",
        "2a1240 feaccf fe79b2 ec54a3 c63f8e 7b2049",
        "241336 e4c8f0 cf8eeb a178f4 708df9 54418b",
        "1e152c b7eef4 61e2ef 55bff5 5783ea 40588d",
        "181622 fef8e7 fef0cf ffa6bd 91dcff 968684",
        "0f1226 b5c2ff 839aff 736ce7 594bc1 232847",
        "0d0a1a 99ebff 3de0ff 9063ed ff94cb 39285c",
        "050309 caacfc 9971df 6834a1 321953 140c25",
        "090c18 ebeff6 aebfdc 829ec4 4e5f8a 243b58",
        "1a120a ffed95 ffb642 eb8725 c85218 833913",
        "1a0b26 ffdd79 ff9236 ff6d20 e74225 84245b"
    };
    static final int[] tree={0,0x1e0a0c,0xffd54a,0x5dbb46,0x2e7d32,0xe53935,0x7a4a22};
    static final String[] pine={"0012100","0133410","1353441","0133410","1333541","3533444","1116111","0001000"};
    public static void main(String[] args)throws Exception{
        if(ABC.length()!=masks.length)throw new AssertionError(ABC.length()+" "+masks.length);
        var image=new BufferedImage(64*7,(palettes.length+1)*8,BufferedImage.TYPE_INT_ARGB);
        var chars=new StringJoiner(",","[","]");
        for(int p=0;p<=palettes.length;p++){
            boolean lights=p==palettes.length;
            var row=new StringBuilder();
            int[] rgb=Arrays.stream(palettes[lights?1:p].split(" ")).mapToInt(s->Integer.parseInt(s,16)).toArray();
            int[] colors={0,1,2,3,3,4,5,0};
            for(int i=0;i<64;i++){
                row.append((char)(i<ABC.length()+2?0xe000+64*p+i:0));
                if(i>=ABC.length()+2)continue;
                for(int y=0;y<8;y++)for(int x=0;x<7;x++){
                    int c;
                    if(i>=ABC.length()){
                        c=tree[pine[y].charAt(i==ABC.length()?x:6-x)-'0'];
                        if(c==0)continue;
                    }else{
                        int mask= y==0||y==7?0:Integer.parseInt(masks[i].substring(Math.min(y-1,4)*2,Math.min(y,5)*2),16);
                        boolean lit=x>0 && x<6 && (mask&(32>>x))!=0;
                        c=rgb[lit?colors[y]:0];
                        if(p==1 && y==4 && lit)c=0xc41d22;
                        if(lights && y==2 && lit) c=switch(x){case 1->0x4fc3f7;case 3->0x7ce05c;case 5->0xffffff;default->0x922525;};
                        if(lights && y==3 && x==5 && lit)c=0xffd54a;
                    }
                    image.setRGB(7*i+x,p*8+y,0xff000000|c);
                }
            }
            chars.add("\""+row.toString().replace("\0","\\u0000")+"\"");
        }
        Path root=Path.of("assets/kiru");
        Files.createDirectories(root.resolve("textures/font"));
        ImageIO.write(image,"png",root.resolve("textures/font/badges.png").toFile());
        Files.writeString(root.resolve("font/badges.json"),"{\"providers\":[{\"type\":\"space\",\"advances\":{\"\\ueffe\":-2,\"\\ueffd\":-1}},{\"type\":\"bitmap\",\"file\":\"kiru:font/badges.png\",\"height\":8,\"ascent\":7,\"chars\":"+chars+"}]}");
    }
}
