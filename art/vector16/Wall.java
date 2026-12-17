import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import javax.imageio.ImageIO;

class Wall extends Deposits {
    public static void main(String[] args)throws Exception{
        BufferedImage im=new BufferedImage(1344,672,BufferedImage.TYPE_INT_RGB);
        var g=im.createGraphics();var flat=gray();
        for(int y=0;y<7;y++)for(int x=0;x<14;x++){
            int i=5*(y-1)+x-1;
            var tile=flat;
            if(y>=1&&y<=4&&x>0&&x<=5)tile=grade(i,false,false,0);
            if(y==5&&x>0&&x<=3)tile=grade(16+x,false,true,0);
            if(y==5&&x>=4&&x<=6)tile=special(x-4,0);
            if(x>7&&x<=12){
                int k=x-8;
                if(y==1)tile=grade(5+k,true,false,0);
                if(y==2)tile=standard(k,false,false);
                if(y==3)tile=standard(k+5,true,false);
            }
            g.drawImage(tile,x*96,y*96,96,96,null);
        }
        g.dispose();ImageIO.write(im,"png",new File(args[0]));
    }
}
