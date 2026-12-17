package kiru.swing.hud;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexConsumer;
import kiru.swing.ui.ClientSkin;
import kiru.swing.ui.UiOptions;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import org.joml.Matrix3x2f;

/** Submit the slot backgrounds together. Keep the original corner UVs and draw
 * order, including both translucent selection layers during a slide. */
record HotbarPlate(TextureSetup textureSetup, Matrix3x2f pose, ScreenRectangle scissorArea,
                    ScreenRectangle bounds, PlayUiGeometry.Hotbar layout, int selected,
                    boolean offhand, int radius, int edge, int base, int highlight, int inset)
        implements GuiElementRenderState {
    static void submit(GuiGraphicsExtractor g,PlayUiGeometry.Hotbar layout,int selected,boolean offhand,PlayUiSettings s){
        var pose=new Matrix3x2f(g.pose());
        var clip=g.scissorStack.peek();
        var area=new ScreenRectangle(0,0,layout.width(),layout.height()).transformMaxBounds(pose);
        if(clip!=null)area=area.intersection(clip);
        if(area==null)return;
        var setup=RoundedPlate.texture();
        var ui=UiOptions.current;
        float opacity=(float)s.hotbarOpacity;
        g.guiRenderState.addGuiElement(new HotbarPlate(setup,pose,clip,area,layout,selected,offhand,
            s.hotbarRounded?ui.radius:0,ui.tint(UiTheme.alpha(UiTheme.LINE,opacity)),
            ui.tint(UiTheme.alpha(ClientSkin.CANVAS,opacity)),
            ui.tint(UiTheme.alpha(UiTheme.ACCENT,Math.max(.35f,opacity))),
            ui.tint(UiTheme.alpha(ClientSkin.RAISED,Math.max(.28f,opacity)))));
    }
    @Override public RenderPipeline pipeline(){return RenderPipelines.GUI_TEXTURED;}
    @Override public void buildVertices(VertexConsumer out){
        for(int i=0;i<9;i++)slot(out,layout.slotX(i),edge,base);
        slot(out,selected,highlight,inset);
        if(offhand)slot(out,layout.offhand(),edge,base);
    }
    private void slot(VertexConsumer out,int x,int border,int fill){
        square(out,x,0,layout.slot(),border);
        square(out,x+1,1,layout.slot()-2,fill);
    }
    private void square(VertexConsumer out,int x,int y,int size,int color){
        RoundedPlate.emit(pose,out,x,y,size,size,Math.min(radius,size/2),color);
    }
}
