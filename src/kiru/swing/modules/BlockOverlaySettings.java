package kiru.swing.modules;

 
public final class BlockOverlaySettings {
    public enum Style { BORDER, FILLED, BOTH }
    public enum ColourMode { STATIC, CHROMA, RAINBOW }
    public boolean enabled=true;
    public Style style=Style.BOTH;
    public ColourMode colourMode=ColourMode.STATIC;
    public String borderHex="D6E8FF",fillHex="91BCFF";
    public double borderOpacity=.85,fillOpacity=.2,lineWidth=2;
    public double rainbowSeconds=6,saturation=.8,brightness=1,spread=.2;
    public boolean matchFill=true,fullCube,onlyMining,pulse;
    public double pulseSeconds=2,pulseMinimum=.4;
    public void sanitize(){
        if(style==null)style=Style.BOTH;if(colourMode==null)colourMode=ColourMode.STATIC;
        borderHex=BlockOverlayColours.hex(borderHex,"D6E8FF");fillHex=BlockOverlayColours.hex(fillHex,"91BCFF");
        borderOpacity=finite(borderOpacity,0,1,.85);fillOpacity=finite(fillOpacity,0,1,.2);lineWidth=finite(lineWidth,1,8,2);
        rainbowSeconds=finite(rainbowSeconds,1,30,6);saturation=finite(saturation,0,1,.8);brightness=finite(brightness,0,1,1);spread=finite(spread,0,1,.2);
        pulseSeconds=finite(pulseSeconds,.5,10,2);pulseMinimum=finite(pulseMinimum,0,1,.4);
    }
    private static double finite(double value,double min,double max,double fallback){return Math.clamp(Double.isFinite(value)?value:fallback,min,max);}
}
