package kiru.swing.hud;

public final class ChatVisualRules {
    public record Header(int x,int width,boolean visible){}
    public static Header header(int frameWidth,int titleWidth,int statusWidth){
        int width=statusWidth+26,right=frameWidth-4;
        return new Header(right-width,width,right-width>=20+titleWidth+12);
    }
    public static float fade(int age) {
        double fade = Math.clamp((1 - age / 200.0) * 10, 0, 1); return (float) (fade * fade);
    }
    public static int lineHeight(int nativeHeight, int preferred) { return Math.max(nativeHeight, Math.clamp(preferred, 9, 16)); }
    public static double spacing(double nativeSpacing, int preferred) { return Math.max(nativeSpacing, (Math.clamp(preferred, 9, 16) + .001) / 9.0 - 1); }
    public static int lineLimit(int height,double scale,int lineHeight,int requested){return Math.max(1,Math.min(requested,(int)(((height-40)/scale-44)/Math.max(1,lineHeight))));}
    public static int composerWidth(int screenWidth, int chatWidth, double scale) {
        int fittedChat = Math.min(chatWidth, Math.max(40, screenWidth - (int) Math.ceil(48 * scale)));
        return Math.min(screenWidth - 16, Math.max(220, (int) Math.ceil(fittedChat + 32 * scale)));
    }
}
