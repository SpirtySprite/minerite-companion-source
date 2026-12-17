// Rebuild the startup atlas from the project root with java art/vector/LaunchArt.java
// The client loads the resulting PNG directly, before the resource pack and font managers are ready.
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Random;
import javax.imageio.ImageIO;

public class LaunchArt {
    static final int W=1920,H=1080,SHORE=795;
    static final Random r=new Random(73642);
    static BufferedImage sheet=new BufferedImage(W,H+512,BufferedImage.TYPE_INT_ARGB);
    static Graphics2D g=sheet.createGraphics();
    static Color c(int rgb){return new Color(rgb);}
    static Color a(int rgb,int alpha){return new Color(rgb|(alpha<<24),true);}
    static void glow(int x,int y,int radius,int color,int alpha){
        g.setPaint(new RadialGradientPaint(x,y,radius,new float[]{0,.25f,1},
            new Color[]{a(color,alpha),a(color,alpha/2),a(color,0)}));
        g.fillRect(x-radius,y-radius,2*radius,2*radius);
    }
    static void polygon(int... xy){
        Polygon p=new Polygon();
        for(int i=0;i<xy.length;i+=2)p.addPoint(xy[i],xy[i+1]);
        g.fill(p);
    }
    static void star(int x,int y,int radius,int alpha){
        g.setColor(a(0xe4ffff,alpha));
        polygon(x,y-radius*2,x+1,y-1,x+radius,y,x+1,y+1,x,y+radius*2,x-1,y+1,x-radius,y,x-1,y-1);
        glow(x,y,4*radius,0x83dcff,alpha/3);
    }
    static void sky(){
        g.setPaint(new LinearGradientPaint(0,0,0,SHORE,new float[]{0,.4f,.7f,.88f,1},
            new Color[]{c(0x040a1f),c(0x122852),c(0x315c9b),c(0x80b6db),c(0xffc7ad)}));
        g.fillRect(0,0,W,SHORE);
        glow(300,360,600,0x503fc0,60);
        glow(1490,620,550,0xfd8cc0,95);
        glow(960,415,515,0x051532,165);
        // Long, translucent curtains of polar light.
        for(int x=0;x<W;x++){
            double d=(x-1050)/800.;
            int y=(int)(310+Math.sin(d*6)*49+Math.sin(d*11)*24+120*d);
            int alpha=(int)((.5+.5*Math.cos(x/330.))*(52+r.nextInt(7)));
            g.setPaint(new GradientPaint(x,y-245,a(0x28dfed,0),x,y,a(0x50e1ed,alpha)));
            g.fillRect(x,y-245,1,245);
            g.setPaint(new GradientPaint(x,y,a(0x50e1ed,alpha),x,y+65,a(0x50e1ed,0)));
            g.fillRect(x,y,1,65);
        }
        for(int i=0;i<1450;i++){
            int x=r.nextInt(W),y=r.nextInt(600),s=r.nextInt(7)==0?2:1;
            if(Math.abs(x-W/2)<185&&y>245)continue;
            g.setColor(a(0xd0f9ff,40+r.nextInt(170)));
            g.fillRect(x,y,s,s);
            if(i%53==0)star(x,y,2+r.nextInt(4),210);
        }
        for(int[] m:new int[][]{{417,260,197},{1281,225,109},{264,274,88}}){
            int x=m[0],y=m[1],s=m[2];
            g.setPaint(new GradientPaint(x,y,a(0xe3fbff,225),x+s,y-s/2,a(0x81d0fc,0)));
            polygon(x,y,x+s,y-s/2,x,y+2);
            glow(x,y,10,0xa0eafe,92);
        }
        int x=1502,y=336;
        glow(x,y,244,0x98ceff,85);glow(x,y,109,0xcaeaff,70);
        g.setColor(a(0xbde9ff,24)); g.drawOval(x-96,y-96,192,192);
        g.setColor(a(0xcaedff,44)); g.drawOval(x-79,y-79,158,158);
        var moon=new Area(new Ellipse2D.Float(x-63,y-63,126,126));
        moon.subtract(new Area(new Ellipse2D.Float(x-69,y-83,121,121)));
        g.setColor(c(0xdefaff));g.fill(moon);
        star(x+9,y-20,7,250);
    }
    static void jagged(int[] ys,int x0,int y0,int x1,int y1,double strength){
        ys[x0]=y0;ys[x1]=y1;
        if(x1-x0<=1)return;
        int xm=(x0+x1)/2;
        int ym=(int)((y0+y1)/2.+(r.nextDouble()-.5)*strength);
        jagged(ys,x0,y0,xm,ym,strength*.57);
        jagged(ys,xm,ym,x1,y1,strength*.57);
    }
    static void ridge(int face,int base,int edge,int rough,int trees,int... points){
        int[] ys=new int[W+1];
        for(int i=2;i<points.length;i+=2)
            jagged(ys,points[i-2],points[i-1],points[i],points[i+1],rough);
        g.setPaint(new GradientPaint(0,350,c(face),0,SHORE+30,c(base)));
        var path=new Polygon();
        path.addPoint(0,H);
        for(int x=0;x<=W;x+=2)path.addPoint(x,ys[x]);
        path.addPoint(W,H);
        g.fill(path);
        if(trees==0){
            g.setClip(path);
            for(int x=0;x<W-8;){
                int dx=3+r.nextInt(43),b=Math.min(x+dx,W),side=x<W/2?1:-1;
                int y=ys[x],yb=ys[b],length=(int)((Math.abs(y-yb)+10)*(r.nextDouble()*4+.45));
                g.setColor(a(edge,(yb-y)*side>0?24+r.nextInt(56):5+r.nextInt(12)));
                polygon(x,y-7,b,yb-7,b-side*length/3,yb+length,x+dx/3,y+length/4);
                x=b;
            }
            g.setClip(0,0,W,H);
        } else {
            for(int x=0;x<W;x+=1+r.nextInt(Math.max(2,trees/7))){
                int h=(int)((.25+r.nextDouble()*.75)*trees*(.25+.75*Math.abs(x-960)/960.));
                fir(x,ys[x]+h/4,h,face);
            }
        }
    }
    static void fir(int x,int y,int h,int color){
        g.setColor(c(color));
        int stem=Math.max(1,h/45);
        g.fillRect(x-stem/2,y-h,stem,h);
        for(int i=0;i<8;i++){
            int t=y-h+i*h/11,w=(int)(h*(.033+i*.015)*(.8+r.nextDouble()*.4));
            polygon(x,t,x+w,t+h/5,x+w/3,t+h/6,x+w/2,t+h/5,x-w,t+h/5);
        }
    }
    static void valley(){
        ridge(0x3b5796,0x90b7e6,0xd7d9ff,53,0,
              0,519,237,389,380,523,541,452,729,615,829,583,1043,730,1256,521,1301,551,1393,442,1682,603,1920,430);
        ridge(0x222d63,0x557fb1,0x99d9ff,82,0,
              0,449,95,537,320,322,474,518,525,489,760,677,850,651,980,750,1214,646,1455,515,1520,542,1775,298,1920,460);
        ridge(0x161f4c,0x334f87,0x80cafa,86,0,
              0,221,68,335,168,399,203,385,432,619,558,573,782,720,1035,770,1317,678,1410,634,1508,658,1764,484,1920,395);
        glow(1045,785,405,0xffbd9d,124);
        ridge(0x1e3665,0x223e69,0,36,26,0,595,479,663,771,757,953,794,1175,754,1518,673,1920,517);
        ridge(0x0c2040,0x112646,0,21,71,0,544,320,635,494,730,793,789,961,798,1110,793,1470,749,1920,563);
        // The narrow lake carries the light into the foreground.
        g.setPaint(new GradientPaint(0,SHORE,c(0x49739e),0,990,c(0x060e21)));
        g.fillRect(0,SHORE,W,H-SHORE);
        for(int i=0;i<1900;i++){
            int y=SHORE+r.nextInt(196),x=440+r.nextInt(1100);
            g.setColor(a(i%2==0?0xc1ebff:0x091731,r.nextInt(70)));
            g.fillRect(x,y,1+r.nextInt(46),1);
        }
        for(int i=0;i<52;i++){
            int x=500+r.nextInt(218), y=779-r.nextInt(13);
            g.setColor(c(0x10213e));g.fillRect(x,y,10,14);
            polygon(x-3,y,x+5,y-7,x+12,y);
            if(i%2==0){
                g.setColor(c(0xffd69f));g.fillRect(x+5,y+2,3,3);
                glow(x+6,y+3,17,0xff9659,93);
                for(int j=0;j<4;j++){g.setColor(a(0xffcb98,80));g.fillRect(x+r.nextInt(8),SHORE+r.nextInt(32),5,1);}
            }
        }
        ridge(0x09182f,0x09182f,0,19,130,0,644,275,737,521,815,916,863,1232,818,1467,785,1920,615);
        ridge(0x050d20,0x050d20,0,25,217,0,728,438,841,815,925,1278,887,1582,851,1920,708);
        for(int i=0;i<27;i++){
            int x=r.nextInt(389);
            fir(x,895+r.nextInt(165),200+r.nextInt(290)-x/2,0x030a1a);
            fir(W-x,891+r.nextInt(172),240+r.nextInt(325)-x/2,0x030a1a);
        }
        g.setPaint(new GradientPaint(0,731,a(0x03091a,0),0,1020,a(0x03091a,240)));
        g.fillRect(0,731,W,H-731);
    }
    static void lettering(String text,Font font,int x,int y,int spacing,int color){
        g.setFont(font);g.setColor(c(color));
        var fm=g.getFontMetrics();int w=(text.length()-1)*spacing;
        for(char ch:text.toCharArray())w+=fm.charWidth(ch);
        x-=w/2;
        for(char ch:text.toCharArray()){
            g.drawString(String.valueOf(ch),x,y);
            x+=fm.charWidth(ch)+spacing;
        }
    }

