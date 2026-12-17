package kiru.swing.modules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
public final class PickaxeWebStage {
    private final PreviewOrbit orbit;private int x,y,w,h;private boolean dragging;private double lastX,lastY;
    public PickaxeWebStage(PreviewOrbit orbit){this.orbit=orbit;}
    private String model;
    public void preview(String id){model=id;}
    public void draw(GuiGraphicsExtractor g,int x,int y,int w,int h){this.x=x;this.y=y;this.w=w;this.h=h;PlayerPickaxePreview.draw(g,x,y,w,h,orbit,false,model);}
    private boolean contains(double a,double b){return w>0&&a>=x&&a<x+w&&b>=y&&b<y+h;}
    public boolean mouse(int type,double a,double b,int button){if(dragging){if(type==0){double factor=kiru.swing.ui.UiScaling.menu(Minecraft.getInstance().getWindow().getWidth(),Minecraft.getInstance().gui.screen().width,kiru.swing.ui.UiOptions.current);double nativeScale=Minecraft.getInstance().getWindow().getWidth()/(double)Minecraft.getInstance().gui.screen().width;orbit.drag((a-lastX)*nativeScale/factor,(b-lastY)*nativeScale/factor);lastX=a;lastY=b;}if(type==2){dragging=false;Minecraft.getInstance().gui.screen().setDragging(false);}return true;}if(type==1&&contains(a,b)){if(button==com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT){orbit.reset();return true;}if(button==com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT){dragging=true;lastX=a;lastY=b;Minecraft.getInstance().gui.screen().setDragging(true);return true;}}return false;}
    public boolean wheel(double a,double b,double amount){if(!contains(a,b))return false;orbit.scroll(amount);return true;}
}
