package kiru.swing.hud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
public final class CrosshairRenderer {
    public static CrosshairSettings settings(){return PlayUiSettings.get().crosshair;}
    public static void game(GuiGraphicsExtractor g){
        var hit=Minecraft.getInstance().hitResult;
        int target=hit instanceof net.minecraft.world.phys.EntityHitResult?2:hit instanceof net.minecraft.world.phys.BlockHitResult&&hit.getType()==net.minecraft.world.phys.HitResult.Type.BLOCK?1:0;
        draw(g,g.guiWidth()/2f,g.guiHeight()/2f,settings().style(target));
    }
    public static void draw(GuiGraphicsExtractor g,float x,float y,CrosshairSettings.Style style){
        var parts=CrosshairGeometry.parts(style);int alpha=(int)(style.opacity*255),color=(alpha<<24)|Integer.parseInt(style.color,16),outline=style.outline*2;
        g.pose().pushMatrix();g.pose().translate(x,y);g.pose().scale(.5f,.5f);
        if(outline>0)for(var p:parts)g.fill(p.x()-outline,p.y()-outline,p.x()+p.w()+outline,p.y()+p.h()+outline,alpha<<24);
        for(var p:parts)g.fill(p.x(),p.y(),p.x()+p.w(),p.y()+p.h(),color);
        g.pose().popMatrix();
    }
}
