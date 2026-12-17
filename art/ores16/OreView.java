import java.awt.*;
import java.awt.image.*;
import java.io.*;
import java.util.*;
import javax.imageio.ImageIO;

class OreView extends Strata{
    static final String[] NAMES="Peu commun|Rare|Super rare|Épique|Élite|Légendaire|Mythique|Antique|Ancestral|Ultime|Astral|Céleste|Divin|Primordial|Astrallyth|Excellyth|Nebullyth|Pulsar|Spectral|Void".split("\\|");
    static final String[] NAT="Coal|Copper|Iron|Gold|Lapis|Redstone|Emerald|Diamond|Quartz|Debris".split("\\|");
    static void tile(Graphics2D g,BufferedImage b,int x,int y,int size,String name){
        g.drawImage(b,x,y,size,size,null);
        g.setColor(Color.WHITE);g.setFont(new Font("Consolas",Font.BOLD,17));
        g.drawString(name,x+(size-g.getFontMetrics().stringWidth(name))/2,y+22+size);
    }
    public static void main(String[] args)throws Exception{
        BufferedImage im=new BufferedImage(1336,706,1);var g=im.createGraphics();
        g.setColor(new Color(0x282829));g.fillRect(0,0,1336,706);
        for(int i=0;i<20;i++)tile(g,paint(CUSTOM[i],false,false,false,0),24+i%10*130,23+i/10*163,116,NAMES[i]);
        int j=0;
        for(int i:new int[]{0,1,2,4,5,6,7,9,17,18}){
            boolean dust=i>9;
            tile(g,paint(dust?CUSTOM[i]:NATURAL[i],false,false,dust,0),24+j*130,359,116,dust?NAMES[i]+" dust":NAT[i]);j++;
        }
        j=0;
        for(int i:new int[]{0,1,2,4,5,6,7,9,19,10}){
            var b=i==10?paint(CUSTOM[6],false,true,false,0):i==19?paint(CUSTOM[19],false,false,true,0):paint(NATURAL[i],true,i==9,false,0);
            tile(g,b,24+j*130,522,116,i==10?"Mythique top":i==19?"Void dust":i==9?"Debris top":"Deepslate");j++;
        }
        g.dispose();ImageIO.write(im,"png",new File(args[0]));
    }
}
