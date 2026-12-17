package kiru.swing.hud;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import org.joml.Matrix3x2f;

/** One clipped draw state per rounded rectangle instead of seven separate GUI layers. */
record RoundedPlate(TextureSetup textureSetup, Matrix3x2f pose, ScreenRectangle scissorArea,
                    ScreenRectangle bounds, int x,int y,int width,int height,int radius,int color)
        implements GuiElementRenderState {
    static TextureSetup texture(){
        var texture=Minecraft.getInstance().getTextureManager().getTexture(UiTheme.ROUND);
        return TextureSetup.singleTexture(texture.getTextureView(),texture.getSampler());
    }
    static void submit(GuiGraphicsExtractor g,int x,int y,int w,int h,int radius,int color){
        var pose=new Matrix3x2f(g.pose());
        var clip=g.scissorStack.peek();
        var area=new ScreenRectangle(x,y,w,h).transformMaxBounds(pose);
        if(clip!=null)area=area.intersection(clip);
        if(area!=null)g.guiRenderState.addGuiElement(new RoundedPlate(texture(),pose,clip,area,x,y,w,h,radius,color));
    }
    @Override public RenderPipeline pipeline(){return RenderPipelines.GUI_TEXTURED;}
    @Override public void buildVertices(VertexConsumer out){
        emit(pose,out,x,y,width,height,radius,color);
    }
    static void emit(Matrix3x2f pose,VertexConsumer out,int x,int y,int w,int h,int r,int color){
        int right=x+w,bottom=y+h;
        if(r<2){solid(pose,out,x,y,right,bottom,color);return;}
        solid(pose,out,x+r,y,right-r,bottom,color);
        solid(pose,out,x,y+r,x+r,bottom-r,color);
        solid(pose,out,right-r,y+r,right,bottom-r,color);
        quad(pose,out,x,y,x+r,y+r,0,0,.25f,.25f,color);
        quad(pose,out,right-r,y,right,y+r,.75f,0,1,.25f,color);
        quad(pose,out,x,bottom-r,x+r,bottom,0,.75f,.25f,1,color);
        quad(pose,out,right-r,bottom-r,right,bottom,.75f,.75f,1,1,color);
    }
    private static void solid(Matrix3x2f pose,VertexConsumer out,int x,int y,int right,int bottom,int color){
        // The middle of rounded.png is opaque white.
        if(right>x&&bottom>y)quad(pose,out,x,y,right,bottom,.5f,.5f,.5f,.5f,color);
    }
    private static void quad(Matrix3x2f pose,VertexConsumer out,int x,int y,int right,int bottom,float u,float v,float u1,float v1,int color){
        out.addVertexWith2DPose(pose,x,y).setUv(u,v).setColor(color);
        out.addVertexWith2DPose(pose,x,bottom).setUv(u,v1).setColor(color);
        out.addVertexWith2DPose(pose,right,bottom).setUv(u1,v1).setColor(color);
        out.addVertexWith2DPose(pose,right,y).setUv(u1,v).setColor(color);
    }
}
