import static java.lang.Math.*;
import java.util.SplittableRandom;

class Mine extends Loot {
    static Pixels compact(Palette p,boolean raw){
        Pixels b=new Mine();
        if(raw){
            b.rect(0,0,32,32,p.shadow);
            for(int y=0;y<40;y+=10)for(int x=0;x<40;x+=12){
                int dx=x+(y%20==0?4:-2),dy=y+(x%24==0?1:3);
                for(int v=-1;v<=1;v++)for(int u=-1;u<=1;u++)b.jewel(dx+32*v,dy+32*u,6,5,p);
            }
            return b;
        }
        for(int y=0;y<32;y++)for(int x=0;x<32;x++){
            double t=(x+y)/62.;
            int color=mix(p.mid,p.bright,(int)(t*8)*.11+.12);
            if(x+y<16||x+y>29&&x+y<35)color=mix(color,p.light,.24);
            b.dot(x,y,color);
        }
        b.frame(0,0,32,32,p.deep);b.path(p.light,1,29,1,1,30,1);
        b.path(p.mid,1,30,30,30,30,2);b.frame(4,4,24,24,p.mid);
        for(int i:new int[]{4,27})for(int j:new int[]{4,27})b.jewel(i,j,1,1,p);
        b.poly(p.deep,15,7,24,15,16,24,7,16);
        b.poly(p.bright,15,9,22,15,16,22,9,16);
        b.jewel(16,16,4,5,p);
        return b;
    }
    static Pixels tnt(String side){
        Pixels b=new Mine();b.rect(0,0,32,32,RED.shadow);
        if(side.equals("side")){
            for(int x=0;x<32;x+=8){
                b.rect(x+1,0,7,32,RED.deep);b.rect(x+2,0,4,32,RED.mid);
                b.rect(x+2,0,2,32,RED.bright);b.rect(x+2,2,1,6,RED.light);
            }
            b.rect(0,9,32,14,INK);b.rect(0,10,32,12,c(0x1c2035));
            for(int i=0;i<32;i+=4){b.line(i,10,i+1,9,GOLD.bright);b.line(i,22,i+1,21,GOLD.bright);}
            for(int x:new int[]{4,21}){b.rect(x,12,7,2,WHITE);b.rect(x+2,14,3,6,WHITE);}
            b.rect(12,12,2,8,WHITE);b.rect(17,12,2,8,WHITE);
            b.line(13,13,17,18,WHITE);b.line(13,12,18,18,WHITE);
        }else{
            for(int x=4;x<=28;x+=8)for(int y=4;y<=28;y+=8){
                b.bevel(x-4,y-4,8,8,2,RED.mid);b.oval(x-1,y-1,2.7,2.7,RED.bright);
                b.oval(x-1,y-1,1.5,1.5,RED.deep);b.rect(x-2,y-3,3,1,RED.light);
            }
            if(side.equals("top")){
                b.bevel(9,9,14,14,4,STEEL.deep);b.bevel(11,11,10,10,3,INK);
                b.path(STEEL.bright,15,16,16,12,21,9,23,5);b.sparkle(23,5,2,GOLD.bright);
            }
        }
        return b;
    }
    static Pixels portal(Palette p,int frame,boolean diagonal){
        var b=new Mine();
        for(int x=0;x<32;x++)for(int y=0;y<32;y++){
            double u=TAU*x/32.,v=TAU*y/32.,t=TAU*frame/16;
            double f=sin(u*2+v+t+.82*sin(v-u-t))+cos(v*2-u-t+sin(u+v+t))+sin((u+v)*3+t);
            if(diagonal)f+=cos(4*(u-v)+t);
            int k=ramp(.36+floor((f+1)*1.5)/10.,p.shadow,p.deep,p.mid,p.bright,p.light);
            if(hash(x,y,72)%87==0)k=mix(k,p.ice,.6+.35*sin(t+u));
            b.dot(x,y,k);
        }
        return b;
    }
    static Pixels crack(int stage){
        var b=new Mine();var r=new SplittableRandom(260);
        for(int k=0;k<8;k++){
            double a=TAU*(k+r.nextDouble())/8;int x=16,y=16;
            for(int i=0;i<6;i++){
                int dx=ir(3.6*cos(a))+r.nextInt(-2,3),dy=ir(3.6*sin(a))+r.nextInt(-2,3);
                if(i*2+(k%4)<=stage+2){
                    int val=78+8*i;
                    if(stage>5)b.line(x+1,y,x+dx+1,y+dy,c(0x9ca5c3));
                    b.line(x,y,x+dx,y+dy,rgb(val,val+4,val+16));
                    if(i>=2&&stage>=6)b.line(x,y,x+dy,y-dx,c(0x59607c));
                }
                x+=dx;y+=dy;
            }
        }
        return b;
    }
}
