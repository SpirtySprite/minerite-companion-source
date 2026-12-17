import java.awt.*;
import java.awt.image.*;
import java.awt.geom.*;
import java.nio.file.*;
import java.io.*;
import java.util.*;
import javax.imageio.*;
import javax.imageio.metadata.IIOMetadataNode;
import javax.imageio.stream.*;
import static java.lang.Math.*;

/** Product images are rendered from the very same pixels written to the pack. */
class Showcase extends NightfallPack {
    final BufferedImage img;
    final Graphics2D g;
    static final int PAPER=0xeaf5ff, DIM=0x9caecc, MINT=0x84f6ff;
    Showcase(int w,int h){
        img=new BufferedImage(w,h,BufferedImage.TYPE_INT_RGB);
        g=img.createGraphics();g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS,RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g.setPaint(new GradientPaint(0,0,new Color(0x101324),0,h,new Color(0x080c1a)));g.fillRect(0,0,w,h);
    }
    void fill(int x,int y,int w,int h,int k){g.setColor(new Color(k));g.fillRect(x,y,w,h);}
    void label(String title,int x,int y,int sz,int k,boolean mono){
        g.setFont(new Font(mono?"Consolas":"Segoe UI",Font.BOLD,sz));
        g.setColor(new Color(k));g.drawString(title,x,y);
    }
    void pixel(Pixels b,int x,int y,int scale,int frame){
        int height=b.w==32?32:b.h;
        g.drawImage(b.image,x,y,x+b.w*scale,y+height*scale,0,frame*height,b.w,(frame+1)*height,null);
    }
    void item(String key,int x,int y,int scale){pixel(art.get(key),x,y,scale,0);}
    void export(Path file)throws IOException{ImageIO.write(img,"png",file.toFile());}
    void back(int s,int seed){
        var b=new Pixels(img.getWidth()/s,img.getHeight()/s);int w=b.w,h=b.h;
        var r=new SplittableRandom(seed);
        for(int y=0;y<h;y++)for(int x=0;x<w;x++){
            double f=hypot(x-w*.70,(y-h*.40)*1.14)/w;
            b.dot(x,y,ramp(f*1.52,0x34528b,0x252050,0x131936,0x0b1027,0x070b1a));
        }
        for(int i=0;i<520;i++){
            int x=r.nextInt(w),y=r.nextInt(h);
            if(i%34==0)b.sparkle(x,y,1,c(0xad9bdd));else b.tint(x,y,WHITE,r.nextDouble(.07,.68));
        }
        for(int i=0;i<3;i++){
            int x=r.nextInt(w/2,w-38),y=r.nextInt(2,h/3);
            for(int j=0;j<25;j++)b.tint(x+j,y-j/2,0xaecbff,(25-j)*.033);
        }
        // Cut the skyline out of the sky at three depths.
        for(int j=0;j<3;j++){
            int z=c(new int[]{0x131932,0x0d1226,0x060b17}[j]);
            for(int x=-5;x<w+10;){
                int y=(int)(h*(.57+j*.11))+r.nextInt(-11,20);
                int span=r.nextInt(7,22);
                if(x<w*.36)y=min(y,(int)(h*.72)+j*12);
                b.rect(x,y,span,h,z);b.rect(x,y,span,1,add(z,9));
                if(r.nextInt(4)==0)b.rect(x+2,y-8,span/2,9,z);
                x+=span;
            }
        }
        for(int i=0;i<4;i++)b.glow((int)(w*.75)+r.nextInt(-30,30),h/2,58,0x2a5a9e,.22);
        for(int i=0;i<42;i++){
            int x=r.nextInt(-1,w),y=r.nextInt(h-8,h+12);
            b.prism(x,y,x+r.nextInt(-8,8),y-r.nextInt(7,30),r.nextDouble(2,7),i%3==0?TIER[10]:TIER[1]);
        }
        for(int y=0;y<h;y++)for(int x=0;x<w;x++){
            b.tint(x,y,0x060917,.65*clamp((y-h*.78)/(h*.17),0.,1.));
            if(x<w*.44)b.tint(x,y,0x060917,.53*clamp((w*.44-x)/(w*.25),0.,1.));
        }
        pixel(b,0,0,s,0);
    }
    void face(Pixels tex,double x,double y,double ux,double uy,double vx,double vy,double shade,int frame){
        int xx=(int)floor(x+min(ux,0)+min(vx,0)),yy=(int)floor(y+min(uy,0)+min(vy,0));
        int xn=(int)ceil(x+max(ux,0)+max(vx,0)),yn=(int)ceil(y+max(uy,0)+max(vy,0));
        double det=ux*vy-uy*vx;
        for(int i=max(0,xx);i<min(img.getWidth(),xn);i++)for(int j=max(0,yy);j<min(img.getHeight(),yn);j++){
            double a=((i+.5-x)*vy-(j+.5-y)*vx)/det,b=((j+.5-y)*ux-(i+.5-x)*uy)/det;
            if(a<0||b<0||a>=1||b>=1)continue;
            int k=tex.at((int)(a*32),frame*32+(int)(b*32));
            double f=shade*(1.-.77*lum(k)/255.);
            k=mix(k,0x03051a,f);
            if(shade>.1)k=mix(k,0x060826,pow(b,5)*.24);
            img.setRGB(i,j,k);
        }
    }
    void cube(int x,int y,int a,String key,int frame){
        Pixels s=art.get(key),t=art.get(key.contains("debris_")?key.replace("_side","_top"):key);
        int h=a,sy=a/2;
        frame%=s.h/32;
        face(t,x,y,a,sy,-a,sy,.015,frame);
        face(s,x-a,y+sy,a,sy,0,h,.14,frame);
        face(s,x,y+a,a,-sy,0,h,.39,frame);
    }
    static String ore(int i){return MIN+oreId(i)+(i>=5&&i<=9?"_side":"");}
    static String pretty(int i){
        return "Peu commun|Rare|Super rare|Épique|Élite|Légendaire|Mythique|Antique|Ancestral|Ultime|Astral|Céleste|Divin|Primordial|Astrallyth|Excellyth|Nebullyth|Pulsar|Spectral|Void".split("\\|")[i];
    }
    static String[] styles={
        "n:10001110011110110101100111000110001","i:11111001000010000100001000010011111",
        "g:01111100001000010111100011000101111","h:10001100011000111111100011000110001",
        "t:11111001000010000100001000010000100","f:11111100001000011110100001000010000",
        "a:01110100011000111111100011000110001","l:10000100001000010000100001000011111"
    };
    void logo(int x,int y,int q){
        for(int pass=0;pass<3;pass++){
            int i=0;
            for(char ch:"nightfall".toCharArray()){
                String bits=Arrays.stream(styles).filter(v->v.charAt(0)==ch).findFirst().get().substring(2);
                for(int j=0;j<35;j++)if(bits.charAt(j)=='1'){
                    int u=x+(i*6+j%5)*q+(6-j/5)*q/4,v=y+j/5*q;
                    if(pass==0)fill(u-3,v-3,q+7,q+q+6,0x08081c);
                    if(pass==1)fill(u,v+q,q+1,q+1,0x5049af);
                    if(pass==2)fill(u,v,q+1,q+1,ramp(j/35.,0xffffff,0xeafcff,0x79dfff));
                }
                i++;
            }
        }
    }
    void demoBar(int x,int y,int scale){
        var b=new Pixels(364,96);
        for(int i=0;i<10;i++){
            b.paste(heart("container"),i*16,9);b.paste(heart(i==9?"half":"full"),i*16,9);
            b.paste(status("food_full"),346-i*16,9);
        }
        b.paste(bar("experience_bar_background"),0,35);
        var exp=bar("experience_bar_progress");exp.rect(241,0,123,10,0);b.paste(exp,0,35);
        b.paste(hotbar("hotbar"),0,52);
        b.paste(hotbar("hotbar_selection"),38,49);
        int j=0;
        for(String key:new String[]{ITEM+"diamond_pickaxe",MIN+"astrallyth_ingot",MIN+"primordial_fragment",ITEM+"emerald",MIN+"scroll_void",
                MIN+"soul",MIN+"pulsar_dust",MIN+"radar_elite",ITEM+"diamond"}){
            var pic=art.get(key);var tile=new Mine();
            for(int a=0;a<32;a++)for(int v=0;v<32;v++)tile.dot(a,v,pic.at(a,v));
            b.paste(tile,6+40*j++,58);
        }
        pixel(b,x,y,scale,0);
    }
    void hero(){
        back(4,26);
        item("pack",58,64,1);
        label("V E C T O R",210,114,31,MINT,false);
        label("MINERITE   /   26.2",211,158,22,DIM,true);
        logo(58,254,13);
        label("32×    CRYSTAL ORES     /     DARK STONE",60,421,24,0xb7ccec,true);
        fill(60,456,104,4,MINT);fill(172,456,33,4,0x9681f8);
        int x=1160,y=464,a=98;
        // Stepped sample cutaway, one voxel per grid cell.
        int[][] terrain={{3,3,3,2},{3,2,2,1},{2,2,1,1},{2,1,1,1}};
        int[][] ids={{11,-1,17,7},{10,19,4,8},{-1,14,18,3},{6,0,-1,1}};
        for(int sum=0;sum<7;sum++)for(int i=0;i<4;i++){
            int j=sum-i;if(j<0||j>3)continue;
            int count=terrain[j][i],n=ids[j][i];
            for(int level=0;level<count;level++){
                String key=level==count-1&&n>=0?ore(n):BLOCK+(level==0?"deepslate":"stone");
                cube(x+(i-j)*a,y+(sum-3)*a/2-level*a,a,key,(sum+level)%9);
            }
        }
        for(int[] s:new int[][]{{854,351},{1258,118},{1354,280},{961,279},{1470,487},{1115,409}}){
            var spark=new Pixels(13,15);spark.sparkle(6,7,3,DIAMOND.light);pixel(spark,s[0]-18,s[1]-21,3,0);
        }
        demoBar(58,606,2);
    }
    void catalog(){
        label("VECTOR    /    NIGHTFALL",48,60,26,MINT,false);
        label("MINERITE     +     32×",1160,59,23,DIM,true);
        fill(48,85,img.getWidth()-96,2,0x233153);
        for(int i=0;i<20;i++){
            int x=44+i%5*296,y=119+i/5*224;
            var p=TIER[i];
            g.setPaint(new GradientPaint(x,y,new Color(mix(0x0e1326,p.mid,.16)),x+273,y+200,new Color(0x13192d)));
            g.fillRoundRect(x,y,274,201,14,14);
            item(ore(i),x+14,y+14,4);
            item(MIN+p.id+"_fragment",x+169,y+8,2);
            item(MIN+p.id+"_ingot",x+169,y+78,2);
            fill(x+14,y+154,245,1,0x374364);
            label(pretty(i),x+14,y+184,21,PAPER,false);
            label(String.format(Locale.ROOT,"%02d",i+1),x+226,y+183,19,p.light,true);
        }
        String[] bonus={"pulsar_dust_ore","spectral_dust_ore","void_dust_ore","soul_bedrock","soul_bedrock_fragile","feuilles_mortes"};
        int n=0;for(String name:new String[]{"Pulsar dust","Spectral dust","Void dust","Soul bedrock","Fragile","Dead leaves"}){
            int x=44+245*n;item(MIN+bonus[n++],x,1027,2);label(name,x+76,1066,18,DIM,false);
        }
    }
    void interfaceSheet(){
        back(4,276);label("VECTOR   /   NIGHTFALL",48,63,28,MINT,false);
        label("INVENTORY   +   HUD",960,61,24,DIM,true);
        Pixels inv=container("inventory");
        int x=48,y=120;g.drawImage(inv.image,x,y,x+704,y+664,0,0,176,166,null);
        label("Crafting",x+98*4,y+53,30,0x3e4c63,false);
        int i=0;
        for(Palette p:TIER){
            if(i==18)break;
            item(MIN+p.id+"_ingot",x+32+i%9*72,y+336+i/9*72,2);
            i++;
        }
        for(i=0;i<9;i++){
            item(MIN+TIER[i+10].id+"_fragment",x+32+i*72,y+480,2);
            item(ITEM+new String[]{"diamond_pickaxe","iron_pickaxe","copper_pickaxe","golden_pickaxe","netherite_pickaxe","amethyst_shard","diamond","lapis_lazuli","emerald"}[i],x+32+i*72,y+568,2);
        }
        label("OVERWORLD",811,151,23,DIM,true);
        for(i=0;i<8;i++){
            int xx=811+(i%4)*123,yy=184+(i/4)*124;
            item(BLOCK+STANDARD[i].id+"_ore",xx,yy,3);
        }
        label("DEEPSLATE",811,465,23,DIM,true);
        for(i=0;i<8;i++)item(BLOCK+"deepslate_"+STANDARD[i].id+"_ore",811+i%4*123,500+i/4*124,3);
        demoBar(118,824,3);
    }
    static void gifs(Path dir)throws Exception{
        var w=ImageIO.getImageWritersByFormatName("gif").next();
        try(var os=new FileImageOutputStream(dir.resolve("Crystal light.gif").toFile())){
            w.setOutput(os);w.prepareWriteSequence(null);
            for(int i=0;i<12;i++){
                var view=new Showcase(848,258);
                int j=0;
                for(int k:new int[]{6,10,16,19}){
                    int x=24+j*205;
                    view.cube(x+92,18,90,ore(k),i);
                    view.label(pretty(k),x+12,232,21,TIER[k].light,false);j++;
                }
                var type=ImageTypeSpecifier.createFromRenderedImage(view.img);
                var m=w.getDefaultImageMetadata(type,w.getDefaultWriteParam());String fmt=m.getNativeMetadataFormatName();
                var root=(IIOMetadataNode)m.getAsTree(fmt);
                var ctrl=(IIOMetadataNode)root.getElementsByTagName("GraphicControlExtension").item(0);
                ctrl.setAttribute("delayTime","25");ctrl.setAttribute("disposalMethod","none");
                if(i==0){
                    var ex=new IIOMetadataNode("ApplicationExtensions");var loop=new IIOMetadataNode("ApplicationExtension");
                    loop.setAttribute("applicationID","NETSCAPE");loop.setAttribute("authenticationCode","2.0");
                    loop.setUserObject(new byte[]{1,0,0});ex.appendChild(loop);root.appendChild(ex);
                }
                m.setFromTree(fmt,root);w.writeToSequence(new IIOImage(view.img,null,m),null);view.g.dispose();
            }
            w.endWriteSequence();
        }finally{w.dispose();}
    }
    public static void main(String[] args)throws Exception{
        var dir=Path.of(args[0]);Files.createDirectories(dir);generate();
        var hero=new Showcase(1600,920);hero.hero();hero.export(dir.resolve("Nightfall.png"));
        var atlas=new Showcase(1548,1128);atlas.catalog();atlas.export(dir.resolve("Minerite ores.png"));
        var ui=new Showcase(1328,1160);ui.interfaceSheet();ui.export(dir.resolve("Inventory and ores.png"));
        gifs(dir);
    }
}
