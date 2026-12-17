import java.awt.*;
import java.awt.image.*;
import java.io.*;
import java.util.*;
import javax.imageio.*;
class Gallery extends Tiles {
    public static void main(String[] args)throws Exception{
        BufferedImage im=new BufferedImage(1152,576,BufferedImage.TYPE_INT_RGB);
        var g=im.createGraphics();g.setColor(new Color(0x191a1d));g.fillRect(0,0,im.getWidth(),im.getHeight());
        String[] pattern={"..0.1....24.","..0...3.2..1"};
        for(int style=0;style<3;style++){
            for(int y=0;y<2;y++)for(int x=0;x<12;x++){
                int m=pattern[y].charAt(x)-'0';
                int[] rock=style==2?new int[]{0xff343434,0xff343434,0xff353535,0xff363636,0xff373737}:GRAY;
                var tile=m<0?draw(STONE,rock):lode(STONE,rock,LODES[m%3],SAMPLE[m],style,0);
                g.drawImage(tile,x*96,y*96+style*192,96,96,null);
            }
            int base=style*192;
            g.setColor(new Color(0x181818));g.fillRect(16,base+72,48,48);
            g.setColor(Color.WHITE);g.setFont(new Font("Consolas",Font.BOLD,28));g.drawString(""+(char)('A'+style),32,base+105);
            if(style>0){g.setColor(new Color(0x1d1d1e));g.fillRect(0,base-2,1152,4);}
        }
        g.dispose();ImageIO.write(im,"png",new File(args[0]));
    }
}
