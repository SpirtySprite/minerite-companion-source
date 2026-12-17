import java.util.SplittableRandom;
import static java.lang.Math.*;

/** All inventory art has a transparent surround and a dark, one-pixel silhouette. */
class Loot extends Crystals {
    static Pixels ingot(Palette p,int index){
        var b=new Loot();
        // Stamped ingot. The corners and long bevels catch different reflections.
        b.poly(p.deep,2,17,6,12,22,6,27,9,29,16,27,19,10,26,2,22);
        b.poly(p.bright,2,18,6,12,11,16,10,25,2,21);
        b.poly(p.mid,12,17,26,11,29,16,27,18,10,25);
        b.poly(p.bright,12,17,26,11,27,13,11,20);
        b.poly(p.deep,16,21,24,14,24,19);
        b.poly(p.light,5,12,21,6,26,9,11,16);
        b.poly(p.bright,10,14,20,7,24,9,14,14);
        b.path(p.ice,5,12,11,16,25,10);
        b.line(10,24,12,17,p.light);b.line(2,20,9,24,p.mid);
        b.line(5,12,20,6,p.ice);b.line(25,11,27,17,p.bright);
        b.line(11,24,26,18,p.bright);b.line(14,22,19,20,p.light);
        if(index>=0){
            int d=index%5;
            if(index>=5)for(int j:new int[]{8,19}){
                int y=j==8?12:8;
                b.path(INK,j,y,j+5,y+3,j+4,y+9);
                b.path(index>=10?GOLD.light:p.deep,j+1,y,j+6,y+3,j+5,y+8);
            }
            b.jewel(16,11,3,2,p); b.dot(16,11,p.ice);
            if(index>=10){b.line(15,17,19,15,p.deep);b.dot(17,16,p.ice);}
            if(d%2==1)b.sparkle(24,7,1,p.light);
        }
        return b.outline(INK);
    }
    static Pixels fragment(Palette p,int i){
        var b=new Loot();
        switch((i<0?-i:i)%5){
            case 0 -> {cut(b,p,7,26,21,4,10,10,26,26,12,6);shard(b,p,6,11,3);}
            case 1 -> {cut(b,p,6,25,13,9,7,12,27,24,5,10);shard(b,p,22,23,3);}
            case 2 -> {b.prism(8,27,23,4,6,p);b.jewel(10,21,5,4,p);shard(b,p,24,17,3);}
            case 3 -> cut(b,p,5,23,13,8,7,8,26,23,5,9,14,26,27,16,7);
            case 4 -> {cut(b,p,6,26,23,4,10,6,18,9,9,4);b.jewel(22,21,3,3,p);}
        }
        if(i>=10)b.sparkle(22,7,1,p.ice);
        if(i>=15)b.dot(4,17,p.light);
        return b.outline(INK);
    }
    static Pixels chunk(Palette p,boolean cut){
        var b=new Loot();
        if(cut){
            b.jewel(16,15,p==EMERALD?8:11,12,p);
            if(p==DIAMOND){
                b.poly(p.light,5,11,9,5,22,5,27,11);
                b.poly(p.bright,10,6,16,11,21,6);
                b.path(p.ice,6,11,26,11);b.path(p.ice,9,5,21,5,26,10);
            }
            b.sparkle(9,8,1,p.light);
        }else{
            b.jewel(10,18,7,7,p);b.jewel(20,12,7,7,p);b.jewel(19,20,8,6,p);
            b.jewel(10,10,4,5,p);
            if(p==COPPER){b.rect(7,15,3,2,TIER[14].mid);b.line(21,19,25,17,TIER[14].bright);}
        }
        return b.outline(INK);
    }
    static Pixels dust(Palette p){
        var b=new Loot();var random=new SplittableRandom(1999+p.id.hashCode());
        b.poly(p.deep,2,22,12,14,16,9,28,21,24,24,9,25);
        b.poly(p.mid,3,22,16,9,22,16,12,22);
        b.poly(p.bright,7,20,15,10,17,14);
        for(int i=0;i<42;i++){
            int y=random.nextInt(7,25),x=15+random.nextInt(-y/2,y/2);
            int k=random.nextInt(5);
            b.rect(x,y,1+i%3,1+i%2,k<2?p.light:k==2?p.bright:k==3?p.mid:p.deep);
        }
        for(int i=0;i<3;i++)b.sparkle(6+i*9,i==1?4:9,1,p.light);
        b.dot(6,27,p.light);b.rect(23,26,3,2,p.bright);return b.outline(INK);
    }
    static Pixels pick(Palette p){
        var b=new Loot();
        b.poly(c(0x482536),2,27,20,8,23,12,5,29);
        b.line(3,27,21,9,c(0xf6b773));b.line(4,27,22,9,c(0x935149));
        for(int i=0;i<4;i++)b.line(5+i*2,24-i*2,7+i*2,26-i*2,i==0?GOLD.light:GOLD.deep);
        b.poly(p.deep,5,5,13,3,20,5,26,10,28,18,27,25,23,16,16,9);
        b.poly(p.mid,5,5,13,3,21,5,26,10,28,21,23,13,15,7);
        b.path(p.light,5,5,12,3,19,5,25,10,27,15);
        b.path(p.bright,7,5,14,4,23,9,27,20);
        b.line(22,5,25,2,GOLD.light);b.line(23,6,26,3,GOLD.bright);
        b.path(GOLD.mid,15,10,19,14,21,12);
        b.jewel(20,9,4,4,p);b.dot(18,7,WHITE);return b.outline(INK);
    }
    static Pixels scroll(Palette p){
        var b=new Loot();
        b.poly(c(0x875043),6,4,26,4,24,21,22,27,3,27,7,21);
        b.poly(c(0xfcd297),7,5,24,5,22,24,5,24);
        b.poly(c(0xffedb5),9,7,22,7,20,19,8,19);
        for(int y:new int[]{3,21}){
            int dx=y==3?0:-3;
            b.bevel(5+dx,y,24,7,2,c(0x814531));b.bevel(5+dx,y,23,5,2,c(0xf8b968));
            b.rect(7+dx,y+1,19,1,c(0xfff0bd));b.oval(25+dx,y+3,2,2,c(0xb16737));
            b.dot(25+dx,y+3,INK);
        }
        b.line(10,11,18,11,c(0xa56640));b.line(10,13,15,13,c(0xa56640));
        b.rect(6,16,18,3,p.mid);b.rect(6,16,18,1,p.light);
        b.poly(p.deep,16,18,23,17,25,28,20,24,16,28);
        b.jewel(20,17,6,6,GOLD);b.jewel(20,17,4,4,p);
        return b.outline(INK);
    }
    static Pixels radar(Palette p){
        var b=new Loot();
        b.bevel(5,4,22,24,4,STEEL.deep);b.bevel(6,5,20,22,4,STEEL.bright);
        b.oval(16,15,13,13,STEEL.mid);b.oval(16,15,12,12,GOLD.bright);
        b.oval(16,15,11,11,p.shadow);b.oval(16,15,8,8,p.mid);b.oval(16,15,7,7,p.shadow);
        b.rect(16,5,1,21,p.deep);b.rect(6,15,21,1,p.deep);
        b.poly(p.mid,16,15,20,6,25,11);b.line(16,15,21,6,p.ice);
        b.jewel(16,15,2,2,p);b.rect(9,11,2,2,p.light);b.rect(19,20,2,2,p.bright);
        b.sparkle(8,6,1,GOLD.light);return b.outline(INK);
    }
    static Pixels candy(Palette p,int k){
        var b=new Loot();
        b.poly(p.mid,3,9,11,16,6,26,3,24,4,21,2,20);
        b.poly(p.bright,3,9,12,16,3,18);
        b.poly(p.mid,19,14,24,5,28,7,27,10,29,14,28,18);
        b.poly(p.light,19,14,25,8,28,12);
        b.jewel(15,15,8,8,p);b.path(p.ice,9,11,13,13,16,17,21,17);
        b.path(p.light,9,16,11,16,14,20,18,21);
        if(k>4)b.sparkle(20,8,1,WHITE);
        return b.outline(INK);
    }
    static Pixels egg(Palette p){
        var b=new Loot();
        b.oval(16,18,10,10,p.deep);b.oval(16,15,9,12,p.mid);b.oval(15,14,8,10,p.bright);
        b.oval(14,11,5,6,p.light);b.oval(12,9,2,3,p.ice);
        b.path(p.shadow,7,19,12,22,16,19,20,22,25,18);
        b.path(GOLD.light,7,18,12,21,16,18,20,21,25,17);
        b.jewel(16,17,4,5,p);b.sparkle(10,7,1,p.ice);return b.outline(INK);
    }
    static Pixels extra(String id){
        var b=new Loot();
        switch(id){
            case "gland" -> {
                b.jewel(16,18,8,10,IRON);b.bevel(6,8,20,7,3,NETHER.mid);b.rect(8,10,15,2,NETHER.light);
                b.line(15,9,20,4,NETHER.bright);b.poly(EMERALD.bright,19,6,10,3,13,7);
            }
            case "canne_sucre" -> {
                for(int i=0;i<35;i++){
                    double t=PI*(i-20)/15;
                    int x=i<20?6+i/2:21-ir(5*cos(t)),y=i<20?27-i:8-ir(5*sin(t));
                    b.oval(x,y,2.4,2.4,i%8<4?RED.mid:STEEL.bright);
                    b.oval(x-1,y,1.3,1.3,i%8<4?RED.bright:WHITE);
                }
            }
            case "fleche_droite" -> {
                b.poly(DIAMOND.mid,3,12,16,12,16,5,29,16,16,27,16,20,3,20);
                b.path(DIAMOND.light,3,12,16,12,16,5,29,16);b.rect(5,14,15,2,DIAMOND.bright);
            }
            case "soul" -> {
                cut(b,TIER[14],15,25,8,8,8,13,23,19,3,12,17,24,25,12,8);
                b.jewel(15,19,8,8,TIER[14]);b.oval(12,19,1.3,2,INK);b.oval(19,19,1.3,2,INK);
            }
            default -> throw new IllegalArgumentException(id);
        }
        return b.outline(INK);
    }
    static Pixels glint(Pixels p,int frame){
        var b=new Pixels(p.w,p.h);
        for(int y=0;y<p.h;y++)for(int x=0;x<p.w;x++){
            int color=p.at(x,y); if(color==0)continue;
            double v=max(0,1-abs(x+y*.58+4-frame*5)/5.);
            b.dot(x,y,mix(color,WHITE,v*.62*lum(color)/255.));
        }
        return b;
    }
}
