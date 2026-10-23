package fr.minerite.uilab;
import fr.minerite.companion.api.CompanionApi;
import kiru.swing.web.WebUi;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.input.*;

public final class UiInteractionSmoke {
    private static int ticks;
    private static boolean finished;
    private static Screen hub;
    private static double oldMenuScale,oldOpacity,afterDown,dragX,dragY,dragWidth,startValue;
    private static String slider;
    private static String metrics;
    private static String js(String text)throws Exception{var field=WebUi.class.getDeclaredField("view");field.setAccessible(true);return ((kiru.swing.web.UltralightView)field.get(null)).evaluate(text);}
    private static double[] point(Screen screen,String selector,double fraction)throws Exception{String key=new com.google.gson.Gson().toJson(selector);String[] p=js("(function(){var e=document.querySelector("+key+");e.scrollIntoView({block:'center',behavior:'instant'});var r=e.getBoundingClientRect();return (r.left+r.width*"+fraction+")/innerWidth+','+(r.top+r.height/2)/innerHeight+','+r.width/innerWidth})()").split(",");return new double[]{Double.parseDouble(p[0])*screen.width,Double.parseDouble(p[1])*screen.height,Double.parseDouble(p[2])*screen.width};}
    private static MouseButtonEvent event(double x,double y){return new MouseButtonEvent(x,y,new MouseButtonInfo(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT,0));}
    private static void click(Screen screen,String selector)throws Exception{var p=point(screen,selector,.5);screen.mouseMoved(p[0],p[1]);screen.mouseClicked(event(p[0],p[1]),false);screen.mouseReleased(event(p[0],p[1]));}
    public static void initialize(CompanionApi api){oldMenuScale=kiru.swing.ui.UiOptions.current.menuScale;kiru.swing.ui.UiOptions.current.menuScale=.8;oldOpacity=kiru.swing.ui.UiOptions.current.opacity;net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(client->{if(finished||client.gui.overlay()!=null||ticks==0&&!(client.gui.screen() instanceof TitleScreen))return;try{
        ticks++;if(!WebUi.enabled())throw new AssertionError("Web interface disabled");
        if(ticks==20){client.gui.setScreen(new kiru.swing.modules.HubScreen());hub=client.gui.screen();}
        if(ticks==30){js("document.querySelector('.scroll').scrollTop=0");var p=point(hub,".scroll",.6);hub.mouseMoved(p[0],p[1]);hub.mouseScrolled(p[0],p[1],0,-3);}
        if(ticks==36){afterDown=Double.parseDouble(js("document.querySelector('.scroll').scrollTop"));if(afterDown<=0)throw new AssertionError("Wheel down moved upward or did not scroll");var p=point(hub,".scroll",.6);hub.mouseScrolled(p[0],p[1],0,2);}
        if(ticks==42){if(Double.parseDouble(js("document.querySelector('.scroll').scrollTop"))>=afterDown)throw new AssertionError("Wheel up did not scroll upward");client.gui.setScreen(new kiru.swing.ui.CompanionSettingsScreen(hub));}
        if(ticks==50)click(client.gui.screen(),"[data-action='group:2']");
        if(ticks==56){String id=js("current.rows.find(function(r){return r.label.indexOf('Opacité des fenêtres')!==-1}).id");slider="[data-field='"+id+"']";var p=point(client.gui.screen(),slider,.2);dragX=p[0]-.2*p[2];dragWidth=p[2];dragY=p[1];js("window.dragNode=document.querySelector("+new com.google.gson.Gson().toJson(slider)+")");client.gui.screen().mouseMoved(p[0],p[1]);client.gui.screen().mouseClicked(event(p[0],p[1]),false);startValue=Double.parseDouble(js("window.dragNode.value"));}
        if(ticks>56&&ticks<=86){double x=dragX+dragWidth*(.2+.6*(ticks-56)/30.0);var screen=client.gui.screen();screen.mouseMoved(x,dragY);screen.mouseDragged(event(x,dragY),dragWidth*.02,0);if(!screen.isDragging())throw new AssertionError("Minecraft lost held mouse button");if(!js("window.dragNode===document.querySelector("+new com.google.gson.Gson().toJson(slider)+")").equals("true"))throw new AssertionError("Active slider node replaced during drag");}
        if(ticks==87){if(Double.parseDouble(js("window.dragNode.value"))<=startValue+30)throw new AssertionError("Held slider stopped updating");client.gui.screen().mouseReleased(event(dragX+dragWidth*.8,dragY));if(client.gui.screen().isDragging())throw new AssertionError("Mouse remained captured after release");}
        if(ticks==93){if(kiru.swing.ui.UiOptions.current.opacity<.65)throw new AssertionError("Dragged value not saved");kiru.swing.ui.UiOptions.current.opacity=oldOpacity;kiru.swing.ui.InterfaceTheme.save();client.gui.setScreen(hub);}
        if(ticks==104)net.minecraft.client.Screenshot.takeScreenshot(client.gameRenderer.mainRenderTarget(),image->{try{image.writeToFile(java.nio.file.Path.of(System.getProperty("companion.uilab.root")).resolve("build/ultralight-prototype/web-modules-polish-"+api.minecraftVersion()+".png"));}catch(Exception failure){throw new RuntimeException(failure);}finally{image.close();}});
        if(ticks==105){var p=point(hub,".heading",.5);hub.mouseMoved(p[0],p[1]);WebUi.measure();}
        if(ticks==145){metrics=WebUi.measured();client.gui.setScreen(new kiru.swing.appearance.ColourPickerScreen(hub,"72A7F7",value->{}));}
        if(ticks==155){var p=point(client.gui.screen(),"[data-colour=hue]",.2);dragX=p[0]-.2*p[2];dragY=p[1];dragWidth=p[2];js("window.hueNode=document.querySelector('[data-colour=hue]')");client.gui.screen().mouseClicked(event(p[0],p[1]),false);}
        if(ticks>155&&ticks<=175){double x=dragX+dragWidth*(.2+.6*(ticks-155)/20.0);client.gui.screen().mouseMoved(x,dragY);client.gui.screen().mouseDragged(event(x,dragY),dragWidth*.03,0);if(!js("window.hueNode===document.querySelector('[data-colour=hue]')").equals("true"))throw new AssertionError("Hue slider replaced while held");}
        if(ticks==176)client.gui.screen().mouseReleased(event(dragX+dragWidth*.8,dragY));
        if(ticks==182){if(Double.parseDouble(js("current.hue"))<.7)throw new AssertionError("Hue drag not applied");var p=point(client.gui.screen(),"[data-sv]",.2);dragX=p[0]-.2*p[2];dragY=p[1];dragWidth=p[2];client.gui.screen().mouseClicked(event(p[0],p[1]),false);}
        if(ticks>182&&ticks<=202){double x=dragX+dragWidth*(.2+.6*(ticks-182)/20.0);client.gui.screen().mouseMoved(x,dragY);client.gui.screen().mouseDragged(event(x,dragY),dragWidth*.03,0);}
        if(ticks==203)client.gui.screen().mouseReleased(event(dragX+dragWidth*1.2,dragY));
        if(ticks==210){if(Double.parseDouble(js("current.saturation"))<.7)throw new AssertionError("Saturation drag not applied");if(client.gui.screen().isDragging())throw new AssertionError("Colour drag remained captured outside control");kiru.swing.ui.UiOptions.current.menuScale=oldMenuScale;kiru.swing.ui.InterfaceTheme.save();System.out.println("UI_INTERACTIONS_PASSED "+api.minecraftVersion()+" wheel directions, held appearance slider, stable DOM, capture release, persistence, held hue and saturation, release outside control; idle "+metrics);finished=true;client.stop();}
    }catch(Throwable failure){finished=true;kiru.swing.ui.UiOptions.current.menuScale=oldMenuScale;kiru.swing.ui.UiOptions.current.opacity=oldOpacity;kiru.swing.ui.InterfaceTheme.save();failure.printStackTrace();System.out.println("UI_INTERACTIONS_FAILED");client.stop();}});}
    private UiInteractionSmoke(){}
}
