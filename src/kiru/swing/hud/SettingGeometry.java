package kiru.swing.hud;

 
public final class SettingGeometry {
    public static int valueWidth(int rowWidth,int textWidth){return Math.clamp((int)Math.ceil(textWidth*.85),32,Math.max(32,rowWidth/3));}
    private SettingGeometry(){}
}
