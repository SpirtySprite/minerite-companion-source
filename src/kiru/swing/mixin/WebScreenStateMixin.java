package kiru.swing.mixin;
import kiru.swing.web.WebUi;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
@Mixin(value=Screen.class,remap=false)
public abstract class WebScreenStateMixin extends net.minecraft.client.gui.components.events.AbstractContainerEventHandler implements WebUi.Host {
    @Unique private WebUi.Panel minerite$webPanel;
    @Override public WebUi.Panel companionWebPanel(){return minerite$webPanel;}
    @Override public void companionWebPanel(WebUi.Panel panel){minerite$webPanel=panel;}
    @Override public void mouseMoved(double x,double y){if(!WebUi.mouse((Screen)(Object)this,0,x,y,-1))super.mouseMoved(x,y);}
    @Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event,boolean twice){return WebUi.mouse((Screen)(Object)this,1,event.x(),event.y(),event.button())||super.mouseClicked(event,twice);}
    @Override public boolean mouseReleased(net.minecraft.client.input.MouseButtonEvent event){return WebUi.mouse((Screen)(Object)this,2,event.x(),event.y(),event.button())||super.mouseReleased(event);}
    @Override public boolean mouseDragged(net.minecraft.client.input.MouseButtonEvent event,double dx,double dy){return WebUi.mouse((Screen)(Object)this,0,event.x(),event.y(),event.button())||super.mouseDragged(event,dx,dy);}
    @Override public boolean mouseScrolled(double x,double y,double dx,double dy){return WebUi.wheel((Screen)(Object)this,x,y,dx,dy)||super.mouseScrolled(x,y,dx,dy);}
    @Override public boolean keyReleased(net.minecraft.client.input.KeyEvent event){return WebUi.key((Screen)(Object)this,event,false)||super.keyReleased(event);}
    @Override public boolean charTyped(net.minecraft.client.input.CharacterEvent event){return WebUi.character((Screen)(Object)this,event)||super.charTyped(event);}
}
