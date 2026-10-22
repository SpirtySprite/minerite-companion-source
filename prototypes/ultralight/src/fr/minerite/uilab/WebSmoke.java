package fr.minerite.uilab;

import fr.minerite.companion.api.CompanionApi;
import kiru.swing.web.WebUi;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.*;
import java.nio.file.*;

public final class WebSmoke {
    private static int ticks;
    private static Screen home,hub,settings;
    private static boolean finished;
    private static String script(String text)throws Exception{var field=WebUi.class.getDeclaredField("view");field.setAccessible(true);return ((kiru.swing.web.UltralightView)field.get(null)).evaluate(text);}
    private static void click(CompanionApi api,String selector)throws Exception{String encoded=new com.google.gson.Gson().toJson(selector);String[] position=script("(function(){var e=document.querySelector("+encoded+");e.scrollIntoView({block:'center'});var r=e.getBoundingClientRect();return (r.left+r.width/2)/innerWidth+','+(r.top+r.height/2)/innerHeight})()").split(",");var screen=api.client().gui.screen();double x=Double.parseDouble(position[0])*screen.width,y=Double.parseDouble(position[1])*screen.height;var event=new net.minecraft.client.input.MouseButtonEvent(x,y,new net.minecraft.client.input.MouseButtonInfo(0,0));screen.mouseMoved(x,y);if(!screen.mouseClicked(event,false))throw new AssertionError("Click not routed: "+selector);screen.mouseReleased(event);}
    private static void screenshot(CompanionApi api,String name){Screenshot.takeScreenshot(api.client().gameRenderer.mainRenderTarget(),image->{try{image.writeToFile(Path.of(System.getProperty("companion.uilab.root")).resolve("build/ultralight-prototype/web-"+name+"-"+api.minecraftVersion()+".png"));}catch(Exception failure){throw new RuntimeException(failure);}finally{image.close();}});}
    public static void initialize(CompanionApi api){if(!Boolean.getBoolean("companion.web.smoke"))return;net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(client->{if(finished||client.gui.overlay()!=null||!(client.gui.screen() instanceof TitleScreen)&&ticks==0)return;try{ticks++;if(!WebUi.enabled())throw new AssertionError("Web renderer disabled");
        if(ticks==25){home=client.gui.screen();if(Boolean.getBoolean("companion.web.bundledSmoke")&&!System.getProperty("companion.web.sdk").contains("config"))throw new AssertionError("Bundled runtime not used");if(!script("current.kind").equals("home"))throw new AssertionError("Home not rendered");screenshot(api,"home");script("document.querySelector('[data-action=modules]').click()");}
        if(ticks==35){hub=client.gui.screen();if(!(hub instanceof kiru.swing.modules.HubScreen)||!script("current.kind").equals("modules"))throw new AssertionError("Hub missing");screenshot(api,"modules");script("document.querySelector('[data-action=\"open:zoom\"]').click()");}
        if(ticks==45){settings=client.gui.screen();if(!(settings instanceof kiru.swing.modules.ZoomScreen)||!script("current.kind").equals("settings"))throw new AssertionError("Zoom settings missing");screenshot(api,"settings");script("var toggle=document.querySelector('[role=switch]');window.before=toggle.getAttribute('aria-checked');toggle.click()");}
        if(ticks==50){if(script("document.querySelector('[role=switch]').getAttribute('aria-checked')===window.before").equals("true"))throw new AssertionError("Toggle not updated");script("document.querySelector('[role=switch]').click()");}
        if(ticks==55){script("var range=document.querySelector('input[type=range]');window.rangeOld=range.value;range.value=range.max;range.dispatchEvent(new Event('input',{bubbles:true}))");}
        if(ticks==60){if(!script("document.querySelector('input[type=range]').value===document.querySelector('input[type=range]').max").equals("true"))throw new AssertionError("Slider not saved");script("var r=document.querySelector('input[type=range]');r.value=window.rangeOld;r.dispatchEvent(new Event('input',{bubbles:true}))");}
        if(ticks==65)client.gui.setScreen(home);
        if(ticks==70)script("document.querySelector('[data-action=\"native:0\"]').click()");
        if(ticks==75){System.out.println("WEB_SCREEN_AT_75="+client.gui.screen().getClass().getName());if(client.gui.screen().getClass().getSimpleName().contains("Safety")){for(var child:client.gui.screen().children())if(child instanceof net.minecraft.client.gui.components.Button b&&b.active){b.onPress(new net.minecraft.client.input.MouseButtonEvent(0,0,new net.minecraft.client.input.MouseButtonInfo(0,0)));break;}}}if(ticks==80){if(!(client.gui.screen() instanceof kiru.swing.front.CompanionServersScreen)||!script("current.kind").equals("servers"))throw new AssertionError("Servers missing: "+client.gui.screen().getClass()+" web="+script("current.kind"));screenshot(api,"servers");script("document.querySelector('[data-action=back]').click()");}
        if(ticks==90){if(client.gui.screen()!=home||!script("current.kind").equals("home"))throw new AssertionError("Return to home");client.gui.setScreen(hub);}
        if(ticks==95){script("var q=document.getElementById('search');q.focus();q.value='zoom';q.dispatchEvent(new Event('input',{bubbles:true}))");}
        if(ticks==100){if(!script("current.cards.length===1&&current.cards[0].id==='zoom'").equals("true"))throw new AssertionError("Search model");script("var q=document.getElementById('search');q.value='';q.dispatchEvent(new Event('input',{bubbles:true}))");}
        if(ticks==105){client.gui.setScreen(new kiru.swing.ui.CompanionSettingsScreen(hub));}
        if(ticks==115){screenshot(api,"preferences");if(!script("current.kind").equals("settings"))throw new AssertionError("Companion settings");client.gui.setScreen(new kiru.swing.wiki.WikiScreen(home));}
        if(ticks==125){if(!script("current.kind==='library'&&current.cards.length>0&&current.sections.length>0").equals("true"))throw new AssertionError("Wiki content");screenshot(api,"wiki");click(api,"[data-action='category:prestiges']");}
        if(ticks==130){if(!script("current.cards.every(function(c){return c.label.toLowerCase().indexOf('prestige')!==-1})").equals("true"))throw new AssertionError("Wiki category");client.gui.setScreen(new kiru.swing.ui.ThemeGalleryScreen(home));}
        if(ticks==140){if(!script("current.kind==='gallery'&&current.cards.length===10").equals("true"))throw new AssertionError("Theme gallery");screenshot(api,"gallery");click(api,"[data-action='tab:1']");}
        if(ticks==145){if(!script("current.cards.length===8").equals("true"))throw new AssertionError("Layout gallery");client.gui.setScreen(new kiru.swing.craft.CraftScreen());}
        if(ticks==155){if(!script("current.kind==='calculator'&&current.materials.length>0").equals("true"))throw new AssertionError("Craft materials");screenshot(api,"calculator");client.gui.setScreen(new kiru.swing.ui.FirstLaunchScreen(home));}
        if(ticks==165){if(!script("current.kind==='setup'&&current.step===0").equals("true"))throw new AssertionError("First launch");screenshot(api,"setup");click(api,"[data-action='next']");}
        if(ticks==170){if(!script("current.step===1&&current.cards.length===3").equals("true"))throw new AssertionError("HUD setup");client.gui.screen().onClose();client.gui.setScreen(hub);}
        if(ticks==180){if(!script("current.kind==='modules'").equals("true"))throw new AssertionError("Return from setup");}
        if(ticks==185){click(api,"#search");for(int codepoint:"zoom".codePoints().toArray())if(!client.gui.screen().charTyped(new net.minecraft.client.input.CharacterEvent(codepoint)))throw new AssertionError("Text routing");}
        if(ticks==190){if(!script("current.cards.length===1&&current.cards[0].id==='zoom'").equals("true"))throw new AssertionError("Native input search");click(api,"[data-action='open:zoom']");}
        if(ticks==195){if(!(client.gui.screen() instanceof kiru.swing.modules.ZoomScreen))throw new AssertionError("Native mouse settings navigation");client.gui.setScreen(new kiru.swing.appearance.ColourPickerScreen(hub,"72A7F7",value->{}));}
        if(ticks==205){if(!script("current.kind==='colour'").equals("true"))throw new AssertionError("Colour picker");screenshot(api,"colour");script("send('hue','0.25')");}
        if(ticks==210){if(!script("current.hue===0.25").equals("true"))throw new AssertionError("Colour change");finished=true;System.out.println("ULTRALIGHT_WEB_SMOKE_PASSED "+api.minecraftVersion()+" home, hub, settings, toggle, slider, search, servers, wiki, gallery, calculator, setup, native mouse and text routing");client.stop();}
    }catch(Throwable failure){finished=true;failure.printStackTrace();System.out.println("ULTRALIGHT_WEB_SMOKE_FAILED");client.stop();}});}
    private WebSmoke(){}
}
