import java.awt.*;
import java.util.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import javax.imageio.ImageIO;
import static java.lang.Math.*;

/** Ray-cast size check. No Minecraft session or user profile is involved. */
class Preview extends Vector16 {
    static final int W=1280,H=720;
    static final String[] WALLMAP={
        ".....0...5.8",
        ".h..3...b..3",
        "...a....4...",
        "1..45..e..2.",
        ".cc..j..i..9",
        ".......0.1..",
        "..3.4...1..2"
    };
    static int cell(int x,int y,int z){
        if(y<0){
            if(x==0&&z==3)return 1;
            if(x==2&&z==4)return 18;
            return -1;
        }
        if(y>5)return -1;
        if(x>=4){
            if(z==3&&y==1)return 17;
            if(z==2&&y==0)return 13;
            if(z==4&&y==3)return 9;
            if(z==3&&y==2)return 14;
            return -1;
        }
        if(x< -6)return -1;
        if(z>=5)return Character.digit(WALLMAP[5-y].charAt(x+6),22);
        if(z==4&&y==0&&x< -1)return x==-2?16:-1;
        if(z==4&&x==3&&y==0)return 3;
        if(z==4&&x==2&&y==0)return -1;
        if(z==3&&x==3&&y==0)return 1;
        if(z==4&&x==3&&y==1)return 7;
        return -2;
    }
    static int coord(double x){return min(15,(int)((x-floor(x))*16));}
    static final BufferedImage[] facets=new BufferedImage[20],tops=new BufferedImage[20];
    static int ray(int i,int j){
        double u=(i+.5-W*.5)/552.,v=(H*.5-j-.5)/552.;
        double yaw=.194,pitch=.073;
        double dz=cos(pitch)+v*sin(pitch),dy=v*cos(pitch)-sin(pitch);
        double dx=dz*sin(yaw)+u*cos(yaw);
        dz=dz*cos(yaw)-u*sin(yaw);
        double cx=-.88,cy=2.24,cz=.19;
        int x=(int)floor(cx),y=(int)floor(cy),z=(int)floor(cz);
        int sx=dx>0?1:-1,sy=dy>0?1:-1;
        double tx=(x+(sx>0?1:0)-cx)/dx,ty=(y+(sy>0?1:0)-cy)/dy,tz=(z+1-cz)/dz;
        for(int k=0;k<36;k++){
            double t;int axis;
            if(tx<ty&&tx<tz){x+=sx;t=tx;tx+=abs(1/dx);axis=0;}
            else if(ty<tz){y+=sy;t=ty;ty+=abs(1/dy);axis=1;}
            else{z++;t=tz;tz+=1/dz;axis=2;}
            int m=cell(x,y,z);
            if(m==-2)continue;
            double X=cx+t*dx,Y=cy+t*dy,Z=cz+t*dz;
            int a=coord(axis==0?-Z:X),b=coord(axis==1?-Z:-Y);
            int c=m<0?WALL:(axis==1?tops[m]:facets[m]).getRGB(a,b);
            double shade=axis==1?(sy<0?0:.46):axis==0?.33:.15;
            // Flat, neutral pixel lighting to expose outlines and any visible seams.
            return shade(c,0xff000000,shade);
        }
        return BLACK;
    }
    static void tile(Graphics2D g,String name,int x,int y,int scale){
        var b=art.get(name);
        if(b==null)throw new IllegalStateException(name);
        int h=b.getWidth()==16?16:b.getHeight();
        g.drawImage(b,x,y,x+b.getWidth()*scale,y+h*scale,0,0,b.getWidth(),h,null);
    }
    static final String[] HOT={ITEM+"diamond_pickaxe",MIN+"rare_ingot",MIN+"ancestral_fragment",ITEM+"iron_pickaxe",
        MIN+"spectral_dust",ITEM+"diamond",MIN+"soul",MIN+"primordial_ingot",MIN+"radar_elite"};
    static void render(Path root)throws Exception{
        Files.createDirectories(root);
        for(int i=0;i<20;i++){
            facets[i]=art.get(NEX+face(i));
            tops[i]=art.get(NEX+face(i).replace("_side","_top"));
        }
        var im=new BufferedImage(W,H,BufferedImage.TYPE_INT_RGB);
        for(int j=0;j<H;j++)for(int i=0;i<W;i++)im.setRGB(i,j,ray(i,j));
        var g=im.createGraphics();int s=3,x=640-91*s,y=720-22*s;
        g.setColor(Color.WHITE);g.fillRect(630,359,21,2);g.fillRect(639,350,2,21);
        String hud=GUI+"sprites/hud/";
        tile(g,hud+"hotbar",x,y,s);tile(g,hud+"hotbar_selection",x-s,y-s,s);
        for(int i=0;i<9;i++)tile(g,HOT[i],x+(3+20*i)*s,y+3*s,s);
        for(int i=0;i<10;i++){
            tile(g,hud+"heart/full",x+i*8*s,y-17*s,s);
            tile(g,hud+"food_full",x+(173-8*i)*s,y-17*s,s);
        }
        tile(g,hud+"experience_bar_background",x,y-7*s,s);
        g.setClip(x,y-7*s,321,5*s);tile(g,hud+"experience_bar_progress",x,y-7*s,s);
        g.dispose();ImageIO.write(im,"png",root.resolve("mine.png").toFile());
        var inv=new BufferedImage(W,H,BufferedImage.TYPE_INT_RGB);
        g=inv.createGraphics();g.drawImage(im,0,0,null);g.setColor(new Color(0,0,0,165));g.fillRect(0,0,W,H);
        s=4;x=(W-176*s)/2;y=(H-166*s)/2;
        g.drawImage(art.get(GUI+"container/inventory"),x,y,x+176*s,y+166*s,0,0,176,166,null);
        g.setFont(new Font("Consolas",Font.BOLD,32));g.setColor(new Color(0x363639));g.drawString("Crafting",x+98*s,y+13*s);
        for(int i=0;i<18;i++)tile(g,MIN+RANKS[i].id()+"_ingot",x+(8+i%9*18)*s,y+(84+i/9*18)*s,s);
        for(int i=0;i<9;i++){
            tile(g,MIN+RANKS[i+10].id()+"_fragment",x+(8+i*18)*s,y+120*s,s);
            tile(g,HOT[i],x+(8+i*18)*s,y+142*s,s);
        }
        g.dispose();ImageIO.write(inv,"png",root.resolve("inventory.png").toFile());
        var index=new BufferedImage(1200,680,BufferedImage.TYPE_INT_RGB);
        g=index.createGraphics();g.setColor(new Color(0x404040));g.fillRect(0,0,1200,680);
        String[] names="Peu commun|Rare|Super rare|Épique|Élite|Légendaire|Mythique|Antique|Ancestral|Ultime|Astral|Céleste|Divin|Primordial|Astrallyth|Excellyth|Nebullyth|Pulsar|Spectral|Void".split("\\|");
        for(int i=0;i<20;i++){
            int u=32+i%5*234,v=24+i/5*164;
            tile(g,NEX+face(i),u,v,7);
            tile(g,MIN+RANKS[i].id()+"_fragment",u+128,v,3);
            tile(g,MIN+RANKS[i].id()+"_ingot",u+128,v+59,3);
            g.setColor(Color.WHITE);g.setFont(new Font("Consolas",Font.BOLD,18));g.drawString(names[i],u,v+135);
        }
        g.dispose();ImageIO.write(index,"png",root.resolve("tiers.png").toFile());
    }
    public static void main(String[] args)throws Exception{
        build(Path.of(args[0]),Path.of(args[1]));render(Path.of(args[2]));
    }
}
