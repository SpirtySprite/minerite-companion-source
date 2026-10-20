package kiru.swing.hud;
public final class NameplateSettings {
    public boolean enabled=true,background=true;
    public double scale=1,opacity=.32,distance=48,offset;
    public String backgroundHex="11151B";
    public void sanitize(){scale=finite(scale,1,.6,1.8);opacity=finite(opacity,.32,0,1);distance=finite(distance,48,8,64);offset=finite(offset,0,-.2,.6);backgroundHex=hex(backgroundHex,"11151B");}
    private static double finite(double value,double fallback,double min,double max){return Math.clamp(Double.isFinite(value)?value:fallback,min,max);}
    public static String hex(String value,String fallback){if(value==null)return fallback;String clean=value.replace("#","").strip();return clean.matches("[0-9a-fA-F]{6}")?clean.toUpperCase(java.util.Locale.ROOT):fallback;}
    public int backgroundColor(){return ((int)Math.round((background?opacity:0)*255)<<24)|Integer.parseInt(backgroundHex,16);}
    public boolean inRange(double squared){return Double.isFinite(squared)&&squared<=distance*distance;}
}
