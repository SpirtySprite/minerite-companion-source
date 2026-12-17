import static java.lang.Math.*;
import java.util.SplittableRandom;

class Cavern extends Crystals {
    // Layered basalt and an open vein, drawn in 128px for the pack picker.
    static Pixels cover(){
        Pixels p=new Pixels(128,128);var rng=new SplittableRandom(5600);
        for(int y=0;y<128;y++)for(int x=0;x<128;x++){
            double k=hypot((x-65)*.85,y-72)/87.;
            int color=ramp(floor(22*k)/22,0x1de1ff,0x1661ba,0x362981,0x160e43,0x080824);
            p.dot(x,y,color);
        }
        for(int i=0;i<200;i++){
            int x=rng.nextInt(128),y=rng.nextInt(100);
            if(i%14==0)p.sparkle(x,y,1,TIER[10].light);else p.dot(x,y,mix(0x302181,0xc0e2ff,rng.nextDouble()));
        }
        for(int pass=0;pass<3;pass++){
            int k=c(new int[]{0x331d79,0x1e1854,0x0b0c2b}[pass]);
            for(int side:new int[]{0,1}){
                for(int j=0;j<12;j++){
                    int x=rng.nextInt(4,55-pass*9);if(side==1)x=127-x;
                    int y=54+rng.nextInt(24)+pass*7-abs(x-64)/3;
                    int w=rng.nextInt(3,10);
                    p.poly(k,x-w,105,x-w,y+15,x,y,x+w,y+13,x+w,108);
                    if(j%2==0)p.line(x,y,x+(side==1?-w:w),y+13,mix(k,0x865bdb,.53));
                }
            }
        }
        for(int side:new int[]{0,1}){
            int dir=side==0?1:-1,k=side==0?0:127;
            for(int x=0;x<47;){
                int y=ir(38*pow((49-x)/50.,2))+rng.nextInt(2,13);
                int w=rng.nextInt(2,9),u=k+dir*x;
                p.rect(min(u,u+dir*w),0,w+1,y,c(0x080a24));
                p.poly(c(0x080a24),u,y-1,u+dir*w,y-1,u+dir*(w-1),y+rng.nextInt(3,14));
                p.line(u+dir*w,y-2,u+dir*w,y+2,c(0x6641b7));
                x+=w;
            }
        }
        p.glow(65,68,60,0x56faff,.86);
        var gems=new Pixels(128,128);
        cut(gems,TIER[10],60,96,23,51,13,72,93,105,47,19,64,100,100,78,11);
        cut(gems,TIER[14],51,95,42,37,16,71,93,92,34,13);
        gems.prism(57,100,70,12,17,DIAMOND);
        gems.prism(55,99,36,64,8,TIER[1]);
        gems.prism(64,101,83,60,9,TIER[11]);
        gems.path(c(0xeaffff),54,39,70,12,83,33);gems.line(66,18,59,38,WHITE);
        p.paste(gems.outline(c(0x131940)),0,0);
        for(int y=0;y<4;y++)for(int x=-5;x<132;x+=rng.nextInt(7,15)){
            int v=86+y*9+rng.nextInt(0,7)+ir(3*sin(x*.13));int w=rng.nextInt(7,20);
            int k=mix(0x070b22,0x342c65,max(0,1-y/3.));
            p.poly(k,x-3,v+8,x,v,x+w,v-1,x+w+3,v+6,x+w,130,x,130);
            p.line(x,v,x+w-2,v-1,mix(0x141432,0x40bde7,max(0,1-y*.42)));
            p.poly(mix(k,0x030618,.55),x,v+3,x+w-2,v,x+w-5,v+6,x-2,v+9);
        }
        for(int i=0;i<46;i++){
            int x=rng.nextInt(128),y=rng.nextInt(86,127);
            p.line(x,y,x+rng.nextInt(1,6),y,y>107?TIER[10].mid:DIAMOND.bright);
        }
        for(int side:new int[]{0,1})for(int j=0;j<9;j++){
            int x=4+rng.nextInt(24),y=rng.nextInt(95,124),d=side==0?1:-1;
            if(side==1)x=127-x;
            p.prism(x,y,x+rng.nextInt(-3,12)*d,y-rng.nextInt(8,24),rng.nextInt(2,6),j%3==0?TIER[6]:TIER[10]);
        }
        for(int[] s:new int[][]{{52,39,4},{88,44,2},{27,57,3},{66,76,2},{102,24,1},{33,26,2},{90,90,2},{74,15,1}}){
            p.glow(s[0],s[1],s[2]*4,0x9feaff,.67);p.sparkle(s[0],s[1],s[2],TIER[11].light);
        }
        return p;
    }
}
