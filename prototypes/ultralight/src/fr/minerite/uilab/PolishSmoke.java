package fr.minerite.uilab;
import fr.minerite.companion.api.CompanionApi;
import kiru.swing.web.WebUi;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.input.*;
import com.mojang.blaze3d.platform.InputConstants;
import java.nio.file.Path;
public final class PolishSmoke {
    private static int ticks,worldTicks;private static boolean started,done;private static String chosen,oldModel;private static float yaw;private static double dragX,dragY;private static net.minecraft.client.KeyMapping binding;
    private static kiru.swing.menus.InventoryButtonSettings.Shortcut iconButton=new kiru.swing.menus.InventoryButtonSettings.Shortcut();
    private static String js(String s)throws Exception{var f=WebUi.class.getDeclaredField("view");f.setAccessible(true);return ((kiru.swing.web.UltralightView)f.get(null)).evaluate(s);}
    private static void require(boolean b,String s){if(!b)throw new AssertionError(s);}
    private static void capture(CompanionApi api,String name){net.minecraft.client.Screenshot.takeScreenshot(api.client().gameRenderer.mainRenderTarget(),image->{try{image.writeToFile(Path.of(System.getProperty("companion.uilab.root")).resolve("build/ultralight-prototype/polish-"+name+"-"+api.minecraftVersion()+".png"));}catch(Exception e){throw new RuntimeException(e);}finally{image.close();}});}
    private static double[] point(Screen screen,String selector)throws Exception{var v=js("(function(){var r=document.querySelector("+new com.google.gson.Gson().toJson(selector)+").getBoundingClientRect();return (r.left+r.width/2)/innerWidth+','+(r.top+r.height/2)/innerHeight})()").split(",");return new double[]{Double.parseDouble(v[0])*screen.width,Double.parseDouble(v[1])*screen.height};}
    private static MouseButtonEvent event(double x,double y){return new MouseButtonEvent(x,y,new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT,0));}
    private static void click(Screen screen,String selector)throws Exception{var p=point(screen,selector);screen.mouseMoved(p[0],p[1]);screen.mouseClicked(event(p[0],p[1]),false);screen.mouseReleased(event(p[0],p[1]));}
    private static void kind(String kind)throws Exception{require(js("current.kind").equals(kind),"Unexpected page: "+js("current.kind"));}
    public static void initialize(CompanionApi api){net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(client->{if(done||client.gui.overlay()!=null)return;try{
        if(!started){if(!(client.gui.screen() instanceof TitleScreen))return;started=true;oldModel=kiru.swing.modules.ModuleSettings.data.appearance.model;}
        ticks++;TestWorld.tick(api);
        if(ticks==20)client.gui.setScreen(new kiru.swing.modules.AppearanceScreen());
        if(ticks==30){kind("studio");require(js("document.querySelectorAll('[data-surface]').length===1").equals("true"),"Missing studio stage");capture(api,"studio-menu");js("var q=document.getElementById('search');q.value='astral';q.dispatchEvent(new Event('input',{bubbles:true}))");}
        if(ticks==36){require(Integer.parseInt(js("current.total"))>0&&Integer.parseInt(js("current.total"))<10,"Studio search not applied");chosen=js("current.items[0].id");click(client.gui.screen(),".model-tile");}
        if(ticks==42){require(kiru.swing.modules.ModuleSettings.data.appearance.model.equals(chosen),"Studio selection not saved");click(client.gui.screen(),"[data-action=enlarge]");}
        if(ticks==48){require(js("current.fullscreen").equals("true"),"Full studio did not open");client.gui.setScreen(new kiru.swing.modules.KeybindScreen());}
        if(ticks==56){kind("collection");binding=java.util.Arrays.stream(client.options.keyMappings).filter(k->k.getName().startsWith("key.kiru.")).findFirst().orElseThrow();js("document.querySelector('[data-action=\"bind:"+binding.getName()+"\"]').click()");}
        if(ticks==61)client.gui.screen().keyPressed(new KeyEvent(InputConstants.KEY_SPACE,0,0));
        if(ticks==65){require(binding.getTranslatedKeyMessage().getString().toLowerCase().contains("space")||binding.getTranslatedKeyMessage().getString().toLowerCase().contains("espace"),"Key capture failed");binding.setKey(binding.getDefaultKey());net.minecraft.client.KeyMapping.resetMapping();capture(api,"shortcuts");client.gui.setScreen(new kiru.swing.craft.StorageScreen(null));}
        if(ticks==74){kind("collection");capture(api,"storage");client.gui.setScreen(new kiru.swing.stats.StatsScreen());}
        if(ticks==82){kind("collection");require(js("document.querySelectorAll('.metric-tile').length===3").equals("true"),"Missing session metrics");capture(api,"sessions");client.gui.setScreen(new kiru.swing.stats.DropRatesScreen(null,null));}
        if(ticks==90){kind("collection");capture(api,"rates");client.gui.setScreen(new kiru.swing.appearance.OreAppearanceScreen());}
        if(ticks==98){kind("collection");capture(api,"ores-menu");client.gui.setScreen(new kiru.swing.menus.InventoryIconPickerScreen(null,iconButton));}
        if(ticks==106){kind("collection");click(client.gui.screen(),"[data-action='choose:0']");}
        if(ticks==112){require(iconButton.icon.equals("ui:pickaxe"),"Icon selection failed");client.gui.setScreen(new kiru.swing.menus.InventoryButtonEditorScreen(null));}
        if(ticks==120){kind("inventoryeditor");require(js("getComputedStyle(document.querySelector('.editor-inspector')).backgroundColor").equals("rgb(17, 23, 32)"),"Editor tools lack opaque surface");capture(api,"inventory-editor");System.out.println("POLISH_MENUS_PASSED studio search, model selection, full preview, native key capture, storage, sessions, rates, ore workshop, icon selection and inventory editor");TestWorld.open(api);}
        if(client.level!=null&&client.player!=null){worldTicks++;
            if(worldTicks==20){client.player.getAbilities().flying=true;client.options.guiScale().set(2);client.resizeGui();client.gui.setScreen(new kiru.swing.modules.AppearanceScreen());}
            if(worldTicks==30){kind("studio");var p=point(client.gui.screen(),"[data-surface]");dragX=p[0];dragY=p[1];var f=kiru.swing.modules.AppearanceScreen.class.getDeclaredField("orbit");f.setAccessible(true);yaw=((kiru.swing.modules.PreviewOrbit)f.get(client.gui.screen())).yaw;client.gui.screen().mouseClicked(event(dragX,dragY),false);}
            if(worldTicks>30&&worldTicks<40){client.gui.screen().mouseMoved(dragX+(worldTicks-30)*3,dragY);client.gui.screen().mouseDragged(event(dragX+(worldTicks-30)*3,dragY),3,0);}
            if(worldTicks==40){client.gui.screen().mouseReleased(event(dragX+30,dragY));var f=kiru.swing.modules.AppearanceScreen.class.getDeclaredField("orbit");f.setAccessible(true);var orbit=(kiru.swing.modules.PreviewOrbit)f.get(client.gui.screen());require(Math.abs(orbit.yaw-yaw)>10,"Studio orbit drag failed");client.gui.screen().mouseScrolled(dragX,dragY,0,2);require(orbit.zoom>1,"Studio zoom failed");require(!client.gui.screen().isDragging(),"Studio did not release mouse");capture(api,"studio-world");client.gui.setScreen(new kiru.swing.hud.HudEditor());}
            if(worldTicks==50){kind("hudeditor");require(js("current.hidden===false").equals("true"),"HUD controls unexpectedly hidden");System.out.println("EDITOR_SURFACE "+js("getComputedStyle(document.querySelector('.editor-inspector')).backgroundColor"));capture(api,"hud-editor");client.gui.screen().keyPressed(new KeyEvent(InputConstants.KEY_H,0,0));}
            if(worldTicks==56){require(js("current.hidden===true&&document.querySelector('.editor-inspector')===null&&document.querySelector('.editor-top')===null").equals("true"),"HUD hide shortcut failed");capture(api,"hud-hidden");var b=kiru.swing.hud.HudLayout.bounds.get(kiru.swing.hud.HudLayout.Widget.SESSION);dragX=b.x()+15;dragY=b.y()+15;client.gui.screen().mouseClicked(event(dragX,dragY),false);}
            if(worldTicks>56&&worldTicks<62){client.gui.screen().mouseMoved(dragX+(worldTicks-56)*4,dragY);client.gui.screen().mouseDragged(event(dragX+(worldTicks-56)*4,dragY),4,0);}
            if(worldTicks==62){client.gui.screen().mouseReleased(event(dragX+24,dragY));require(kiru.swing.hud.HudLayout.settings.session.positioned,"HUD drag did not save a position");client.gui.screen().keyPressed(new KeyEvent(InputConstants.KEY_H,0,0));}
            if(worldTicks==68){require(js("current.hidden===false").equals("true"),"HUD controls did not return");click(client.gui.screen(),"[data-action='widget:1']");}
            if(worldTicks==74){require(js("current.selected===1").equals("true"),"HUD panel selector failed");require(js("document.querySelector('.editor-inspector').scrollHeight>0").equals("true"),"HUD inspector missing");client.gui.setScreen(new kiru.swing.appearance.OreAppearanceScreen());}
            if(worldTicks==84){kind("collection");require(Integer.parseInt(js("current.entries.length"))>0,"Ore workshop did not populate");capture(api,"ores-world");click(client.gui.screen(),".collection-entry");}
            if(worldTicks==92){kind("settings");require(js("current.preview.type").equals("ore"),"Ore style preview missing");capture(api,"ore-style");kiru.swing.modules.ModuleSettings.selectModel(oldModel);kiru.swing.modules.ModuleSettings.save();System.out.println("POLISH_WORLD_PASSED native mouse drag and zoom, HUD shortcuts, direct drag, panel selector, ore workshop and texture editor");done=true;client.stop();}
        }
        if(ticks>1800)throw new AssertionError("Polish smoke timed out");
    }catch(Throwable e){done=true;e.printStackTrace();System.out.println("POLISH_SMOKE_FAILED");client.stop();}});}
    private PolishSmoke(){}
}
