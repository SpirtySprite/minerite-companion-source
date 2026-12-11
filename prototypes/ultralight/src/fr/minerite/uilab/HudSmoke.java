package fr.minerite.uilab;
import fr.minerite.companion.api.CompanionApi;
import net.minecraft.client.gui.screens.*;
import kiru.swing.web.*;
import kiru.swing.hud.*;
import java.nio.file.Path;
public final class HudSmoke {
    private static int ticks,worldTicks;
    private static boolean started,done;
    private static String oldStatus,oldStatusPanel;
    private static net.minecraft.world.level.GameType oldMode;
    private static boolean oldPause;
    private static int oldXp;
    private static float oldProgress,oldHealth;
    private static void refreshHud(net.minecraft.client.Minecraft client){client.gui.setScreen(null);WebHud.invalidate();HudLayout.draw(new net.minecraft.client.gui.GuiGraphicsExtractor(client,new net.minecraft.client.renderer.state.gui.GuiRenderState(),0,0),false);}
    private static void restoreStatus(net.minecraft.client.Minecraft client){if(oldStatus==null)return;client.options.pauseOnLostFocus=oldPause;var gson=new com.google.gson.Gson();PlayUiSettings.get().status=gson.fromJson(oldStatus,PlayerStatusSettings.class);HudLayout.settings.statusPanel=gson.fromJson(oldStatusPanel,PanelLayout.class);if(client.player!=null){client.player.experienceLevel=oldXp;client.player.experienceProgress=oldProgress;client.player.setHealth(oldHealth);}if(client.gameMode!=null&&oldMode!=null)client.gameMode.setLocalMode(oldMode);PlayUiSettings.save();HudLayout.save();oldStatus=null;}

