package kiru.swing.hud;

public final class PanelLayout {
    public static final double MIN_SCALE=.4;
    public boolean visible = true;
    public boolean positioned;
    public double x;
    public double y;
    public double scale = 1;
    public boolean background=true,border=true,rounded=true;
    public double opacity=1;
    public kiru.swing.ui.SurfaceStyle style=kiru.swing.ui.SurfaceStyle.INHERIT;

    public record Bounds(int x, int y, int width, int height, float scale) {
        public boolean contains(double mouseX, double mouseY) { return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height; }
    }

    public Bounds bounds(int screenWidth, int screenHeight, int rawWidth, int rawHeight, int automaticX, int automaticY) {
        return bounds(screenWidth,screenHeight,rawWidth,rawHeight,automaticX,automaticY,1);
    }
    public Bounds bounds(int screenWidth,int screenHeight,int rawWidth,int rawHeight,int automaticX,int automaticY,double multiplier){
        double requested=Math.clamp(Double.isFinite(scale)?scale:1,MIN_SCALE,2.5)*Math.clamp(Double.isFinite(multiplier)?multiplier:1,.1,4);
        float effective = (float) Math.min(requested, Math.min(Math.max(1, screenWidth - 8) / (double) Math.max(1, rawWidth),
                Math.max(1, screenHeight - 8) / (double) Math.max(1, rawHeight)));
        int width = Math.max(1, Math.min(screenWidth, (int) Math.ceil(rawWidth * effective)));
        int height = Math.max(1, Math.min(screenHeight, (int) Math.ceil(rawHeight * effective)));
        int px = positioned ? (int) Math.round(safe(x) * Math.max(0, screenWidth - width)) : automaticX;
        int py = positioned ? (int) Math.round(safe(y) * Math.max(0, screenHeight - height)) : automaticY;
        return new Bounds(Math.clamp(px, 0, Math.max(0, screenWidth - width)), Math.clamp(py, 0, Math.max(0, screenHeight - height)), width, height, effective);
    }

    public void move(double left, double top, int screenWidth, int screenHeight, int width, int height) {
        positioned = true;
        x = safe(left / Math.max(1, screenWidth - width));
        y = safe(top / Math.max(1, screenHeight - height));
    }

    private static double safe(double value) { return Math.clamp(Double.isFinite(value) ? value : 0, 0, 1); }
}
