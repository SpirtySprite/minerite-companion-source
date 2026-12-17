import java.awt.image.BufferedImage;
import java.util.*;
import static java.lang.Math.*;

/** Native GUI pixel sizes and slot coordinates for the 26.2 client. */
class Classic extends Items16 {
    static final int BLACK=0xff0a0a0c,SHADOW=0xff19191b,MID=0xff3d3d40,LIGHT=0xff66666a,LIP=0xff99999e,WHITE=0xffefeff0;
    static final String[] WINDOWS="inventory generic_54 shulker_box crafting_table anvil furnace blast_furnace smoker dispenser hopper beacon brewing_stand crafter stonecutter grindstone cartography_table smithing".split(" ");
    static class Canvas extends BufferedImage{
        Canvas(int w,int h){super(w,h,TYPE_INT_ARGB);}
        void rect(int x,int y,int w,int h,int color){
            for(int j=y;j<y+h;j++)for(int i=x;i<x+w;i++)setRGB(i,j,color);
        }
        void rim(int x,int y,int w,int h,int hi,int lo){
            rect(x,y,w,1,hi);rect(x,y+1,1,h-1,hi);
            rect(x+1,y+h-1,w-1,1,lo);rect(x+w-1,y,1,h-1,lo);
        }
        void cut(int x,int y,int w,int h,int k){
            rect(x+1,y,w-2,h,k);rect(x,y+1,w,h-2,k);
        }
        void plate(int w,int h){
            cut(0,0,w,h,BLACK);cut(1,1,w-2,h-2,LIP);
            cut(3,3,w-4,h-4,SHADOW);cut(3,3,w-6,h-6,MID);
        }
        void slot(int x,int y,int size){
            rect(x,y,size,size,0xff29292c);
            rim(x,y,size,size,0xff101011,0xff757579);
        }
        void grid(int x,int y,int w,int h){
            for(int j=0;j<h;j++)for(int i=0;i<w;i++)slot(x+18*i,y+18*j,18);
        }
        void arrow(int x,int y){
            rect(x,y+5,16,5,0xff77777a);
            for(int i=0;i<8;i++)rect(x+14+i,y+i,1,15-i*2,0xff7c7c80);
        }
        void title(int x,int y,int w){
            rect(x,y,w,12,0xffa4a4a9);
            rim(x,y,w,12,0xffc7c7c9,0xff858589);
        }
    }
    static Canvas window(String id){
        var b=new Canvas(256,256);
        int height=switch(id){case "generic_54"->222;case "hopper"->133;case "beacon"->219;default->166;};
        int width=height==219?230:176;
        b.plate(width,height);
        if(id.equals("beacon")){
            b.slot(7,7,93);
            b.rect(7,7,216,94,0xff232325);b.rim(7,7,216,94,BLACK,LIGHT);b.rect(115,9,2,89,MID);
            b.grid(135,109,1,1);b.grid(35,136,9,3);b.grid(35,194,9,1);
            for(int x=20;x<90;x+=22)for(int j=0;j<15;j++)b.rect(x-j/5,109+j,1,1,LIGHT);
            return b;
        }
        int inventory=height-83;
        b.grid(7,inventory,9,3);b.grid(7,inventory+58,9,1);
        if(!id.equals("inventory"))b.title(6,inventory-12,id.equals("brewing_stand")?70:164);
        if(!Set.of("grindstone","cartography_table","stonecutter","inventory").contains(id)){
            int x=id.equals("anvil")||id.equals("smithing")?54:6;
            b.title(x,4,170-x);
        }
        switch(id){
            case "inventory" -> {
                b.grid(7,7,1,4);b.rect(25,7,51,72,0xff121214);b.rim(25,7,51,72,BLACK,LIGHT);
                b.grid(76,61,1,1);b.grid(97,17,2,2);b.title(96,4,74);b.slot(153,27,18);
                b.rect(135,34,12,3,LIP);for(int i=0;i<6;i++)b.rect(144+i,30+i,1,11-i*2,LIP);
            }
            case "generic_54" -> b.grid(7,17,9,6);
            case "shulker_box" -> b.grid(7,17,9,3);
            case "crafting_table" -> {b.grid(29,16,3,3);b.arrow(90,35);b.slot(119,30,26);}
            case "anvil","smithing" -> {
                for(int i=0;i<17;i++)b.rect(18+i,27-i,3,4,0xffa77d50);
                for(int i=0;i<14;i++)b.rect(25+i,6+i,5,6,id.equals("anvil")?0xffd0d0d4:0xff18191c);
                if(id.equals("anvil")){
                    b.slot(26,46,18);b.slot(75,46,18);
                    b.rect(53,54,13,3,LIP);b.rect(58,49,3,13,LIP);
                }else b.grid(7,46,3,1);
                b.slot(133,46,18);b.arrow(id.equals("anvil")?102:68,48);
            }
            case "dispenser","crafter" -> {
                b.grid(id.equals("dispenser")?61:25,16,3,3);
                if(id.equals("crafter"))b.slot(129,30,26);
            }
            case "hopper" -> b.grid(43,19,5,1);
            case "furnace","blast_furnace","smoker" -> {
                b.slot(55,16,18);b.slot(55,52,18);b.slot(111,30,26);b.arrow(80,35);
                for(int i=0;i<3;i++)for(int j=0;j<13;j++)b.rect(58+i*5+((j/3)%2),36+j,2,1,LIGHT);
            }
            case "brewing_stand" -> {
                b.slot(16,16,18);b.slot(78,16,18);b.slot(55,50,18);b.slot(78,57,18);b.slot(101,50,18);
                b.rect(64,40,47,2,LIP);b.rect(64,41,2,9,LIP);b.rect(109,41,2,9,LIP);
                b.rect(86,34,2,23,LIP);b.rect(60,44,19,4,SHADOW);
                b.rect(34,24,12,2,LIGHT);b.rect(44,25,2,21,LIGHT);b.rect(45,45,14,2,LIGHT);
            }
            case "grindstone" -> {
                b.slot(48,18,18);b.slot(48,39,18);b.arrow(95,34);b.slot(128,33,18);
                b.rect(32,26,6,42,LIGHT);b.rect(75,26,6,42,LIGHT);
            }
            case "stonecutter" -> {b.slot(19,32,18);b.rect(52,14,80,56,SHADOW);b.rim(52,14,80,56,BLACK,LIGHT);b.slot(138,28,26);}
            case "cartography_table" -> {
                b.slot(14,14,18);b.slot(14,51,18);
                b.rect(17,41,13,3,LIP);b.rect(22,36,3,13,LIP);
                b.arrow(38,35);b.slot(140,34,26);
            }
            default -> throw new IllegalArgumentException(id);
        }
        return b;
    }
    static Canvas hotbar(String name){
        if(name.equals("hotbar")){
            var b=new Canvas(182,22);
            b.rect(0,0,182,22,0xdd151517);b.rim(0,0,182,22,BLACK,BLACK);
            for(int i=0;i<9;i++){
                b.rim(1+i*20,1,20,20,0xff565659,0xff343437);
                b.rect(2+i*20,2,18,18,0xc71b1b1e);
            }
            return b;
        }
        if(name.equals("hotbar_selection")){
            var b=new Canvas(24,23);
            b.cut(0,0,24,23,BLACK);b.cut(1,1,22,21,0xffc8c8ca);
            b.rim(1,1,22,21,WHITE,0xffa7a7ac);b.rect(3,3,18,17,0);
            b.rim(2,2,20,19,0xff96969a,WHITE);
            return b;
        }
        var b=new Canvas(29,24);int x=name.endsWith("left")?0:5;
        b.cut(x,0,24,24,BLACK);b.rim(x+1,1,22,22,LIGHT,MID);
        b.rect(x+2,2,20,20,0xce1a1a1f);b.rect(x==0?24:0,9,5,6,SHADOW);
        return b;
    }
    static final String[] HEART={".00...00.","0330.0330","035303330","033333330","023333320",".0222220.","..02220..","...010...","....0...."},
        MEAT={"....0000.","...043430","...354330","..0333220","..022210.",".040000..","0500.....","040......",".0......."},
        ARMOR={".0.....0.","030...030","043000430","043343330","002333200","..04332..","..04332..","..02222..","..00000.."},
        BUBBLE={"..00000..",".0344430.","034522230","045222240","042222240","042222230","032222230",".0322330.","..00000.."};
    static Canvas badge(String id,boolean heart){
        boolean half=id.contains("half"),flash=id.contains("blinking"),empty=id.contains("empty")||id.contains("container");
        String[] glyph=heart?HEART:id.startsWith("armor")?ARMOR:id.startsWith("air")?BUBBLE:MEAT;
        int[] p=heart?pal("100809 760b10 bb0f18 ee2427 ff6769 ffffff"):
            glyph==ARMOR?SILVER:glyph==BUBBLE?SAMPLE[1]:pal("251815 713123 993919 bc5c28 dfa062 fce4c7");
        if(id.contains("hunger")||id.contains("poisoned"))p=pal("0c1206 344016 59751a 80a326 b3cf45 f0ffa4");
        if(id.contains("frozen"))p=RANKS[11].tones();
        if(id.contains("withered"))p=pal("090809 1e1d20 28262b 464348 686869 a4a1a5");
        if(id.contains("absorbing"))p=RAW[3].tones();
        if(id.contains("vehicle"))p=RAW[2].tones();
        var tile=new Canvas(9,9);
        for(int x=0;x<9;x++)for(int y=0;y<9;y++){
            int k=glyph[y].charAt(x)-'0';
            if(k<0)continue;
            int color=k==0?BLACK:p[k];
            if(empty||half&&x>=4)color=k==0?BLACK:0xff3c393c;
            if(id.contains("hardcore")&&k>0&&(x==2||x==6)&&y==4)color=BLACK;
            if(flash)color=shade(color,WHITE,.54);
            if(glyph==BUBBLE&&id.endsWith("bursting")&&x>3&&y<4)continue;
            if(glyph==BUBBLE&&k==2)color=0x66356581;
            tile.setRGB(x,y,color);
        }
        return tile;
    }
    static Canvas bar(String name){
        var b=new Canvas(182,5);
        var p=name.startsWith("experience")?pal("101010 24430c 44960e 78ce1d aff854 e0ff99"):
            name.startsWith("jump")?RAW[7].tones():RAW[3].tones();
        boolean bg=name.endsWith("background");
        b.rect(0,0,182,5,BLACK);
        for(int x=1;x<181;x++){
            b.setRGB(x,1,bg?0xff222226:p[4]);
            b.setRGB(x,2,bg?0xff343438:p[3]);
            b.setRGB(x,3,bg?0xff555559:p[2]);
            if(x%10==0)b.rect(x,1,1,3,bg?0xff19191a:p[1]);
        }
        return b;
    }
}
