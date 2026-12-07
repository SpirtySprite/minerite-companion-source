package kiru.swing.ui;
import kiru.swing.hud.UiTheme;
import net.minecraft.client.gui.GuiGraphicsExtractor;
public final class SelectionPill {
    public static void draw(GuiGraphicsExtractor g,Object owner,String key,int x,int y,int width,int height){
        float px=UiMotion.value(owner,key+":x",x),py=UiMotion.value(owner,key+":y",y);
        UiTheme.rounded(g,Math.round(px),Math.round(py),width,height,UiTheme.mix(ClientSkin.RAISED,UiTheme.ACCENT,.12f));
    }
}
