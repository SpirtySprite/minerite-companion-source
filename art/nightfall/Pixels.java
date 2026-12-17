import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.Arrays;
import java.util.SplittableRandom;
import static java.lang.Math.*;

/** Integer pixel canvas. Art is rasterised directly at game resolution. */
class Pixels {
    static final int INK=0xff070b19, WHITE=0xffffffff;
    final BufferedImage image;
    final int[] rgba;
    final int w,h;
    Pixels(int w,int h) {
        this.w=w; this.h=h;
        image=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);
        rgba=((DataBufferInt)image.getRaster().getDataBuffer()).getData();
    }
    static int c(int rgb) { return 0xff000000|rgb; }
    static int a(int rgb,int alpha) { return (rgb&0xffffff)|(alpha<<24); }
    static int red(int c){return c>>16&255;}
    static int green(int c){return c>>8&255;}
    static int blue(int c){return c&255;}
    static int lum(int c){return (red(c)*3+green(c)*6+blue(c))/10;}
    static int rgb(int r,int g,int b){return c((clamp(r,0,255)<<16)|(clamp(g,0,255)<<8)|clamp(b,0,255));}
    static int mix(int l,int r,double v){
        v=clamp(v,0,1);
        return rgb((int)round(red(l)+(red(r)-red(l))*v),(int)round(green(l)+(green(r)-green(l))*v),(int)round(blue(l)+(blue(r)-blue(l))*v));
    }
    static int add(int color,int v) {return rgb(red(color)+v,green(color)+v,blue(color)+v);}
    static int ramp(double k,int... pal){
        k=clamp(k,0,1)*(pal.length-1);
        int i=(int)k;
        return mix(pal[i],pal[min(i+1,pal.length-1)],k-i);
    }
    static int ir(double x){return (int)Math.round(x);}
    static double sq(double d){return d*d;}
    static double fract(double d){return d-floor(d);}
    static final double TAU=2*PI;
    int at(int x,int y){return x>=0&&y>=0&&x<w&&y<h?rgba[y*w+x]:0;}
    void dot(int x,int y,int col){if(x>=0&&x<w&&y>=0&&y<h)rgba[y*w+x]=col;}
    void tint(int x,int y,int col,double strength){if(strength>0)dot(x,y,mix(at(x,y),col,strength));}
    void rect(int x,int y,int width,int height,int col){
        if(x>=w||x+width<=0||width<=0)return;
        for(int i=max(y,0);i<min(h,y+height);i++)
            Arrays.fill(rgba,i*w+max(0,x),i*w+min(w,x+width),col);
    }
    void frame(int x,int y,int width,int height,int col){
        rect(x,y,width,1,col); rect(x,y+height-1,width,1,col);
        rect(x,y,1,height,col); rect(x+width-1,y,1,height,col);
    }
    void bevel(int x,int y,int width,int height,int step,int col){
        for(int i=0;i<height;i++){
            int b=max(0,step-min(i,height-i-1));
            rect(x+b,y+i,width-2*b,1,col);
        }
    }
    void line(int x,int y,int xx,int yy,int col){
        int n=max(1,max(abs(xx-x),abs(yy-y)));
        for(int i=0;i<=n;i++)dot(x+ir((xx-x)*i/(double)n),y+ir((yy-y)*i/(double)n),col);
    }
    void path(int col,int... v){for(int i=2;i<v.length;i+=2)line(v[i-2],v[i-1],v[i],v[i+1],col);}
    void poly(int col,int... v){
        int n=v.length,start=h,end=0;
        for(int i=1;i<n;i+=2){ start=min(start,v[i]); end=max(end,v[i]); }
        int[] cuts=new int[n/2];
        for(int y=max(0,start);y<=min(h-1,end);y++){
            int k=0;
            for(int i=0;i<n;i+=2){
                int j=(i+2)%n;
                if((v[i+1]>y)!=(v[j+1]>y))
                    cuts[k++]=v[i]+ir((y-v[i+1])*(v[j]-v[i])/(double)(v[j+1]-v[i+1]));
            }
            Arrays.sort(cuts,0,k);
            for(int j=0;j+1<k;j+=2)rect(cuts[j],y,cuts[j+1]-cuts[j]+1,1,col);
        }
        path(col,v);line(v[n-2],v[n-1],v[0],v[1],col);
    }
    void oval(double cx,double cy,double rx,double ry,int col){
        for(int y=max(0,(int)floor(cy-ry));y<=min(h-1,(int)ceil(cy+ry));y++)
            for(int x=max(0,(int)floor(cx-rx));x<=min(w-1,(int)ceil(cx+rx));x++)
                if(sq((x-cx)/rx)+sq((y-cy)/ry)<=1.00001)dot(x,y,col);
    }
    void sparkle(int x,int y,int size,int accent){
        line(x-size,y,x+size,y,accent);line(x,y-size-1,x,y+size+1,accent);
        if(size>=2){rect(x-1,y-1,3,3,accent);rect(x,y-1,1,3,WHITE);rect(x-1,y,3,1,WHITE);}
        dot(x,y,WHITE);
    }
    void paste(Pixels p,int x,int y){
        for(int j=0;j<p.h;j++)for(int i=0;i<p.w;i++)if(p.at(i,j)!=0)dot(x+i,y+j,p.at(i,j));
    }
    Pixels outline(int color){
        var b=new Pixels(w,h);
        for(int y=0;y<h;y++)for(int x=0;x<w;x++){
            int src=at(x,y);
            if(src!=0)b.dot(x,y,src);
            else if((at(x-1,y)|at(x+1,y)|at(x,y-1)|at(x,y+1))!=0)b.dot(x,y,color);
        }
        return b;
    }
    void glow(int x,int y,int radius,int color,double power){
        for(int j=max(y-radius,0);j<=min(y+radius,h-1);j++)for(int i=max(x-radius,0);i<=min(x+radius,w-1);i++){
            double v=1-hypot(i-x,j-y)/radius;
            if(v>0)tint(i,j,color,power*v*v);
        }
    }
    // A cut crystal with an asymmetrical cap, a bevel, two long faces and a reflected lower edge.
    void prism(int bx,int by,int tx,int ty,double width,Palette p){
        double dx=tx-bx,dy=ty-by,len=max(1,hypot(dx,dy));
        double ux=dx/len,uy=dy/len,vx=-uy,vy=ux;
        int ax=ir(tx-dx*.29-vx*width*.91),ay=ir(ty-dy*.29-vy*width*.91);
        int dx1=ir(tx-dx*.23+vx*width),dy1=ir(ty-dy*.23+vy*width);
        int lx=ir(bx+dx*.13-vx*width*.76),ly=ir(by+dy*.13-vy*width*.76);
        int rx=ir(bx+dx*.18+vx*width*.84),ry=ir(by+dy*.18+vy*width*.84);
        int mx=ir(tx-dx*.39-vx*width*.17),my=ir(ty-dy*.39-vy*width*.17);
        int nx=ir(bx+dx*.12-vx*width*.28),ny=ir(by+dy*.12-vy*width*.28);
        boolean left=(vx*.65+vy*.88)>-.1;
        poly(p.shadow,tx,ty,ax,ay,lx,ly,bx,by,rx,ry,dx1,dy1);
        poly(left?p.bright:p.mid,ax,ay,mx,my,nx,ny,lx,ly);
        poly(left?p.deep:p.bright,mx,my,dx1,dy1,rx,ry,nx,ny);
        poly(p.deep,lx,ly,bx,by,nx,ny);
        poly(p.shadow,nx,ny,bx,by,rx,ry);
        poly(left?p.light:p.bright,tx,ty,ax,ay,mx,my);
        poly(left?p.mid:p.light,tx,ty,mx,my,dx1,dy1);
        int ex=ir((rx+dx1)*.5),ey=ir((ry+dy1)*.5);
        poly(left?p.mid:p.light,nx,ny,ex,ey,rx,ry);
        if(width>=3){
            int kx=ir((mx+nx)*.5),ky=ir((my+ny)*.5);
            poly(left?p.mid:p.deep,lx,ly,kx,ky,nx,ny);
            line(mx,my,kx,ky,p.light);
            line(ax,ay,mx,my,left?p.ice:p.light);
            line(lx,ly,nx,ny,p.bright);
        }
        line(tx,ty,mx,my,p.ice);
        if(len>=8)line(left?ax:dx1,left?ay:dy1,tx,ty,p.light);
        dot(tx,ty,WHITE);
        dot(mx,my,p.ice);
    }
    /** A brilliant cut seen face-on, with an octagonal table. */
    void jewel(int x,int y,int rx,int ry,Palette p){
        int[] vx={0,7,10,7,0,-7,-10,-7},vy={-10,-7,0,7,10,7,0,-7};
        int[] out={p.light,p.mid,p.deep,p.shadow,p.deep,p.mid,p.bright,p.ice};
        int[] rim={p.bright,p.deep,p.mid,p.bright,p.mid,p.light,p.ice,p.light};
        for(int k=0;k<8;k++){
            int j=(k+1)%8;
            int x1=x+ir(vx[k]*rx*.1),y1=y+ir(vy[k]*ry*.1);
            int x2=x+ir(vx[j]*rx*.1),y2=y+ir(vy[j]*ry*.1);
            int x3=x+ir(vx[k]*rx*.052),y3=y+ir(vy[k]*ry*.052);
            int x4=x+ir(vx[j]*rx*.052),y4=y+ir(vy[j]*ry*.052);
            poly(out[k],x1,y1,x2,y2,x3,y3);
            poly(rim[k],x3,y3,x4,y4,x2,y2);
            poly(k<3?p.mid:k<6?p.bright:p.light,x,y,x3,y3,x4,y4);
        }
        line(x-rx/2,y-ry/2,x,y-ry/2,p.ice);
        dot(x-ir(rx*.7),y-ir(ry*.7),WHITE);
    }
    static final class Palette {
        final String id;
        final int shadow,deep,mid,bright,light,ice;
        Palette(String id,int d,int m,int b,int l){
            this.id=id;deep=c(d);mid=c(m);bright=c(b);light=c(l);shadow=mix(0x040619,d,.52);ice=mix(light,WHITE,.72);
        }
    }
    static Palette P(String id,int d,int m,int b,int l){return new Palette(id,d,m,b,l);}
}