    private static double oldMenuScale,oldHudScale;
    private static kiru.swing.ui.UiOptions.Layout oldLayout;
    private static String stableBounds,stableGeometry,placementBefore;private static long stablePacking;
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
            if(worldTicks==16){client.player.getAbilities().flying=true;client.options.guiScale().set(2);client.resizeGui();client.gui.setScreen(new HudEditor());}
            if(worldTicks==21)js("document.querySelector('[data-action=widgets]').click()");
            if(worldTicks==23)js("document.querySelector('[data-action=examples]').click()");
            if(worldTicks==24){placementBefore=new com.google.gson.Gson().toJson(HudLayout.settings);js("document.querySelector('[data-action=arrange]').click()");}
            if(worldTicks==28){if(java.util.Arrays.stream(HudLayout.Widget.values()).anyMatch(w->HudLayout.panel(w).positioned))throw new AssertionError("Automatic placement retained manual positions");assertAutomaticPacking();capture(api,"web-hud-auto-layout");}
            if(worldTicks==30)js("document.querySelector('[data-action=undo-placement]').click()");
            if(worldTicks==32&&!WebHud.rich(net.minecraft.network.chat.Component.literal("Rareté \ua590")).contains("data-native"))throw new AssertionError("Server rarity glyph not preserved");
            if(worldTicks==34&&!placementBefore.equals(new com.google.gson.Gson().toJson(HudLayout.settings)))throw new AssertionError("Undo did not restore the HUD layout");
            if(worldTicks==40)client.gui.screen().keyPressed(new net.minecraft.client.input.KeyEvent(com.mojang.blaze3d.platform.InputConstants.KEY_H,0,0));
            if(worldTicks==45){capture(api,"web-hud-compact");if(!hud("document.querySelectorAll('section').length>=6").equals("true"))throw new AssertionError("Missing HUD panels");if(!hud("Array.from(document.querySelectorAll('section')).every(function(n){return n.scrollHeight<=n.clientHeight+1})").equals("true"))throw new AssertionError("HUD content exceeds panel: "+hud("JSON.stringify(Array.from(document.querySelectorAll('section')).map(function(n){return [n.id,n.clientHeight,n.scrollHeight]}))"));capture(api,"web-hud-compact");client.gui.setScreen(new kiru.swing.modules.AppearanceScreen());}
            if(worldTicks==60){capture(api,"studio-in-world");client.gui.setScreen(null);}
            if(worldTicks==80){var f=WebHud.class.getDeclaredField("failed");f.setAccessible(true);if(f.getBoolean(null))throw new AssertionError("HUD fell back to native renderer");System.out.println("HUD_WORLD_SMOKE_PASSED "+api.minecraftVersion()+" atlas panels, unclipped layout, editor, native icons, studio in world, gameplay");client.gui.setScreen(new Profile());}
            if(worldTicks==120){stablePacking=packing();stableBounds=bounds();stableGeometry=hud("JSON.stringify(hudGeometry)");hud("window.coordinateNode=document.getElementById('COORDINATES')");}
            if(worldTicks>120&&worldTicks<180){client.player.setPos(client.player.getX()+.37,client.player.getY(),client.player.getZ()+.29);client.player.setYRot(client.player.getYRot()+7);if(!stableBounds.equals(bounds()))throw new AssertionError("HUD bounds moved while walking: "+stableBounds+" -> "+bounds());if(!stableGeometry.equals(hud("JSON.stringify(hudGeometry)")))throw new AssertionError("Walking invalidated HUD geometry");if(!hud("coordinateNode===document.getElementById('COORDINATES')").equals("true"))throw new AssertionError("Coordinate panel remounted");}
            if(worldTicks==182){if(!hud("""
                (function(){
                    var row=document.querySelector('#COORDINATES .coordinate'),cells=Array.from(row.children);
                    if (cells.length!==3) return false;
                    var values=['-29999999.9','-2048.0','-29999999.9'];
                    var old=cells.map(function(cell){return cell.lastChild.nodeValue});
                    cells.forEach(function(cell,i){cell.lastChild.nodeValue=values[i]});
                    var fits=row.scrollHeight<=14 && cells.every(function(cell){return cell.scrollWidth<=cell.clientWidth+1});
                    cells.forEach(function(cell,i){cell.lastChild.nodeValue=old[i]});
                    return fits;
                })()
                """).equals("true"))throw new AssertionError("Long coordinates wrap or clip");if(packing()!=stablePacking)throw new AssertionError("Walking recalculated unchanged HUD packing");System.out.println("HUD_WALKING_STABILITY_PASSED cached placements="+stablePacking);kiru.swing.ui.UiOptions.current.hudScale=.8;}
            if(worldTicks==194){if(stableBounds.equals(bounds()))throw new AssertionError("HUD scale did not change bounds");capture(api,"web-hud-scale-80");kiru.swing.ui.UiOptions.current.hudScale=oldHudScale;}
            if(worldTicks==220){var samples=Profile.samples.stream().sorted().toList();System.out.println("HUD_CPU_PROFILE samples="+samples.size()+" p50_ms="+samples.get(samples.size()/2)+" p95_ms="+samples.get((int)(samples.size()*.95))+" minecraft_fps="+client.getFps());capture(api,"web-hud-clean");}
            if(worldTicks==222){oldPause=client.options.pauseOnLostFocus;client.options.pauseOnLostFocus=false;var gson=new com.google.gson.Gson();oldStatus=gson.toJson(PlayUiSettings.get().status);oldStatusPanel=gson.toJson(HudLayout.settings.statusPanel);oldMode=client.gameMode.getPlayerMode();oldXp=client.player.experienceLevel;oldProgress=client.player.experienceProgress;oldHealth=client.player.getHealth();PlayUiSettings.get().status=new PlayerStatusSettings();HudLayout.settings.statusPanel=new PanelLayout();client.gameMode.setLocalMode(net.minecraft.world.level.GameType.SURVIVAL);client.player.experienceLevel=470;client.player.experienceProgress=.6f;client.player.setHealth(14);client.gui.setScreen(null);}
            if(worldTicks==230){refreshHud(client);capture(api,"player-status-new");System.out.println("STATUS_DEBUG active="+PlayerStatusHud.active()+" screen="+client.gui.screen()+" mode="+client.gameMode.getPlayerMode()+" "+hud("document.getElementById('STATUS')?document.getElementById('STATUS').textContent:'missing'"));if(!PlayerStatusHud.active()||!hud("document.querySelectorAll('#STATUS .status-lane').length===4").equals("true"))throw new AssertionError("New status renderer did not show all indicators");capture(api,"player-status-new");PlayerStatusHud.settings().foodVisible=false;PlayerStatusHud.settings().armorVisible=false;}
            if(worldTicks==236){refreshHud(client);if(!hud("document.querySelectorAll('#STATUS .status-lane').length===2&&document.getElementById('STATUS').textContent.indexOf('Faim')===-1").equals("true"))throw new AssertionError("Individual status switches did not apply: active="+PlayerStatusHud.active()+" "+hud("document.getElementById('STATUS')?document.getElementById('STATUS').innerHTML:'missing'"));PlayerStatusHud.settings().hideAll=true;}
            if(worldTicks==242){refreshHud(client);if(!PlayerStatusHud.active()||!hud("document.getElementById('STATUS')===null").equals("true"))throw new AssertionError("Hide-all did not retain vanilla suppression");capture(api,"player-status-hidden");PlayerStatusHud.settings().hideAll=false;}
            if(worldTicks==248){refreshHud(client);if(!hud("document.querySelectorAll('#STATUS .status-lane').length===2").equals("true"))throw new AssertionError("Re-enabling status lost individual choices");client.gui.setScreen(new PlayerStatusScreen());}
            if(worldTicks==254)js("document.querySelector('[data-action=\"group:1\"]').click()");
            if(worldTicks==260){boolean hidden=PlayerStatusHud.settings().hideAll;js("document.querySelector('[data-action=\"row:1:0\"]').click()");WebUi.render(client.gui.screen(),new net.minecraft.client.gui.GuiGraphicsExtractor(client,new net.minecraft.client.renderer.state.gui.GuiRenderState(),0,0));if(PlayerStatusHud.settings().hideAll==hidden)throw new AssertionError("UI action waited for the next Minecraft tick");js("document.querySelector('[data-action=\"row:1:0\"]').click()");WebUi.render(client.gui.screen(),new net.minecraft.client.gui.GuiGraphicsExtractor(client,new net.minecraft.client.renderer.state.gui.GuiRenderState(),0,0));if(PlayerStatusHud.settings().hideAll!=hidden)throw new AssertionError("UI action did not restore its state");capture(api,"player-status-settings");System.out.println("STATUS_AND_RENDER_DISPATCH_PASSED new HUD, individual switches, master hide with vanilla suppression, preserved choices and same-frame actions");}
            if(worldTicks==262){PlayUiSettings.get().status=new PlayerStatusSettings();PlayerStatusHud.settings().layout=PlayerStatusSettings.Layout.FULL;client.gui.setScreen(null);}
            if(worldTicks==272){refreshHud(client);var box=HudLayout.bounds.get(HudLayout.Widget.STATUS);var ui=PlayUiSettings.get();int hotbar=PlayUiGeometry.hotbar(ui.hotbarSize,ui.hotbarGap,false,false,false).height();if(box==null||box.y()+box.height()>client.getWindow().getGuiScaledHeight()-hotbar-2-PlayerStatusHud.settings().offset)throw new AssertionError("Detailed status overlaps hotbar");if(!hud("(function(){var n=document.getElementById('STATUS');return n&&n.scrollHeight<=n.clientHeight+1})()").equals("true"))throw new AssertionError("Detailed status text clipped");capture(api,"player-status-full");System.out.println("DETAILED_STATUS_LAYOUT_PASSED measured height anchored above hotbar");}
            if(worldTicks==278){
                restoreStatus(client);
                if(!Boolean.getBoolean("companion.uilab.disposable")){done=true;client.stop();return;}
                client.gui.setScreen(new HudEditor());
            }
            if(worldTicks==284){
                if(!"true".equals(js("!!document.querySelector('.hud-dock')&&!document.querySelector('.hud-tray')")))
                    throw new AssertionError("HUD tools did not start collapsed");
                capture(api,"hud-dock-web");
                js("document.querySelector('[data-action=widgets]').click()");
            }
            if(worldTicks==288){
                assertBps(false);capture(api,"hud-bps-live-before");
                js("document.querySelector('[data-action=examples]').click()");
            }
            if(worldTicks==294){
                assertBps(true);capture(api,"hud-bps-example");
                js("document.querySelector('[data-action=examples]').click()");
            }
            if(worldTicks==300){
                assertBps(false);capture(api,"hud-bps-live-after");
                System.out.println("HUD_BPS_LIVE_EXAMPLE_LIVE_PASSED bounds="+HudLayout.bounds.get(HudLayout.Widget.BPS));
            }
            if(worldTicks==302){
                capture(api,"hud-picker-web");
                js("document.querySelector('[data-action=\"widget:"+HudLayout.Widget.FPS.ordinal()+"\"]').click()");
            }
            if(worldTicks==306){
                if(!"true".equals(js("!!document.querySelector('[data-field=scale]')&&!!document.querySelector('[data-field=opacity]')")))
                    throw new AssertionError("Selecting FPS did not open its adjustment tray");
                js("var range=document.querySelector('[data-field=scale]');range.value=85;range.dispatchEvent(new Event('input',{bubbles:true}))");
            }
            if(worldTicks==311){
                if(Math.abs(HudLayout.settings.fps.scale-.85)>.001)throw new AssertionError("Web scale slider did not change FPS");
                capture(api,"hud-adjust-web");
                js("document.querySelector('[data-action=back]').click()");
            }
            if(worldTicks==315){
                if(client.gui.screen()!=null)throw new AssertionError("Web Terminer did not return to game");
                kiru.swing.ui.UiOptions.current.webUi=false;
                client.gui.setScreen(new HudEditor());
            }
            if(worldTicks==319){
                capture(api,"hud-dock-native");
                clickNative(client.gui.screen(),"Panneaux");
            }
            if(worldTicks==323){
                capture(api,"hud-picker-native");
                clickNative(client.gui.screen(),"FPS");
            }
            if(worldTicks==327){
                clickNative(client.gui.screen(),"Taille +");
                if(Math.abs(HudLayout.settings.fps.scale-.90)>.001)throw new AssertionError("Native resize control did not change FPS");
            }
            if(worldTicks==331){
                capture(api,"hud-adjust-native");
                clickNative(client.gui.screen(),"Terminer");
                if(client.gui.screen()!=null)throw new AssertionError("Native Terminer did not return to game");
                System.out.println("HUD_DOCK_INTERACTIONS_PASSED web/native collapsed dock, panel picker, contextual adjustments, scale and exit");
                done=true;client.stop();
            }
        }
        if(ticks>1800)throw new AssertionError("World startup timeout");
    }catch(Throwable failure){restoreStatus(client);done=true;failure.printStackTrace();System.out.println("HUD_WORLD_SMOKE_FAILED");client.stop();}});}
    private static void assertBps(boolean examples) throws Exception {
        String value = examples ? "128.5" : String.format(java.util.Locale.ROOT, "%.1f", MiningRateHud.average());
        String blocks = String.valueOf(examples ? 3855 : MiningRateHud.blocks());
        String observed = hud("document.querySelector('#BPS .telemetry-metric strong').textContent+'|'+document.querySelector('#BPS .telemetry-detail').textContent.replace(/[^0-9]/g,'')");
        if(!observed.equals(value+"|"+blocks+"30"))throw new AssertionError("Mixed BPS value/window: "+observed);
    }

    private static void clickNative(Screen screen,String title){
        for(var child:screen.children()) if(child instanceof net.minecraft.client.gui.components.AbstractWidget button
                &&button.visible&&button.active&&title.equals(button.getMessage().getString())){
            var input=new net.minecraft.client.input.MouseButtonInfo(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT,0);
            if(screen.mouseClicked(new net.minecraft.client.input.MouseButtonEvent(button.getX()+button.getWidth()/2.0,button.getY()+button.getHeight()/2.0,input),false))return;
        }
        throw new AssertionError("Native HUD control unavailable: "+title);
    }

    private static void assertAutomaticPacking(){
        var panels = java.util.List.copyOf(HudLayout.bounds.entrySet());
        if (panels.size() < 6) throw new AssertionError("Automatic packing did not draw the full preview");
        for (int first = 0; first < panels.size(); first++) {
            for (int second = first + 1; second < panels.size(); second++) {
                var a = panels.get(first);
                var b = panels.get(second);
                if (HudPacking.overlaps(a.getValue(), b.getValue(), 0))
                    throw new AssertionError("Automatic HUD panels overlap: " + a + " " + b);
            }
        }
    }
    private static final class Profile extends Screen{
        static final java.util.List<Double> samples=new java.util.ArrayList<>();private int frames;
        Profile(){super(net.minecraft.network.chat.Component.literal("HUD profile"));}
        @Override public void extractRenderState(net.minecraft.client.gui.GuiGraphicsExtractor g,int x,int y,float delta){long start=System.nanoTime();HudLayout.draw(g,true);if(frames++>30)samples.add((System.nanoTime()-start)/1e6);}
        @Override public boolean isPauseScreen(){return false;}
    }
    private HudSmoke(){}
}
