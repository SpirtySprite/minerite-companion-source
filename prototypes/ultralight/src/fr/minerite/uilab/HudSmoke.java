package fr.minerite.uilab;
import fr.minerite.companion.api.CompanionApi;
import net.minecraft.client.gui.screens.*;
import kiru.swing.web.*;
import kiru.swing.hud.*;
import java.nio.file.Path;
public final class HudSmoke {
    private static int ticks,worldTicks;
    private static boolean started,done;
    private static String js(String script)throws Exception{var f=WebUi.class.getDeclaredField("view");f.setAccessible(true);return ((kiru.swing.web.UltralightView)f.get(null)).evaluate(script);}
    private static String hud(String script)throws Exception{var f=WebHud.class.getDeclaredField("view");f.setAccessible(true);var view=(kiru.swing.web.UltralightView)f.get(null);if(view==null)throw new AssertionError("HUD renderer not initialized");return view.evaluate(script);}
    private static void capture(CompanionApi api,String name){net.minecraft.client.Screenshot.takeScreenshot(api.client().gameRenderer.mainRenderTarget(),image->{try{image.writeToFile(Path.of(System.getProperty("companion.uilab.root")).resolve("build/ultralight-prototype/"+name+"-"+api.minecraftVersion()+".png"));}catch(Exception e){throw new RuntimeException(e);}finally{image.close();}});}
    public static void initialize(CompanionApi api){net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(client->{if(done||client.gui.overlay()!=null)return;try{
        if(!started){if(!(client.gui.screen() instanceof TitleScreen))return;started=true;}
        ticks++;
        if(ticks==20)client.gui.setScreen(new kiru.swing.modules.AppearanceScreen());
        if(ticks==30){if(!(client.gui.screen() instanceof kiru.swing.modules.AppearanceScreen))throw new AssertionError("Studio was not opened");if(!kiru.swing.modules.PickaxeLibrary.icon(kiru.swing.modules.PickaxeLibrary.entries.getFirst()).isEmpty())throw new AssertionError("Unbound item preview");System.out.println("PICKAXE_MAIN_MENU_CRASH_REGRESSION_PASSED");client.gui.setScreen(new kiru.swing.modules.ZoomScreen());}
        if(ticks==40)js("window.savedSwitch=document.querySelector('[role=switch]');window.savedDetails=document.querySelector('details');savedSwitch.click()");
        if(ticks==46){if(!js("savedSwitch===document.querySelector('[role=switch]')&&savedDetails===document.querySelector('details')").equals("true"))throw new AssertionError("Configuration replaced after toggle");js("savedSwitch.click();var q=document.getElementById('settings-search');q.value='sensibilité';q.dispatchEvent(new Event('input',{bubbles:true}))");}
        if(ticks==50){if(!js("Array.from(document.querySelectorAll('.setting-row')).filter(function(r){return !r.hidden}).length===1").equals("true"))throw new AssertionError("Settings search across collapsed sections: "+js("JSON.stringify({q:settingsQuery,visible:Array.from(document.querySelectorAll('.setting-row')).filter(function(r){return !r.hidden}).map(function(r){return r.textContent})})"));capture(api,"web-settings-simple");js("var n=document.querySelector('[data-number]');window.oldNumber=n.value;n.value='3.25';n.dispatchEvent(new Event('input',{bubbles:true}))");}
        if(ticks==54){if(Math.abs(kiru.swing.modules.SmoothZoom.settings().factor-3.25)>.001)throw new AssertionError("Precise number input not applied");kiru.swing.modules.SmoothZoom.settings().factor=Double.parseDouble(js("window.oldNumber"));kiru.swing.modules.ModuleSettings.save();client.gui.setScreen(new kiru.swing.ui.CompanionSettingsScreen(new kiru.swing.modules.HubScreen()));}
        if(ticks==58){capture(api,"web-settings-overview");System.out.println("SETTINGS_CONTINUITY_SEARCH_PASSED");client.createWorldOpenFlows().openWorld("New World",()->client.stop());}
        if(client.player!=null&&client.level!=null){worldTicks++;
            if(worldTicks==20){client.options.guiScale().set(2);client.resizeGui();client.gui.setScreen(new HudEditor());}
            if(worldTicks==32&&!WebHud.rich(net.minecraft.network.chat.Component.literal("Rareté \ua590")).contains("data-native"))throw new AssertionError("Server rarity glyph not preserved");
            if(worldTicks==40)client.gui.screen().keyPressed(new net.minecraft.client.input.KeyEvent(72,0,0));
            if(worldTicks==45){capture(api,"web-hud-compact");if(!hud("document.querySelectorAll('section').length>=6").equals("true"))throw new AssertionError("Missing HUD panels");if(!hud("Array.from(document.querySelectorAll('section')).every(function(n){return n.scrollHeight<=n.clientHeight+1})").equals("true"))throw new AssertionError("HUD content exceeds panel: "+hud("JSON.stringify(Array.from(document.querySelectorAll('section')).map(function(n){return [n.id,n.clientHeight,n.scrollHeight]}))"));var boxes=new java.util.ArrayList<>(HudLayout.bounds.values());for(int i=0;i<boxes.size();i++)for(int j=i+1;j<boxes.size();j++){var a=boxes.get(i);var b=boxes.get(j);if(a.x()<b.x()+b.width()&&a.x()+a.width()>b.x()&&a.y()<b.y()+b.height()&&a.y()+a.height()>b.y())throw new AssertionError("Automatic HUD panels overlap: "+a+" "+b);}capture(api,"web-hud-compact");client.gui.setScreen(new kiru.swing.modules.AppearanceScreen());}
            if(worldTicks==60){capture(api,"studio-in-world");client.gui.setScreen(null);}
            if(worldTicks==80){var f=WebHud.class.getDeclaredField("failed");f.setAccessible(true);if(f.getBoolean(null))throw new AssertionError("HUD fell back to native renderer");System.out.println("HUD_WORLD_SMOKE_PASSED "+api.minecraftVersion()+" atlas panels, unclipped layout, editor, native icons, studio in world, gameplay");client.gui.setScreen(new Profile());}
            if(worldTicks==200){var samples=Profile.samples.stream().sorted().toList();System.out.println("HUD_CPU_PROFILE samples="+samples.size()+" p50_ms="+samples.get(samples.size()/2)+" p95_ms="+samples.get((int)(samples.size()*.95))+" minecraft_fps="+client.getFps());capture(api,"web-hud-clean");done=true;client.stop();}
        }
        if(ticks>1800)throw new AssertionError("World startup timeout");
    }catch(Throwable failure){done=true;failure.printStackTrace();System.out.println("HUD_WORLD_SMOKE_FAILED");client.stop();}});}
    private static final class Profile extends Screen{
        static final java.util.List<Double> samples=new java.util.ArrayList<>();private int frames;
        Profile(){super(net.minecraft.network.chat.Component.literal("HUD profile"));}
        @Override public void extractRenderState(net.minecraft.client.gui.GuiGraphicsExtractor g,int x,int y,float delta){long start=System.nanoTime();HudLayout.draw(g,true);if(frames++>30)samples.add((System.nanoTime()-start)/1e6);}
        @Override public boolean isPauseScreen(){return false;}
    }
    private HudSmoke(){}
}
