package kiru.swing.ui;
import kiru.swing.hud.UiTheme;
import net.minecraft.client.gui.GuiGraphicsExtractor;
public final class ScrollChrome {
    public static double step(SmoothScroll scroll){var o=UiOptions.current;return scroll.step(System.nanoTime(),o.animations&&o.smoothScrolling,o.scrollMillis);}
    public static void draw(GuiGraphicsExtractor g,SmoothScroll scroll,int x,int y,int height){
        float alpha=scroll.visibility(System.nanoTime());if(alpha<=0)return;
        int thumb=Math.clamp((int)(height*height/(height+scroll.max())),16,height),top=y+(int)((height-thumb)*scroll.position()/Math.max(1,scroll.max()));
        UiTheme.rounded(g,x,y,2,height,UiTheme.alpha(UiTheme.LINE,alpha*.4f));UiTheme.rounded(g,x,top,2,thumb,UiTheme.alpha(UiTheme.MUTED,alpha*.8f));
    }
}