    static void branding()throws Exception{
        var face=Font.createFont(Font.TRUETYPE_FONT,new File("assets/kiru/font/heading.ttf"));
        var ui=Font.createFont(Font.TRUETYPE_FONT,new File("assets/kiru/font/ui.ttf"));
        g.translate(0,H);
        g.setClip(0,0,W,512);
        // 0..768 x 0..480, white and glacial blue version of the Vector client crest.
        var save=g.getTransform();
        g.translate(258,30);g.scale(3,3);
        var hex=new Polygon(new int[]{42,77,77,42,7,7},new int[]{3,22,56,75,56,22},6);
        g.setColor(a(0x0b2542,185));g.fill(hex);
        g.setStroke(new BasicStroke(3.2f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
        g.setColor(c(0xf3ffff));g.draw(hex);
        g.setPaint(new GradientPaint(0,22,c(0xffffff),0,66,c(0x38caff)));
        polygon(1,22,21,30,42,62,63,30,83,22,42,69);
        g.setColor(c(0xf0faff));polygon(22,23,34,28,42,43,50,28,62,23,42,57);
        g.setColor(c(0x99f4ff));polygon(42,11,44,16,49,18,44,20,42,25,40,20,35,18,40,16);
        g.setTransform(save);
        lettering("VECTOR",face.deriveFont(96f),384,378,23,0xf7fbff);
        lettering("C L I E N T",face.deriveFont(24f),384,438,5,0xade8ff);
        g.setColor(a(0xa6e7ff,138));g.fillRect(150,428,112,2);g.fillRect(506,428,112,2);

        for(int i=0;i<11;i++)lettering(i==10?"%":Integer.toString(i),face.deriveFont(42f),832+i*64,56,0,0xdafbff);
        lettering("CHARGEMENT",ui.deriveFont(33f),1024,152,8,0xe4f0ff);
        lettering("PRÊT",ui.deriveFont(33f),1024,248,8,0xd7fbff);
        g.setPaint(new GradientPaint(800,0,c(0x579aff),1568,0,c(0x80f8ff)));
        g.fillRoundRect(800,315,768,10,10,10);
        g.setColor(a(0xc9e7ff,78));g.fillRoundRect(800,355,768,10,10,10);
        glow(880,432,60,0x39e9ff,177);
        g.setColor(Color.WHITE);polygon(880,420,892,432,880,444,868,432);
        star(1088,432,14,252);
    }

    public static void main(String[] args)throws Exception{
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS,RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g.setClip(0,0,W,H);
        sky();valley();branding();g.dispose();
        File out=new File("assets/kiru/launch/valley.png");
        out.getParentFile().mkdirs();
        ImageIO.write(sheet,"png",out);
    }
}
