package kiru.swing.hud;
public final class CrosshairSettings {
    public enum Shape {CROSS,DOT,SQUARE,T}
    public static final class Style {
        public Shape shape=Shape.CROSS;
        public int gap=3,length=5,thickness=1,outline=1;
        public String color="FFFFFF";
        public double opacity=1;
        public boolean dot;
        public void sanitize(){if(shape==null)shape=Shape.CROSS;gap=Math.clamp(gap,0,16);length=Math.clamp(length,1,20);thickness=Math.clamp(thickness,1,5);outline=Math.clamp(outline,0,3);if(color==null||!color.replace("#","").matches("[0-9a-fA-F]{6}"))color="FFFFFF";color=color.replace("#","").toUpperCase(java.util.Locale.ROOT);opacity=Math.clamp(Double.isFinite(opacity)?opacity:1,0,1);}
    }
    public boolean enabled,blockOverride,entityOverride;
    public Style normal=new Style(),block=new Style(),entity=new Style();
    public void sanitize(){if(normal==null)normal=new Style();if(block==null)block=new Style();if(entity==null)entity=new Style();normal.sanitize();block.sanitize();entity.sanitize();}
    public Style style(int target){return target==1&&blockOverride?block:target==2&&entityOverride?entity:normal;}
}
