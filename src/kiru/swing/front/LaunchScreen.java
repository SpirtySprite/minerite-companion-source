package kiru.swing.front;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import java.io.IOException;
import kiru.swing.mixin.TransitionBlitAccessor;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;

/** A single direct texture. The normal fonts, resource manager and web renderer are not ready yet. */
public final class LaunchScreen {
    private static final int WIDTH=1920, HEIGHT=1080, SHEET=HEIGHT+512;
    private final DynamicTexture atlas;
    private float progress;

    public LaunchScreen() throws IOException {
        try(var in=LaunchScreen.class.getResourceAsStream("/assets/kiru/launch/valley.png")) {
            if(in==null)throw new IOException("Missing launch artwork");
            var image=NativeImage.read(in);
            if(image.getWidth()!=WIDTH||image.getHeight()!=SHEET){
                image.close();
                throw new IOException("Incorrect launch atlas size");
            }
            atlas=new DynamicTexture(()->"Vector launch",image);
        }
    }

    private void part(GuiGraphicsExtractor g,int x,int y,int w,int h,float u,float v,float sw,float sh,int tint){
        ((TransitionBlitAccessor)g).companion$blit(RenderPipelines.GUI_TEXTURED,atlas.getTextureView(),
            RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR),x,y,x+w,y+h,
            u/WIDTH,(u+sw)/WIDTH,v/SHEET,(v+sh)/SHEET,tint);
    }

    public void draw(GuiGraphicsExtractor g,float actual,boolean done,float opacity,long now) {
        int w=g.guiWidth(),h=g.guiHeight();
        if(w<=0||h<=0)return;
        int tint=(Math.round(opacity*255)<<24)|0xffffff;
        float cover=Math.max(w/(float)WIDTH,h/(float)HEIGHT);
        float sw=w/cover,sh=h/cover;
        part(g,0,0,w,h,(WIDTH-sw)*.5f,(HEIGHT-sh)*.5f,sw,sh,tint);

        // Logical coordinates keep the art sharp at every GUI scale, including narrow windows.
        float scale=Math.min(w/960f,h/1080f);
        g.pose().pushMatrix();
        try {
            g.pose().translate(w*.5f,h*.39f).scale(scale*.5f);
            part(g,-384,-240,768,480,0,HEIGHT,768,480,tint);
            if(kiru.swing.ui.UiOptions.current.animations) {
                for(int i=0;i<4;i++){
                    int x=switch(i){case 0->-480;case 1->350;case 2->532;default->-328;};
                    int y=switch(i){case 0->-48;case 1->-215;case 2->92;default->166;};
                    int size=i%2==0?88:56;
                    float pulse=(float)(.53+.42*Math.sin(now*.002+i*1.6));
                    int glow=(Math.round(255*opacity*pulse)<<24)|0xffffff;
                    part(g,x-size/2,y-size/2,size,size,1024,HEIGHT+368,128,128,glow);
                }
            }
        }finally{g.pose().popMatrix();}

        if(Float.isFinite(actual))progress=Math.max(progress,Math.clamp(actual,0,.9999f));
        if(done)progress=1;
        int percent=(int)(progress*100);
        g.pose().pushMatrix();
        try {
            g.pose().translate(w*.5f,h*.885f).scale(scale*.5f);
            part(g,-488,-13,976,26,800,HEIGHT+350,768,20,tint);
            int length=Math.round(progress*976);
            if(length>0){
                part(g,-488,-13,length,26,800,HEIGHT+310,768*progress,20,tint);
                part(g,length-552,-64,128,128,816,HEIGHT+368,128,128,tint);
            }
            int labelWidth=done?156:368;
            part(g,-488,-100,labelWidth,74,1024-labelWidth/2f,HEIGHT+(done?186:90),labelWidth,92,tint);
            int x=488;
            for(int i=0;i<4;i++){
                int digit=i==0?10:percent%10;
                part(g,x-47,-95,56,60,800+64*digit,HEIGHT,64,76,tint);
                x-=i==0?42:28;
                if(i>0){percent/=10;if(percent==0)break;}
            }
        }finally{g.pose().popMatrix();}
    }

    public void release(){RenderSystem.queueFencedTask(atlas::close);}
}
