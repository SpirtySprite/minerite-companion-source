package kiru.swing.modules;
import java.util.Locale;
public final class BlockOverlayColours {
    public static String hex(String value,String fallback){if(value==null)return fallback;String s=value.strip().replace("#","");return s.matches("[0-9a-fA-F]{6}")?s.toUpperCase(Locale.ROOT):fallback;}
    public static int colour(BlockOverlaySettings s,boolean fill,double time,double x,double y,double z){
        int rgb;
        if(s.colourMode==BlockOverlaySettings.ColourMode.STATIC)rgb=Integer.parseInt(fill&&!s.matchFill?s.fillHex:s.borderHex,16);
        else{double offset=s.colourMode==BlockOverlaySettings.ColourMode.RAINBOW?(x+y+z)*s.spread:0;
            double hue=time/s.rainbowSeconds+offset;hue-=Math.floor(hue);
            rgb=java.awt.Color.HSBtoRGB((float)hue,(float)s.saturation,(float)s.brightness)&0xFFFFFF;
        }
        double alpha=fill?s.fillOpacity:s.borderOpacity;
        if(s.pulse){double cycle=.5-.5*Math.cos(time/s.pulseSeconds*Math.PI*2);alpha*=s.pulseMinimum+(1-s.pulseMinimum)*cycle;}
        return (Math.clamp((int)Math.round(alpha*255),0,255)<<24)|rgb;
    }
}
