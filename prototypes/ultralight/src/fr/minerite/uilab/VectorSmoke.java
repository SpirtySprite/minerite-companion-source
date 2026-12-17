package fr.minerite.uilab;

import fr.minerite.companion.api.CompanionApi;
import kiru.swing.modules.*;
import kiru.swing.ui.*;
import kiru.swing.hud.*;
import kiru.swing.web.WebUi;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import java.nio.file.*;
import java.util.concurrent.CompletableFuture;

/** Disposable 26.2 run: real rendering, native fallback, bridge and mining behavior. */
public final class VectorSmoke {
    private static int age,total,phase;
    private static boolean done;
    private static Path output;
    private static CompletableFuture<Void> fixture;
    private static double beforeX;
    private static String moduleSnapshot,hudSnapshot;
    private static String hudEvaluate(String script)throws Exception{
        var field=kiru.swing.web.WebHud.class.getDeclaredField("view");field.setAccessible(true);
        return ((kiru.swing.web.UltralightView)field.get(null)).evaluate(script);
    }
    private static String evaluate(String script)throws Exception{
        var field=WebUi.class.getDeclaredField("view");field.setAccessible(true);
        return ((kiru.swing.web.UltralightView)field.get(null)).evaluate(script);
    }
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    private static void capture(Minecraft mc,String name){
        Screenshot.takeScreenshot(mc.gameRenderer.mainRenderTarget(),image->{try{image.writeToFile(output.resolve(name+".png"));}catch(Exception failure){throw new IllegalStateException(failure);}finally{image.close();}});
        System.out.println("VECTOR_CAPTURE "+name+" "+mc.getWindow().getWidth()+"x"+mc.getWindow().getHeight()+" screen="+mc.gui.screen().getClass().getSimpleName());
    }
    private static void next(){phase++;age=0;}
    public static void initialize(CompanionApi api){
        output=Path.of(System.getProperty("companion.uilab.root")).resolve("build/vector-design/game-"+api.minecraftVersion()+"-"+api.client().getWindow().getWidth());
        try{
            Files.createDirectories(output);
            Files.deleteIfExists(output.resolve("passed.txt"));Files.deleteIfExists(output.resolve("failure.txt"));
            var worker=RemoteModules.class.getDeclaredField("worker");worker.setAccessible(true);((java.util.concurrent.ScheduledExecutorService)worker.get(null)).shutdownNow();
            var disabled=RemoteModules.class.getDeclaredField("disabled");disabled.setAccessible(true);disabled.set(null,java.util.Map.of());
        }catch(Exception failure){throw new IllegalStateException(failure);}
        ModuleSettings.data.setupVersion=1;
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(mc->{
            if(done)return;
            try{
                if(++total>3600)throw new AssertionError("Timed out at phase "+phase+" "+AutoMining.status());
                if(mc.gui.overlay()!=null)return;
                age++;
                if(phase==0){
                    if(!(mc.gui.screen() instanceof TitleScreen)){mc.gui.setScreen(new TitleScreen());return;}
                    if(age<15)return;
                    capture(mc,"00-main-menu");
                    moduleSnapshot=new com.google.gson.Gson().toJson(ModuleSettings.data);hudSnapshot=new com.google.gson.Gson().toJson(HudLayout.settings);
                    UiOptions.current.layout=UiOptions.Layout.STANDARD;UiOptions.current.hudScaling=UiOptions.ScaleMode.FIXED;UiOptions.current.hudScale=1;mc.options.guiScale().set(2);mc.resizeGui();
                    mc.gui.setScreen(new HubScreen());next();
                }else if(phase==1&&age>35){
                    check(WebUi.active(mc.gui.screen()),"Embedded interface unavailable");
                    var expected = new com.google.gson.Gson().toJson(ModuleCatalog.ORDER);
                    check(evaluate(expected + ".every(id=>document.querySelector('.library-grid [data-action=\"open:'+id+'\"]'))").equals("true"),"Missing built-in module tiles");
                    check(evaluate("Array.from(document.querySelectorAll('.library-grid .module-card')).every(function(n){return n.querySelector('[data-action^=open]')&&n.querySelector('[data-action^=toggle]')})").equals("true"),"Module controls lost");
                    capture(mc,"01-modules");Files.writeString(output.resolve("modules.json"),evaluate("JSON.stringify(current)"));
                    evaluate("document.querySelector('[data-rename=new]').click();document.querySelector('.profile-dialog input').value='Minage';document.querySelector('.profile-dialog [type=submit]').click()");phase=100;age=0;
                }else if(phase==100&&age>15){
                    check(evaluate("current.hudProfiles.some(p=>p.active&&p.name==='Minage')").equals("true"),"New HUD profile missing");
                    evaluate("document.querySelector('[data-action=\"profile:select:0\"]').click()");next();
                }else if(phase==101&&age>15){
                    check(evaluate("current.hudProfiles[0].active").equals("true"),"HUD profile not restored");
                    evaluate("document.querySelector('[data-action=\"open:autotnt\"]').click()");next();
                }else if(phase==102&&age>20){
                    check(evaluate("Boolean(current.module&&current.module.id==='autotnt'&&document.querySelector('.module-profile .power'))").equals("true"),"Auto TNT settings missing");
                    capture(mc,"01-autotnt");
                    System.out.println("VECTOR_AUTO_TNT_PAGE_PASSED");
                    mc.gui.setScreen(new HubScreen());next();
                }else if(phase==103&&age>20){
                    evaluate("document.querySelector('[data-action=\"open:auto\"]').click()");phase=2;age=0;
                }else if(phase==2&&age>25){
                    check(evaluate("Boolean(current.module&&current.module.id==='auto')").equals("true"),"Module bridge opened the wrong page");
                    check(evaluate("current.sections.every(s=>Array.from(document.querySelectorAll('#vector-module-fields [data-section]')).some(b=>b.dataset.section===s.id))&&!!document.querySelector('.module-profile .power')").equals("true"),"Module navigation or power switch missing");
                    check(evaluate("!document.querySelector('select[data-vector-sibling]')&&Boolean(document.querySelector('[data-vector-switch]'))").equals("true"),"Old module dropdown remains");
                    check(evaluate("!document.querySelector('[data-mining-group]')&&!current.sections.some(s=>s.rows.some(r=>r.role==='adaptive'))").equals("true"),"Obsolete adaptive settings remain");
                    capture(mc,"02-automining");Files.writeString(output.resolve("automining.json"),evaluate("JSON.stringify(current)"));
                    mc.gui.setScreen(new CompanionSettingsScreen(new HubScreen()));next();
                }else if(phase==3&&age>25){
                    check(evaluate("current.sections[0].title==='Pour commencer'").equals("true"),"Settings does not start with the understandable overview");
                    capture(mc,"03-settings");Files.writeString(output.resolve("settings.json"),evaluate("JSON.stringify(current)"));
                    UiOptions.current.webUi=false;mc.gui.setScreen(new HubScreen());next();
                }else if(phase==4&&age>15){
                    check(!WebUi.active(mc.gui.screen()),"Native fallback was not selected");capture(mc,"04-native-modules");
                    mc.gui.setScreen(new CompanionSettingsScreen(mc.gui.screen()));next();
                }else if(phase==5&&age>15){
                    capture(mc,"05-native-settings");UiOptions.current.webUi=true;TestWorld.open(api);next();
                }else if(phase==6){
                    TestWorld.tick(api);if(mc.level==null||mc.player==null)return;
                    mc.gui.setScreen(null);CameraLock.settings().enabled=false;
                    var server=mc.getSingleplayerServer();var dimension=mc.level.dimension();
                    fixture=CompletableFuture.runAsync(()->{
                        var level=server.getLevel(dimension);
                        for(int x=-5;x<=24;x++)for(int z=-7;z<=7;z++){
                            level.setBlockAndUpdate(new BlockPos(x,64,z),Blocks.STONE.defaultBlockState());
                            for(int y=65;y<=69;y++)level.setBlockAndUpdate(new BlockPos(x,y,z),x>=3&&x<=16&&Math.abs(z)<=3&&y<=67?Blocks.STONE.defaultBlockState():Blocks.AIR.defaultBlockState());
                        }
                        var source=server.createCommandSourceStack();
                        server.getCommands().performPrefixedCommand(source,"gamemode creative @a");
                        server.getCommands().performPrefixedCommand(source,"item replace entity @a weapon.mainhand with minecraft:netherite_pickaxe");
                        server.getCommands().performPrefixedCommand(source,"tp @a 0.5 65 0.5 -90 0");
                    },server);next();
                }else if(phase==7&&fixture.isDone()&&age>60&&mc.player!=null&&mc.player.getMainHandItem().is(net.minecraft.tags.ItemTags.PICKAXES)&&Math.abs(mc.player.getX()-.5)<.2){
                    fixture.join();ModuleSettings.data.autoMining.adaptive=true;ModuleSettings.data.autoMining.forward=true;ModuleSettings.data.autoMining.mine=true;ModuleSettings.data.autoMining.applyAngles=false;
                    mc.gui.setScreen(new AutoMiningScreen());AutoMining.start();check(AutoMining.active(),"Adaptive mining failed to start");beforeX=mc.player.getX();next();
                }else if(phase==8&&age>25){
                    check(AutoMining.active()&&!AutoMining.input(mc.options.keyUp,false),"Adaptive input leaked into the settings screen");
                    check(mc.player.getX()>beforeX+.1,"Tunnel stalled behind settings");mc.gui.setScreen(null);next();
                }else if(phase==9&&age>120){
                    check(AutoMining.active(),"Adaptive mining stopped early: "+AutoMining.status());
                    check(mc.player.getX()>beforeX+.5,"Adaptive mining did not progress without configuration");
                    check(kiru.swing.modules.mining.MiningFeedback.total()>0,"No blocks confirmed during adaptive mining");
                    System.out.println("VECTOR_ADAPTIVE_MINING_PASSED x="+mc.player.getX()+" blocks="+kiru.swing.modules.mining.MiningFeedback.total()+" "+AutoMining.detectedTool());
                    HudLayout.settings=new HudLayout.Settings();
                    mc.options.tutorialStep=net.minecraft.client.tutorial.TutorialSteps.NONE;
                    var hudEditor=new HudEditor();mc.gui.setScreen(hudEditor);
                    var examples=HudEditor.class.getDeclaredField("showExamples");examples.setAccessible(true);examples.setBoolean(hudEditor,true);next();
                }else if(phase==10&&age>25){
                    check(AutoMining.active()&&!AutoMining.input(mc.options.keyAttack,false),"HUD editor lost the route or received its attack input");
                    check(evaluate("Boolean(document.querySelector('.vector-hud-bottom'))").equals("true"),"HUD design missing");
                    check(hudEvaluate("document.querySelectorAll('section').length>=10&&Boolean(document.querySelector('.telemetry-icon svg'))").equals("true"),"Actual gameplay HUD icons or panels missing");
                    check(hudEvaluate("getComputedStyle(document.querySelector('#FPS .telemetry-metric strong')).fontSize==='15px'").equals("true"),"HUD FPS readout style missing");
                    check(hudEvaluate("['FPS','BPS','INVENTORY','BALANCE','GEMS','PRESTIGE'].every(function(id){var n=document.getElementById(id);return n&&n.scrollWidth<=n.clientWidth+1})").equals("true"),"HUD content clips horizontally");
                    Files.writeString(output.resolve("hud-model.json"),hudEvaluate("JSON.stringify({chrome:hudChrome,panels:Array.from(document.querySelectorAll('section')).map(function(n){return {id:n.id,html:n.innerHTML,w:n.offsetWidth,h:n.offsetHeight,accent:n.style.getPropertyValue('--widget-accent')}})})"));
                    capture(mc,"06-hud-editor");
                    var editor=(HudEditor)mc.gui.screen();
                    var panel=HudLayout.panel(HudLayout.Widget.SESSION);var box=HudLayout.bounds.get(HudLayout.Widget.SESSION);
                    double oldX=panel.x,oldY=panel.y;boolean positioned=panel.positioned;
                    check(editor.webMouse(1,box.x()+4,box.y()+4,0),"HUD drag did not start");
                    check(editor.webMouse(0,box.x()+19,box.y()+14,0),"HUD drag did not move");
                    check(editor.webMouse(2,box.x()+19,box.y()+14,0),"HUD drag did not finish");
                    double movedX=panel.x,movedY=panel.y;check(panel.positioned&&(oldX!=movedX||oldY!=movedY),"HUD drag did not change placement");
                    editor.keyPressed(new net.minecraft.client.input.KeyEvent(com.mojang.blaze3d.platform.InputConstants.KEY_Z,0,com.mojang.blaze3d.platform.InputConstants.MOD_CONTROL));
                    check(panel.x==oldX&&panel.y==oldY&&panel.positioned==positioned,"HUD drag undo did not restore exact placement");
                    editor.keyPressed(new net.minecraft.client.input.KeyEvent(com.mojang.blaze3d.platform.InputConstants.KEY_Y,0,com.mojang.blaze3d.platform.InputConstants.MOD_CONTROL));
                    check(panel.x==movedX&&panel.y==movedY,"HUD drag redo failed");
                    System.out.println("VECTOR_HUD_DRAG_UNDO_REDO_PASSED");
                    mc.gui.setScreen(null);AutoMining.input(mc.options.keyUp,true);check(!AutoMining.active(),"Manual movement did not stop adaptive mining");
                    net.minecraft.client.KeyMapping.click(com.mojang.blaze3d.platform.InputConstants.getKey("key.keyboard.right.shift"));
                    next();
                }else if(phase==11&&age>20){
                    check(mc.gui.screen() instanceof HudEditor&&"true".equals(evaluate("!!document.querySelector('.play-hub')")),"Right Shift launcher missing");
                    capture(mc,"07-launcher");
                    evaluate("document.querySelector('.open-catalog').click()");
                    next();
                }else if(phase==12&&age>20){
                    check(mc.gui.screen() instanceof HubScreen,"Launcher did not open module catalogue");
                    capture(mc,"08-world-catalogue");
                    evaluate("document.querySelector('[data-action=\"open:session\"]').click()");
                    next();
                }else if(phase==13&&age>20){
                    check("session".equals(evaluate("current.module.id")),"Session settings missing");
                    capture(mc,"09-session");
                    evaluate("document.querySelector('[data-action=\"module:hud\"]').click()");
                    next();
                }else if(phase==14&&age>20){
                    check("hud".equals(evaluate("current.module.view")),"HUD settings missing");
                    capture(mc,"10-session-hud");
                    finish(mc);
                }
            }catch(Throwable failure){failure.printStackTrace();try{Files.writeString(output.resolve("failure.txt"),failure.toString()+" phase="+phase);}catch(Exception ignored){}done=true;AutoMining.stop();mc.stop();}
        });
    }
    private static void finish(Minecraft mc)throws Exception{
        AutoMining.stop();
        ModuleSettings.data=new com.google.gson.Gson().fromJson(moduleSnapshot,ModuleSettings.Data.class);ModuleSettings.save();
        HudLayout.settings=new com.google.gson.Gson().fromJson(hudSnapshot,HudLayout.Settings.class);HudLayout.save();
        Files.writeString(output.resolve("passed.txt"),"Fabric 26.2: Auto TNT settings, module controls, web/native settings, tunnel mining and HUD rendering passed.");
        System.out.println("VECTOR_REDESIGN_SMOKE_PASSED "+output);done=true;mc.stop();
    }
    private VectorSmoke(){}
}
