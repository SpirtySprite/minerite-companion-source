package kiru.swing.mixin;

import kiru.swing.front.LaunchScreen;
import kiru.swing.appearance.LiveReload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.server.packs.resources.ReloadInstance;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value=LoadingOverlay.class,remap=false)
public abstract class LaunchOverlayMixin implements LiveReload {
    @Shadow @Final private Minecraft minecraft;
    @Shadow @Final private ReloadInstance reload;
    @Shadow @Final private boolean fadeIn;
    @Shadow private long fadeOutStart;
    @Unique private LaunchScreen vector$art;
    @Unique private boolean vector$fallback;

    // Minecraft uses fadeIn=false for startup and recovery after a failed reload.
    @Override public boolean vector$isLiveReload() {
        return fadeIn && minecraft.level != null && minecraft.player != null && minecraft.gameMode != null;
    }

    // tick still checks isDone(), handles exceptions, calls onFinish and reinitializes the current screen.
    @Inject(method="isReadyToFadeOut",at=@At("HEAD"),cancellable=true)
    private void vector$skipWait(CallbackInfoReturnable<Boolean> cir) {
        if(fadeIn)cir.setReturnValue(true);
    }

    @Inject(method="tick",at=@At("TAIL"))
    private void vector$finishReload(CallbackInfo ci) {
        if(fadeIn && fadeOutStart>=0 && minecraft.gui.overlay()==(Object)this)minecraft.gui.setOverlay(null);
    }

    @Inject(method="extractRenderState",at=@At("HEAD"),cancellable=true)
    private void vector$launch(GuiGraphicsExtractor g,int x,int y,float dt,CallbackInfo ci) {
        if(vector$isLiveReload()){
            var gui=minecraft.gui;
            if(gui.screen()!=null)gui.screen().extractRenderStateWithTooltipAndSubtitles(g,x,y,dt);
            else gui.hud.extractDeferredSubtitles();
            int right=g.guiWidth()-9, bottom=g.guiHeight()-9;
            int width=Math.min(88,g.guiWidth()/4);
            int filled=Math.clamp(Math.round(width*reload.getActualProgress()),1,width);
            g.nextStratum();
            g.fill(right-width-1,bottom-4,right+1,bottom+1,0x99071322);
            g.fill(right-width,bottom-3,right,bottom,0x75476482);
            g.fill(right-width,bottom-3,right-width+filled,bottom,0xff75ddff);
            ci.cancel();
            return;
        }
        if(fadeIn||vector$fallback)return;
        if(vector$art==null){
            try {vector$art=new LaunchScreen();}
            catch(Exception failure){
                vector$fallback=true;
                System.getLogger("Vector").log(System.Logger.Level.WARNING,"Using standard loading screen",failure);
                return;
            }
        }
        long now=Util.getMillis();
        boolean finished=fadeOutStart>=0;
        float opacity=1;
        if(finished) {
            var gui=minecraft.gui;
            if(gui.screen()!=null)gui.screen().extractRenderStateWithTooltipAndSubtitles(g,0,0,dt);
            else gui.hud.extractDeferredSubtitles();
            opacity=kiru.swing.ui.UiOptions.current.animations?1-Math.clamp((now-fadeOutStart)/180f,0,1):0;
            if(opacity==0) {
                if(gui.overlay()==(Object)this)gui.setOverlay(null);
                vector$art.release();
                vector$art=null;
                ci.cancel();
                return;
            }
            g.nextStratum();
        }
        vector$art.draw(g,reload.getActualProgress(),finished,opacity,now);
        ci.cancel();
    }
}
