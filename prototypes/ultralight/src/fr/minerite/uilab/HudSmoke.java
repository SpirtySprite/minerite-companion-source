package fr.minerite.uilab;
import fr.minerite.companion.api.CompanionApi;
import net.minecraft.client.gui.screens.*;
import kiru.swing.web.*;
import kiru.swing.hud.*;
import java.nio.file.Path;
public final class HudSmoke {
    private static int ticks,worldTicks;
    private static boolean started,done;
    private static double oldMenuScale,oldHudScale;
    private static kiru.swing.ui.UiOptions.Layout oldLayout;
    private static String stableBounds,stableGeometry;private static long stablePacking;
    private static long packing()throws Exception{var f=WebHud.class.getDeclaredField("packingCalculations");f.setAccessible(true);return f.getLong(null);}
    private static final java.util.Set<String> layoutShapes=new java.util.HashSet<>();
    private static String bounds(){return HudLayout.bounds.toString();}
    private static String js(String script)throws Exception{var f=WebUi.class.getDeclaredField("view");f.setAccessible(true);return ((kiru.swing.web.UltralightView)f.get(null)).evaluate(script);}
    private static String hud(String script)throws Exception{var f=WebHud.class.getDeclaredField("view");f.setAccessible(true);var view=(kiru.swing.web.UltralightView)f.get(null);if(view==null)throw new AssertionError("HUD renderer not initialized");return view.evaluate(script);}
    private static void capture(CompanionApi api,String name){net.minecraft.client.Screenshot.takeScreenshot(api.client().gameRenderer.mainRenderTarget(),image->{try{image.writeToFile(Path.of(System.getProperty("companion.uilab.root")).resolve("build/ultralight-prototype/"+name+"-"+api.minecraftVersion()+".png"));}catch(Exception e){throw new RuntimeException(e);}finally{image.close();}});}
    public static void initialize(CompanionApi api){net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(client->{if(done||client.gui.overlay()!=null)return;try{
        if(!started){if(!(client.gui.screen() instanceof TitleScreen))return;started=true;}
        ticks++;TestWorld.tick(api);
        if(ticks==20)client.gui.setScreen(new kiru.swing.modules.AppearanceScreen());
        if(ticks==30){if(!(client.gui.screen() instanceof kiru.swing.modules.AppearanceScreen))throw new AssertionError("Studio was not opened");if(!kiru.swing.modules.PickaxeLibrary.icon(kiru.swing.modules.PickaxeLibrary.entries.getFirst()).isEmpty())throw new AssertionError("Unbound item preview");System.out.println("PICKAXE_MAIN_MENU_CRASH_REGRESSION_PASSED");client.gui.setScreen(new kiru.swing.modules.ZoomScreen());}
        if(ticks==40)js("window.savedSwitch=document.querySelector('[role=switch]');window.savedDetails=document.querySelector('details');savedSwitch.click()");
        if(ticks==46){if(!js("savedSwitch===document.querySelector('[role=switch]')&&savedDetails===document.querySelector('details')").equals("true"))throw new AssertionError("Configuration replaced after toggle");js("savedSwitch.click();var q=document.getElementById('settings-search');q.value='sensibilité';q.dispatchEvent(new Event('input',{bubbles:true}))");}
        if(ticks==50){if(!js("Array.from(document.querySelectorAll('.setting-row')).filter(function(r){return !r.hidden}).length===1").equals("true"))throw new AssertionError("Settings search across collapsed sections: "+js("JSON.stringify({q:settingsQuery,visible:Array.from(document.querySelectorAll('.setting-row')).filter(function(r){return !r.hidden}).map(function(r){return r.textContent})})"));capture(api,"web-settings-simple");js("var n=document.querySelector('[data-number]');window.oldNumber=n.value;n.value='3.25';n.dispatchEvent(new Event('input',{bubbles:true}))");}
        if(ticks==54){if(Math.abs(kiru.swing.modules.SmoothZoom.settings().factor-3.25)>.001)throw new AssertionError("Precise number input not applied");kiru.swing.modules.SmoothZoom.settings().factor=Double.parseDouble(js("window.oldNumber"));kiru.swing.modules.ModuleSettings.save();client.gui.setScreen(new kiru.swing.ui.CompanionSettingsScreen(new kiru.swing.modules.HubScreen()));}
        if(ticks==58){capture(api,"web-settings-overview");System.out.println("SETTINGS_CONTINUITY_SEARCH_PASSED");oldLayout=kiru.swing.ui.UiOptions.current.layout;oldMenuScale=kiru.swing.ui.UiOptions.current.menuScale;oldHudScale=kiru.swing.ui.UiOptions.current.hudScale;kiru.swing.ui.UiOptions.current.menuScale=1;client.gui.setScreen(new kiru.swing.modules.BlockOverlayScreen());}
        if(ticks==66){if(!js("(function(){var p=document.querySelector('.settings-preview').getBoundingClientRect(),s=document.querySelector('.settings-sections').getBoundingClientRect();return p.left>=s.right||p.bottom<=s.top})()").equals("true"))throw new AssertionError("Block preview overlaps settings");capture(api,"web-block-preview");client.gui.setScreen(new kiru.swing.ui.ThemeGalleryScreen(new kiru.swing.modules.HubScreen(),1));}
        if(ticks==75){if(!js("new Set(Array.from(document.querySelectorAll('.layout-mini')).map(function(n){return n.innerHTML})).size===8").equals("true"))throw new AssertionError("Layout previews are duplicated");capture(api,"web-layout-previews");kiru.swing.ui.UiOptions.current.menuScale=.8;}
        if(ticks==82){var f=WebUi.class.getDeclaredField("view");f.setAccessible(true);var v=(kiru.swing.web.UltralightView)f.get(null);double expected=kiru.swing.ui.UiScaling.menu(client.getWindow().getWidth(),client.gui.screen().width,kiru.swing.ui.UiOptions.current);if(Math.abs(v.scale()-expected)>.01)throw new AssertionError("Menu scale not applied");capture(api,"web-menu-scale-80");kiru.swing.ui.UiOptions.current.menuScale=oldMenuScale;}
        if(ticks>=90&&ticks<154){int at=(ticks-90)/8;if((ticks-90)%8==0){kiru.swing.ui.UiOptions.current.layout=kiru.swing.ui.UiOptions.Layout.values()[at];client.gui.setScreen(new kiru.swing.modules.HubScreen());}if((ticks-90)%8==6){layoutShapes.add(js("JSON.stringify(Array.from(document.querySelectorAll('.workspace,.rail,.module-card,.module-inspector')).slice(0,5).map(function(n){var r=n.getBoundingClientRect();return [n.className,Math.round(r.width),Math.round(r.height)]}))"));capture(api,"web-layout-"+kiru.swing.ui.UiOptions.current.layout.name().toLowerCase());}}
        if(ticks==156){if(layoutShapes.size()!=8)throw new AssertionError("Actual layouts not distinct: "+layoutShapes.size());kiru.swing.ui.UiOptions.current.layout=oldLayout;System.out.println("UI_PREVIEW_SCALE_LAYOUT_PASSED 8 distinct layouts");TestWorld.open(api);}
        if(client.player!=null&&client.level!=null){worldTicks++;
            if(worldTicks==20){client.player.getAbilities().flying=true;client.options.guiScale().set(2);client.resizeGui();client.gui.setScreen(new HudEditor());}
            if(worldTicks==32&&!WebHud.rich(net.minecraft.network.chat.Component.literal("Rareté \ua590")).contains("data-native"))throw new AssertionError("Server rarity glyph not preserved");
            if(worldTicks==40)client.gui.screen().keyPressed(new net.minecraft.client.input.KeyEvent(com.mojang.blaze3d.platform.InputConstants.KEY_H,0,0));
            if(worldTicks==45){capture(api,"web-hud-compact");if(!hud("document.querySelectorAll('section').length>=6").equals("true"))throw new AssertionError("Missing HUD panels");if(!hud("Array.from(document.querySelectorAll('section')).every(function(n){return n.scrollHeight<=n.clientHeight+1})").equals("true"))throw new AssertionError("HUD content exceeds panel: "+hud("JSON.stringify(Array.from(document.querySelectorAll('section')).map(function(n){return [n.id,n.clientHeight,n.scrollHeight]}))"));var boxes=new java.util.ArrayList<>(HudLayout.bounds.values());for(int i=0;i<boxes.size();i++)for(int j=i+1;j<boxes.size();j++){var a=boxes.get(i);var b=boxes.get(j);if(a.x()<b.x()+b.width()&&a.x()+a.width()>b.x()&&a.y()<b.y()+b.height()&&a.y()+a.height()>b.y())throw new AssertionError("Automatic HUD panels overlap: "+a+" "+b);}capture(api,"web-hud-compact");client.gui.setScreen(new kiru.swing.modules.AppearanceScreen());}
            if(worldTicks==60){capture(api,"studio-in-world");client.gui.setScreen(null);}
            if(worldTicks==80){var f=WebHud.class.getDeclaredField("failed");f.setAccessible(true);if(f.getBoolean(null))throw new AssertionError("HUD fell back to native renderer");System.out.println("HUD_WORLD_SMOKE_PASSED "+api.minecraftVersion()+" atlas panels, unclipped layout, editor, native icons, studio in world, gameplay");client.gui.setScreen(new Profile());}
            if(worldTicks==120){stablePacking=packing();stableBounds=bounds();stableGeometry=hud("JSON.stringify(hudGeometry)");hud("window.coordinateNode=document.getElementById('COORDINATES')");}
            if(worldTicks>120&&worldTicks<180){client.player.setPos(client.player.getX()+.37,client.player.getY(),client.player.getZ()+.29);client.player.setYRot(client.player.getYRot()+7);if(!stableBounds.equals(bounds()))throw new AssertionError("HUD bounds moved while walking: "+stableBounds+" -> "+bounds());if(!stableGeometry.equals(hud("JSON.stringify(hudGeometry)")))throw new AssertionError("Walking invalidated HUD geometry");if(!hud("coordinateNode===document.getElementById('COORDINATES')").equals("true"))throw new AssertionError("Coordinate panel remounted");}
            if(worldTicks==182){if(!hud("(function(){var n=document.querySelector('#COORDINATES .coordinate'),old=n.textContent;n.textContent='X -29999999.9   Y -2048.0   Z -29999999.9';var ok=n.scrollHeight<=14&&n.scrollWidth<=n.clientWidth+1;n.textContent=old;return ok})()").equals("true"))throw new AssertionError("Long coordinates wrap or clip");if(packing()!=stablePacking)throw new AssertionError("Walking recalculated unchanged HUD packing");System.out.println("HUD_WALKING_STABILITY_PASSED cached placements="+stablePacking);kiru.swing.ui.UiOptions.current.hudScale=.8;}
            if(worldTicks==194){if(stableBounds.equals(bounds()))throw new AssertionError("HUD scale did not change bounds");capture(api,"web-hud-scale-80");kiru.swing.ui.UiOptions.current.hudScale=oldHudScale;}
            if(worldTicks==220){var samples=Profile.samples.stream().sorted().toList();System.out.println("HUD_CPU_PROFILE samples="+samples.size()+" p50_ms="+samples.get(samples.size()/2)+" p95_ms="+samples.get((int)(samples.size()*.95))+" minecraft_fps="+client.getFps());capture(api,"web-hud-clean");done=true;client.stop();}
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
