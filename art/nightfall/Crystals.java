import java.util.SplittableRandom;
import static java.lang.Math.*;

/** Different silhouettes are used for identification even at a distance. */
class Crystals extends Rock {
    Crystals(){super(32,32);}
    static String oreId(int i){return i>=5&&i<=9?"ancient_debris_"+TIER[i].id:TIER[i].id+"_ore";}
    static void cut(Pixels b,Palette p,int... args){
        for(int i=0;i<args.length;i+=5)b.prism(args[i],args[i+1],args[i+2],args[i+3],args[i+4]*.5,p);
    }
    static void fan(Pixels b,Palette p,int x,int y,int count,int radius,double width,double phase,double sy,double odd){
        for(int i=0;i<count;i++){
            double angle=phase+i*TAU/count,r=i%2==0?radius:radius*odd;
            b.prism(x,y,x+ir(cos(angle)*r),y+ir(sin(angle)*r*sy),width*(i%2==0?1:.73),p);
        }
    }
    static void orbit(Pixels b,Palette p,double cx,double cy,double r,double tilt,boolean near){
        double u=cos(tilt),v=sin(tilt);
        for(int i=0;i<=42;i++){
            double t=PI*i/42+(near?0:PI),x=cos(t)*r,y=sin(t)*r*.23;
            int a=ir(cx+u*x-v*y),d=ir(cy+v*x+u*y);
            b.dot(a,d+1,near?p.mid:p.deep);b.dot(a,d,near?(i>21?p.light:p.bright):p.bright);
        }
    }
    static void vortex(Pixels b,Palette p,int x,int y,int k,double r,double turn){
        for(int j=0;j<k;j++){
            for(int i=0;i<22;i++){
                double a=(i*.09+j*TAU/k)*turn,t=r*(1-i*.035);
                int u=x+ir(t*cos(a)),v=y+ir(t*sin(a));
                b.oval(u,v,1.1+i*.047,1.1+i*.047,p.deep);
                b.dot(u,v,p.bright);b.dot(u,v-1,i<11?p.light:p.mid);
            }
        }
    }
    static void shard(Pixels b,Palette p,int x,int y,int r){
        b.poly(p.deep,x,y-r,x+r-1,y,x,y+r,x-r+1,y);
        b.poly(p.bright,x,y-r,x-r+1,y,x,y+1);
        b.line(x,y-r,x+1,y-1,p.light);
        b.dot(x,y-r,WHITE);
    }
    static void shapes(Pixels b,int i,Palette p,boolean top){
        switch(i){
            case 0 -> { // Malachite needles
                cut(b,p,12,25,4,15,6,12,25,8,7,7,15,24,26,10,7,15,25,17,4,8,17,26,25,19,6);
                shard(b,p,5,24,2);shard(b,p,24,5,2);
            }
            case 1 -> { // Three floating aquamarines
                cut(b,p,5,25,9,13,7,20,26,27,14,7,11,22,18,3,11);
                shard(b,p,5,8,3);shard(b,p,16,26,2);
            }
            case 2 -> {
                cut(b,p,17,20,4,22,6,18,22,7,8,8,16,22,27,7,7,14,21,16,3,8,12,24,26,17,7);
                b.jewel(14,22,5,5,p);shard(b,p,24,26,2);
            }
            case 3 -> { // Fire opal
                cut(b,p,15,26,4,13,8,14,25,14,6,7,15,27,27,10,7,12,26,20,3,8,15,26,9,14,6);
                b.prism(15,26,20,14,3,GOLD);
            }
            case 4 -> {
                fan(b,p,15,15,8,12,2.4,-PI*.5,1,1.18);
                b.jewel(15,15,6,6,p);
            }
            case 5 -> { // Solar crown
                cut(b,p,10,20,4,8,7,21,20,27,8,7,14,21,15,3,9);
                b.poly(p.deep,6,17,23,17,22,23,10,23);b.line(7,17,23,17,p.light);
                b.rect(9,20,14,2,p.bright);b.jewel(15,18,4,5,p);shard(b,p,15,26,2);
            }
            case 6 -> {
                fan(b,p,15,16,7,13,3.8,.6,1,.94);
                b.oval(15,16,7.2,7.1,p.shadow);
                b.jewel(15,16,5,6,p);b.dot(14,14,WHITE);
            }
            case 7 -> { // Sunstone layered rhombi
                for(int r:new int[]{12,9}) {
                    b.path(p.deep,15,4,15+r,16,15,28,15-r,16,15,4);
                    b.path(p.bright,15-r,16,15,3,15+r,16);
                    b.path(p.light,15-r,16,15,3);
                }
                b.jewel(15,16,6,8,p);b.sparkle(5,7,1,p.light);
            }
            case 8 -> {
                cut(b,p,14,22,3,12,6,16,22,28,12,6,15,22,7,6,7,16,22,24,6,7,15,22,16,3,9,
                    16,20,4,21,6,16,20,27,21,6);
                b.jewel(16,19,5,5,p);shard(b,p,16,26,3);
            }
            case 9 -> {
                fan(b,RED,16,16,8,11,2.5,PI*.13,1,.92);
                fan(b,p,16,16,4,13,4,0,1,1);
                b.jewel(16,16,6,6,p);
                b.sparkle(16,15,2,p.light);
            }
            case 10 -> { // Astral nova
                fan(b,p,15,16,8,13,3.3,-1.29,1,.62);
                b.jewel(15,16,4,5,p);b.sparkle(5,6,1,p.light);b.sparkle(25,23,1,p.light);
            }
            case 11 -> {
                fan(b,p,16,16,6,13,2.5,-PI*.5,1,1);
                fan(b,p,16,16,6,8,1.8,0,1,1);
                b.jewel(16,16,5,5,p);
            }
            case 12 -> {
                cut(b,p,12,17,3,8,6,13,20,3,15,5,13,23,6,21,4,
                    19,17,28,8,6,18,20,28,15,5,18,23,25,21,4);
                b.oval(16,15,6,9,p.shadow);b.prism(16,27,16,3,5,p);
                b.sparkle(16,11,2,p.ice);
            }
            case 13 -> {
                fan(b,p,15,16,5,13,4.4,-PI/2,1,1);fan(b,p,15,16,5,9,3,-PI*.3,1,1);
                b.jewel(15,16,4,4,GOLD);
            }
            case 14 -> {
                vortex(b,p,15,16,3,13,1);
                fan(b,p,15,16,3,10,3,-1.8,1,1);
                b.jewel(15,16,5,5,p);
            }
            case 15 -> {
                cut(b,p,5,26,18,4,8,13,28,26,7,7,6,19,24,12,6);
                b.sparkle(6,7,1,p.light);b.sparkle(25,24,1,p.bright);
            }
            case 16 -> {
                fan(b,p,16,16,10,13,2.8,-1.22,1,.7);
                b.jewel(16,16,7,6,p);b.sparkle(13,13,1,p.ice);
            }
            case 17 -> {
                orbit(b,p,15.5,16,14,-.38,false);
                fan(b,p,16,16,4,8,3.3,-.03,1.65,1);
                b.jewel(16,16,6,7,p);orbit(b,p,15.5,16,14,-.38,true);
                b.sparkle(6,7,1,p.light);b.sparkle(23,25,1,p.light);
            }
            case 18 -> { // Spectral crescent
                for(int k=0;k<8;k++){
                    double a=.89+k*.57;
                    b.prism(14+ir(cos(a)*5),16+ir(sin(a)*5),15+ir(12*cos(a-.4)),16+ir(13*sin(a-.4)),3.3,p);
                }
                b.prism(19,22,21,9,3.5,TIER[11]); b.sparkle(26,7,1,p.light);
            }
            case 19 -> {
                vortex(b,p,15,16,3,13,-1);
                b.oval(15,16,9,9,p.mid);b.oval(15,16,8,8,p.light);b.oval(15,16,7,7,p.bright);
                b.oval(15,16,6.6,6.6,c(0x04031a));
                orbit(b,p,15.5,16,14,-.32,true);b.sparkle(8,11,1,p.light);
                b.dot(17,12,p.bright);b.dot(14,10,p.light);
            }
        }
        if(i>=5&&i<=9&&top){
            b.oval(16,16,12,12,p.shadow);b.oval(16,16,11,11,p.deep);
            b.oval(16,16,10,10,p.bright);b.oval(16,16,9,9,p.shadow);
            fan(b,p,16,16,4+i-5,10,3,-PI*.5,1,1);b.jewel(16,16,4,4,p);
        }
    }
    static void common(Pixels b,Palette p){
        switch(p.id){
            case "coal" -> {
                b.jewel(9,10,6,5,p);b.jewel(20,18,7,6,p);b.jewel(10,24,4,3,p);b.jewel(23,6,3,3,p);
            }
            case "iron" -> {
                cut(b,p,4,15,13,5,6,12,22,23,7,10,18,26,28,17,7,4,26,8,20,4);
                b.line(12,18,18,10,p.ice);b.line(20,23,25,18,p.light);
            }
            case "copper" -> {
                cut(b,TIER[14],5,23,10,10,6,19,19,25,6,7,18,26,26,20,5);
                b.jewel(11,10,5,5,p);b.jewel(18,19,6,5,p);b.jewel(7,23,4,3,p);
            }
            case "gold" -> {
                b.jewel(9,11,5,4,p);b.jewel(22,8,4,3,p);b.jewel(19,20,7,6,p);
                b.jewel(6,24,3,2,p);b.sparkle(15,16,1,p.light);
            }
            case "redstone" -> {
                b.path(p.mid,5,26,7,18,15,11,25,8,28,3);b.path(p.bright,3,6,11,8,15,16,23,20,25,27);
                cut(b,p,7,16,13,7,5,12,24,20,11,8,19,18,27,16,4);
                b.jewel(23,7,3,3,p);b.jewel(7,23,3,3,p);
            }
            case "lapis" -> {
                b.jewel(10,13,6,6,p);b.jewel(22,9,4,4,p);b.jewel(19,21,7,5,p);b.jewel(6,24,3,3,p);
                b.rect(14,9,2,1,GOLD.bright);b.rect(22,22,2,1,GOLD.bright);b.dot(16,17,GOLD.light);
            }
            case "emerald" -> {
                cut(b,p,11,25,16,4,10,6,16,8,9,4,20,23,25,13,5);
                b.path(p.light,9,20,13,10,19,8);shard(b,p,7,24,3);
            }
            case "diamond" -> {
                b.jewel(15,15,8,9,p);shard(b,p,25,6,3);shard(b,p,5,23,4);
                shard(b,p,24,24,3);b.sparkle(10,9,1,p.light);
            }
            case "quartz" -> cut(b,p,6,26,13,7,6,12,22,20,4,8,16,26,27,11,7,5,14,6,7,4);
            case "netherite" -> {
                for(int k=0;k<3;k++){
                    int y=6+k*8;
                    b.poly(p.shadow,2,y,9,y-3,26,y-3,29,y+2,19,y+5,4,y+4);
                    b.path(p.bright,3,y,9,y-3,25,y-3,28,y+1);
                    b.path(p.mid,5,y+2,20,y+3,28,y+1);
                    b.line(5+k,y,22-k*2,y-2,p.light);
                }
                b.jewel(16,16,6,5,p);
            }
        }
    }
    static Pixels vein(Pixels ground,Pixels face,Palette p,int seed,int frame,int type){
        Pixels b=new Pixels(32,32);b.paste(ground,0,0);
        SplittableRandom r=new SplittableRandom(seed*1234567L+99);
        // Broken rock around the deposit, with thin backlit fissures and cast shadows.
        for(int i=0;i<8;i++){
            int x=16,y=16;
            double angle=TAU*(i+r.nextDouble())/8;
            for(int j=0;j<4;j++){
                int u=clamp(x+ir(4*cos(angle))+r.nextInt(-2,3),1,30);
                int v=clamp(y+ir(4*sin(angle))+r.nextInt(-2,3),1,30);
                b.line(x,y+1,u,v+1,mix(ground.at(x,y),p.mid,.25));
                b.line(x,y,u,v,j==2&&i%2==0?p.deep:mix(ground.at(u,v),INK,.7));x=u;y=v;
            }
        }
        double t=frame<0?0:frame/12.0, pulse=frame<0?0:.16*sin(TAU*t);
        Pixels rim=face.outline(p==COAL?c(0x7d8293):mix(INK,p.shadow,.35));
        for(int y=0;y<32;y++)for(int x=0;x<32;x++){
            int col=face.at(x,y),aura=0;
            for(int v=-4;v<=4;v++)for(int u=-4;u<=4;u++)
                if(face.at(x+u,y+v)!=0)aura+=max(0,8-abs(v)-abs(u));
            if(col==0){
                b.tint(x,y,p.mid,min(.46,aura*.0035)*(.9+pulse)*min(1.0,min(min(x,31-x),min(y,31-y))*.34));
                if(rim.at(x-1,y-2)!=0)b.tint(x,y,INK,.78);
                if(rim.at(x,y)!=0)b.dot(x,y,rim.at(x,y));
            }else if(frame<0)b.dot(x,y,col);
            else{
                // Short specular sweep over the facets, resting between sweeps.
                double s=abs((x+.54*y+10)/68.-t);
                double l=max(0,1-s*14);
                double value=lum(col)/255.;
                int lit=pulse>0?mix(col,p.light,pulse*.57*value):mix(col,p.deep,-pulse*.63*value);
                b.dot(x,y,mix(lit,WHITE,l*l*min(.74,value*1.17)));
            }
        }
        for(int i=0;i<(type==1?28:10);i++){
            int x=r.nextInt(2,30),y=r.nextInt(2,30);
            if(rim.at(x,y)==0){
                b.dot(x,y,i%3==0?p.bright:p.mid);
                if(i%3==1)b.dot(x+1,y+1,p.deep);
            }
        }
        if(frame>=0){
            int tick=wrap(frame+seed,12);
            int x=tick<5?6:24,y=tick<5?8:23;
            if(tick==1||tick==8)b.sparkle(x,y,1,p.light);
            else if(tick<3||tick==7||tick==9)b.dot(x,y,p.ice);
        }
        return b;
    }
    static Pixels custom(int index,int frame,boolean top,boolean dust){
        Palette p=TIER[index];
        String family=index<5?"stone":index<10?"netherrack":index<16?"end_stone":"deepslate";
        Pixels tile=rock(family),g=new Crystals();
        if(index>=5&&index<10){
            for(int i=0;i<4;i++){
                int y=4+i*8;
                if(!top){
                    tile.path(p.shadow,0,y,8,y-2,21,y+2,31,y);
                    tile.path(mix(p.deep,p.mid,.6),0,y-1,8,y-3,21,y+1,31,y-1);
                    tile.line(1,y-1,4,y-2,p.bright);tile.line(28,y,30,y-1,p.mid);
                }
            }
        }
        if(!dust)shapes(g,index,p,top);
        else{
            var rng=new SplittableRandom(3999+index);
            for(int j=0;j<15;j++){
                double a=TAU*j/15.,r=j%3==0?7:12;
                int x=16+ir(cos(a)*r),y=16+ir(sin(a)*r);
                if(index==17){
                    x=16+ir(12*cos(a));
                    y=16+ir(6*sin(a)-6*cos(a));
                }else if(index==18){
                    x=5+9*(j%3)+rng.nextInt(0,4);
                    y=4+(j/3)*6-(j%3);
                }else if(index==19){
                    x=16+ir(12*cos(a));y=16+ir(12*sin(a));
                    g.oval(16,16,8,8,c(0x040418));g.dot(x+1,y+1,p.mid);
                }
                if(j%4==0)shard(g,p,x,y,3);
                else g.jewel(x,y,rng.nextInt(1,3),2,p);
            }
            if(index!=19)g.sparkle(16,16,2,p.light);
            else g.oval(16,16,6.6,6.6,c(0x030314));
        }
        return vein(tile,g,p,index,frame,dust?1:0);
    }
    static Pixels vanilla(String ground,Palette p,int frame,boolean top){
        var b=new Crystals();
        if(!top)common(b,p);
        else {
            for(int i=0;i<4;i++){
                b.bevel(2+i*3,2+i*3,28-i*6,28-i*6,4-i,p.mid);
                b.bevel(3+i*3,3+i*3,26-i*6,26-i*6,4-i,p.shadow);
                b.line(7+i*3,2+i*3,24-i*3,2+i*3,p.light);
            }
            b.jewel(16,16,6,6,p);
        }
        return vein(rock(ground),b,p,p.id.hashCode(),frame,0);
    }
    static Pixels relic(int type,int frame){
        var f=new Crystals();
        if(type==2){
            f.poly(COPPER.mid,5,21,3,11,9,13,9,5,15,9,24,3,23,11,29,12,22,18,26,21,15,22,13,26);
            f.poly(COPPER.bright,5,21,3,11,9,13,9,5,15,9,24,3,11,19);
            f.path(GOLD.light,3,27,17,13,23,5); f.path(GOLD.bright,7,13,11,19,21,19);
            f.path(GOLD.bright,12,8,16,14,24,13);f.path(IRON.light,20,5,24,3,23,10);
            return vein(rock("soul_soil"),f,IRON,67,-1,0);
        }
        var p=TIER[14]; int br=type==1?p.bright:p.mid;
        f.path(br,6,12,16,3,26,12,26,21,16,28,6,21,6,12);
        f.path(br,11,11,9,16,16,23,23,16,21,11);
        f.prism(16,19,16,9,3,p);
        if(type==1){
            f.path(p.light,1,7,9,10,12,9,18,17,17,21,27,30);
            f.path(p.bright,4,27,13,16,18,17,20,12,30,7);
            f.path(p.light,1,21,7,19,10,20,14,16);
        }
        return vein(rock("bedrock"),f,p,135,frame,0);
    }
}
