import static java.lang.Math.*;
import java.util.SplittableRandom;

class InterfaceArt extends Mine {
    static final int SKY=c(0x71eaff),AZURE=c(0x439cfc),VIOLET=c(0x9162ee),EDGE=c(0x596f99),PANEL=c(0x1b2239);
    static void slot(Pixels b,int x,int y,int size,boolean accent){
        b.bevel(x,y,size,size,2,c(accent?0x4d83a6:0x435174));
        b.bevel(x+1,y+1,size-2,size-2,1,c(0x0b1021));
        b.rect(x+2,y+2,size-4,size-4,c(0x141b31));
        b.rect(x+2,y+size-5,size-4,3,c(0x192139));
        b.rect(x+2,y+size-2,size-4,1,c(0x202c47));
        if(accent)b.rect(x+4,y+size-1,size-8,1,c(0x52bbdb));
    }
    static void grid(Pixels b,int x,int y,int across,int rows,boolean accent){
        for(int j=0;j<rows;j++)for(int i=0;i<across;i++)slot(b,x+18*i,y+18*j,18,accent);
    }
    static void ribbon(Pixels b,int x,int y,int width){
        b.bevel(x,y,width,12,2,c(0x8199b6));
        b.bevel(x,y,width,11,2,c(0xc0d8e8));
        b.rect(x+2,y,width-4,1,c(0xe4f8ff));
        for(int k=0;k<3;k++){
            int u=x+width-7-k*4;
            b.line(u,y+2,u-3,y+8,c(0x7294b9));b.line(u+1,y+2,u-2,y+8,c(0x99b3ce));
        }
    }
    static void arrow(Pixels b,int x,int y){
        b.rect(x,y+5,16,3,EDGE);b.poly(EDGE,x+14,y,x+21,y+6,x+14,y+12);
        b.line(x,y+5,x+15,y+5,SKY);b.line(x+14,y,x+20,y+6,SKY);
    }
    static void panel(Pixels b,int w,int h){
        b.bevel(0,0,w,h,4,INK);b.bevel(1,1,w-2,h-2,4,EDGE);
        b.bevel(2,2,w-4,h-4,3,c(0x161b30));
        for(int y=3;y<h-3;y++)for(int x=3;x<w-3;x++){
            int n=mix(0x24314c,0x151b32,y/(double)h);
            double f=pow(max(0,1.0-hypot(w*.82-x,y-17)/69.),2.);
            b.dot(x,y,mix(n,0x4c3e75,f));
        }
        b.line(6,1,w-7,1,c(0x89b4da));
        b.line(6,h-2,w-7,h-2,c(0x353a61));
        for(int x:new int[]{3,w-4})for(int y:new int[]{3,h-4})b.dot(x,y,SKY);
    }
    static Pixels container(String id){
        var b=new Pixels(256,256);
        int height=switch(id){case "generic_54"->222;case "hopper"->133;case "beacon"->219;default->166;};
        int width=id.equals("beacon")?230:176;
        panel(b,width,height);
        if(id.equals("beacon")){
            b.bevel(7,7,216,94,4,c(0x0d1225));b.rect(115,9,1,89,EDGE);
            grid(b,135,109,1,1,true);grid(b,35,136,9,3,false);grid(b,35,194,9,1,true);
            for(int i=0;i<4;i++){b.line(20+i*22,124,23+i*22,109,EDGE);}
            return b;
        }
        int inv=height-83;
        grid(b,7,inv,9,3,false);grid(b,7,inv+58,9,1,true);
        if(!id.equals("inventory"))ribbon(b,5,inv-12,id.equals("brewing_stand")?71:97);
        if(!id.equals("inventory")&&!id.equals("grindstone")&&!id.equals("cartography_table")&&!id.equals("stonecutter")){
            int l=id.equals("anvil")||id.equals("smithing")?55:5;
            ribbon(b,l,4,171-l);
        }
        switch(id){
            case "generic_54" -> grid(b,7,17,9,6,false);
            case "shulker_box" -> grid(b,7,17,9,3,false);
            case "inventory" -> {
                b.bevel(24,7,54,72,3,c(0x414d71));
                b.rect(25,8,50,70,c(0x090f22));
                var rng=new SplittableRandom(85);
                for(int n=0;n<48;n++)b.dot(rng.nextInt(26,74),rng.nextInt(9,76),n%3==0?c(0x576a99):c(0x2d3962));
                b.glow(49,62,38,VIOLET,.3);b.oval(50,72,20,3,c(0x414978));b.oval(50,71,18,2,c(0x172339));
                grid(b,7,7,1,4,false);grid(b,76,61,1,1,true);grid(b,97,17,2,2,false);
                ribbon(b,94,4,77);grid(b,153,27,1,1,true);
                b.path(SKY,139,32,144,36,139,40);b.path(VIOLET,143,32,148,36,143,40);
                b.path(EDGE,100,66,114,66,119,71,141,71,146,66,165,66);
                b.jewel(130,70,4,5,TIER[10]);
            }
            case "crafting_table" -> {grid(b,29,16,3,3,false);arrow(b,90,35);slot(b,119,30,26,true);}
            case "anvil","smithing" -> {
                b.poly(EDGE,13,9,32,7,42,13,34,19,32,26,17,26,22,18);
                b.path(SKY,13,9,32,7,42,13);b.jewel(27,14,4,5,TIER[11]);
                if(id.equals("anvil")){
                    grid(b,26,46,1,1,false);grid(b,75,46,1,1,false);
                    b.rect(53,54,13,3,SKY);b.rect(58,49,3,13,SKY);
                }else grid(b,7,46,3,1,false);
                grid(b,133,46,1,1,true);arrow(b,id.equals("anvil")?102:68,49);
            }
            case "dispenser","crafter" -> {
                grid(b,id.equals("dispenser")?61:25,16,3,3,false);
                if(id.equals("crafter"))slot(b,129,30,26,true);
            }
            case "hopper" -> grid(b,43,19,5,1,false);
            case "furnace","blast_furnace","smoker" -> {
                grid(b,55,16,1,1,false);grid(b,55,52,1,1,false);slot(b,111,30,26,true);arrow(b,80,36);
                b.poly(EDGE,58,47,60,40,63,44,65,35,70,45,68,49,61,49);
            }
            case "brewing_stand" -> {
                grid(b,16,16,1,1,false);grid(b,78,16,1,1,false);
                grid(b,55,50,1,1,false);grid(b,78,57,1,1,false);grid(b,101,50,1,1,false);
                b.path(EDGE,64,49,64,41,110,41,110,49);b.rect(86,34,2,23,SKY);b.rect(60,44,19,4,INK);
                b.path(EDGE,34,25,46,25,46,45,59,45);
            }
            case "grindstone" -> {grid(b,48,18,1,1,false);grid(b,48,39,1,1,false);arrow(b,95,34);grid(b,128,33,1,1,true);}
            case "stonecutter" -> {grid(b,19,32,1,1,false);b.bevel(52,14,80,56,2,INK);slot(b,138,28,26,true);}
            case "cartography_table" -> {
                grid(b,14,14,1,1,false);grid(b,14,51,1,1,false);
                b.line(17,42,29,42,SKY);b.line(23,36,23,48,SKY);
                arrow(b,38,35);slot(b,140,34,26,true);
            }
            default -> throw new IllegalArgumentException(id);
        }
        return b;
    }
    static Pixels hotbar(String name){
        boolean main=name.equals("hotbar"),selected=name.equals("hotbar_selection");
        int w=main?364:selected?48:58,h=main?44:selected?46:48;
        var b=new Pixels(w,h);
        if(selected){
            b.bevel(0,0,w,h,6,INK);b.bevel(1,1,w-2,h-2,6,SKY);
            b.bevel(3,3,w-6,h-6,5,AZURE);b.bevel(4,4,w-8,h-8,4,INK);
            b.bevel(5,5,w-10,h-10,3,a(0x38d8ff,30));
            for(int x:new int[]{6,w-13})b.rect(x,1,7,2,WHITE);
            b.poly(SKY,17,42,30,42,24,38);b.rect(22,41,4,2,WHITE);
            b.dot(0,0,0);b.dot(w-1,0,0);
        }else{
            int x=main?0:name.endsWith("left")?1:13,l=main?w:44;
            b.bevel(x,0,l,h,6,c(0x0a0e20));b.bevel(x+1,1,l-2,h-2,6,c(0x7183b0));
            b.bevel(x+2,2,l-4,h-4,5,a(0x12182d,238));
            for(int i=0;i<(main?9:1);i++){
                int u=x+3+i*40;
                b.bevel(u,3,38,h-6,3,a(0x1a243a,228));
                b.rect(u+3,h-5,32,1,c(0x36466a));
                b.line(u+4,3,u+33,3,c(0x3e4b6c));
                if(i>0)b.dot(u-2,h/2,c(0x7d91b5));
            }
            if(!main)b.jewel(x==1?50:6,24,4,7,TIER[10]);
        }
        return b;
    }
    static Pixels heart(String id){
        var b=new Pixels(18,18);
        boolean empty=id.contains("container"),half=id.contains("half"),flash=id.contains("blinking");
        Palette p=id.startsWith("absorbing")?GOLD:id.startsWith("poisoned")?TIER[0]:id.startsWith("frozen")?TIER[11]:
            id.startsWith("withered")?P("",0x19142f,0x403564,0x625080,0xb092e3):
            id.startsWith("vehicle")?IRON:P("",0x6a123c,0xc01a4b,0xff3a59,0xff9a98);
        int[] left={18,2,1,0,0,0,0,0,1,2,3,4,5,6,7,8,18,18};
        for(int y=1;y<=15;y++)for(int x=left[y];x<18-left[y];x++){
            if(y==1&&x>=6&&x<12||y==2&&x>=7&&x<11||y==3&&x>=8&&x<10)continue;
            boolean inner=x>=left[y]+2&&x<16-left[y]&&y>2&&!(y<=5&&abs(x-8.5)<6.5-y);
            int k=inner?(y<7?p.bright:y<11?p.mid:p.deep):INK;
            if(empty)k=inner?c(0x38344e):flash?WHITE:INK;
            else if(!inner)continue;
            if(half&&x>8)continue;
            if(!empty&&x>=10&&y<6)k=p.light;
            if(!empty&&x+y<11)k=p.light;
            if(!empty&&flash)k=mix(k,WHITE,.6);
            b.dot(x,y,k);
        }
        if(!empty){
            b.rect(4,4,2,2,WHITE);b.rect(3,6,2,1,p.light);
            if(id.contains("hardcore")){
                b.path(INK,4,7,7,8,7,9,5,9,4,7);
                if(!half)b.path(INK,13,7,10,8,10,9,12,9,13,7);
            }
        }
        return b;
    }
    static Pixels status(String id){
        var b=new Pixels(18,18);boolean empty=id.contains("empty"),half=id.contains("half");
        if(id.startsWith("armor")){
            b.poly(INK,1,3,5,1,8,4,10,4,13,1,16,3,17,9,15,9,15,16,2,16,2,9,0,9);
            b.poly(empty?PANEL:STEEL.mid,2,4,5,3,8,6,10,6,13,3,15,4,15,7,13,7,13,14,4,14,4,7,2,7);
            if(!empty){b.path(STEEL.light,3,5,5,4,8,7,10,7,13,4,14,5);b.poly(STEEL.bright,4,7,8,9,8,14,4,12);}
        }else if(id.startsWith("food")){
            Palette p=id.contains("hunger")?EMERALD:COPPER;
            b.line(2,14,9,8,INK);b.oval(3,14,3,3,INK);b.oval(3,14,1.7,1.7,empty?EDGE:QUARTZ.bright);
            b.oval(10,7,7,7,INK);b.oval(8,10,5,4,INK);
            b.oval(10,7,5.5,5.5,empty?PANEL:p.mid);b.oval(8,9,4,3.8,empty?PANEL:p.mid);
            if(!empty){b.oval(9,6,4,3,p.bright);b.line(7,5,10,4,p.light);}
        }else{
            b.oval(8.5,8.5,7,7,INK);b.oval(8.5,8.5,6,6,empty?EDGE:SKY);
            b.oval(8.5,8.5,4.7,4.7,a(0x2c74be,146));b.rect(5,5,3,2,WHITE);
            if(id.endsWith("bursting"))b.rect(9,1,8,9,0);
        }
        if(half)b.rect(9,0,9,18,0);return b;
    }
    static Pixels bar(String id){
        var b=new Pixels(364,10);boolean xp=id.startsWith("experience");
        if(id.endsWith("background")){
            b.bevel(0,0,364,10,3,INK);b.bevel(1,1,362,8,2,EDGE);b.bevel(2,2,360,6,1,c(0x15192c));
        }else{
            for(int x=2;x<362;x++){
                int col=xp?mix(0x3e96f8,0x2afac9,x/362.):id.contains("yellow")?GOLD.bright:VIOLET;
                b.rect(x,2,1,6,col);b.dot(x,2,mix(col,WHITE,.64));b.dot(x,7,mix(col,INK,.48));
            }
        }
        for(int x=38;x<360;x+=36)b.rect(x,2,2,6,a(0x0b0e1e,211));
        return b;
    }
}
