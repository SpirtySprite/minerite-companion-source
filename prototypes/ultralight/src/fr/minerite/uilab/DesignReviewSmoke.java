package fr.minerite.uilab;

import fr.minerite.companion.api.CompanionApi;
import kiru.swing.web.WebUi;
import kiru.swing.ui.*;
import kiru.swing.modules.HubScreen;
import kiru.swing.hud.HudEditor;
import net.minecraft.client.*;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.input.*;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import java.nio.file.*;

public final class DesignReviewSmoke {
    private final Path output = Path.of(System.getProperty("companion.uilab.review"));
    private final boolean fresh = Boolean.getBoolean("companion.uilab.fresh");
    private int stage, delay, ticks;
    private boolean done, sawSetup;
    private Screen nativeIndex;
    private boolean favouriteBefore;
    private String directoryId;
    private Screen hub,paletteParent;

    private void capture(CompanionApi api,String name) {
        Minecraft mc=api.client();
        Screen screen=mc.gui.screen();
        System.out.printf("DESIGN_CAPTURE %s %dx%d scale=%s screen=%s web=%s%n",name,mc.getWindow().getWidth(),mc.getWindow().getHeight(),mc.getWindow().getGuiScale(),screen==null?"HUD":screen.getClass().getSimpleName(),screen!=null&&WebUi.active(screen));
        Screenshot.takeScreenshot(mc.gameRenderer.mainRenderTarget(), image->{
            try{image.writeToFile(output.resolve(name+".png"));}catch(Exception e){throw new IllegalStateException(e);}finally{image.close();}
        });
    }
    private static void verifyHudGestures(HudEditor editor){
        var widget=kiru.swing.hud.HudLayout.Widget.SESSION;
        var panel=kiru.swing.hud.HudLayout.panel(widget);
        var box=kiru.swing.hud.HudLayout.bounds.get(widget);
        boolean positioned=panel.positioned;
        double px=panel.x,py=panel.y,scale=panel.scale;
        double x=box.x()+4,y=box.y()+4;
        double dx=box.x()>editor.width/2?-21:21,dy=box.y()>editor.height/2?-18:18;
        try{
            if(!editor.webMouse(1,x,y,InputConstants.MOUSE_BUTTON_LEFT) ||
               !editor.webMouse(0,x+dx,y+dy,InputConstants.MOUSE_BUTTON_LEFT) ||
               !editor.webMouse(2,x+dx,y+dy,InputConstants.MOUSE_BUTTON_LEFT) ||
               !panel.positioned || (panel.x==px && panel.y==py)) throw new AssertionError("HUD drag did not update placement");
            if(!editor.webWheel(x,y,0,scale>=2.4?-1:1)||panel.scale==scale)throw new AssertionError("HUD wheel did not resize panel");
        }finally{
            panel.x=px;panel.y=py;panel.scale=scale;panel.positioned=positioned;kiru.swing.hud.HudLayout.save();
        }
        System.out.println("RIGHT_SHIFT_HUD_GESTURES_PASSED drag and wheel on live HUD");
    }
    private void next(){stage++;delay=15;}
    private String evaluate(String script)throws Exception{
        var field=WebUi.class.getDeclaredField("view");field.setAccessible(true);
        return ((kiru.swing.web.UltralightView)field.get(null)).evaluate(script);
    }
    private void press(Screen screen,String action,String... labels)throws Exception{
        if(WebUi.active(screen)){
            String selector="[data-action='"+action+"']";
            if("true".equals(evaluate("Boolean(document.querySelector(\""+selector+"\"))"))){
                evaluate("document.querySelector(\""+selector+"\").click()");return;
            }
        }
        for(var child:screen.children())if(child instanceof AbstractButton button && java.util.Arrays.asList(labels).contains(button.getMessage().getString())){
            button.onPress(new MouseButtonEvent(button.getX()+1,button.getY()+1,new MouseButtonInfo(0,0)));return;
        }
        throw new AssertionError("Action unavailable: "+action+" on "+screen.getClass());
    }
    private static void nativeClick(Screen screen,AbstractWidget widget){nativeClick(screen,widget,.5);}
    private static void nativeClick(Screen screen,AbstractWidget widget,double along){
        double x=widget.getX()+widget.getWidth()*along,y=widget.getY()+widget.getHeight()*.5;
        var event=new MouseButtonEvent(x,y,new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT,0));
        screen.mouseMoved(x,y);
        if(!widget.active||!screen.mouseClicked(event,false))throw new AssertionError("Native click missed "+widget.getMessage().getString());
        screen.mouseReleased(event);
    }
    private static void nativeSearch(Screen screen,String value){
        var field=screen.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).findFirst().orElseThrow();
        nativeClick(screen,field);
        if(!screen.keyPressed(new KeyEvent(InputConstants.KEY_F,0,InputConstants.MOD_CONTROL))||screen.getFocused()!=field)throw new AssertionError("Ctrl+F did not focus the native search");
        for(int cp:value.codePoints().toArray())if(!screen.charTyped(new CharacterEvent(cp)))throw new AssertionError("Native search rejected "+value);
        if(!value.equals(field.getValue())||screen.getFocused()!=field)throw new AssertionError("Native search lost its value or focus");
    }
    private static AbstractButton control(Screen screen,java.util.function.Predicate<AbstractButton> matches){
        return screen.children().stream().filter(AbstractButton.class::isInstance).map(AbstractButton.class::cast)
            .filter(button->button.visible&&matches.test(button)).findFirst().orElseThrow(()->new AssertionError("Native control missing on "+screen.getTitle().getString()));
    }
    private static void checkNativeHub(Minecraft mc,Screen screen){
        nativeSearch(screen,"fps");
        boolean before=kiru.swing.modules.ModuleControls.enabled("fps");
        java.util.function.Predicate<AbstractButton> toggle=button->button.getMessage().getString().startsWith("FPS · ");
        nativeClick(screen,control(screen,toggle));
        if(mc.gui.screen()!=screen||kiru.swing.modules.ModuleControls.enabled("fps")==before)throw new AssertionError("Native row switch failed");
        nativeClick(screen,control(screen,toggle));
        nativeClick(screen,control(screen,b->b.getMessage().getString().equals("FPS")));
        if(!(mc.gui.screen() instanceof kiru.swing.hud.UtilitySettingsScreen)||kiru.swing.modules.ModuleControls.enabled("fps")!=before)
            throw new AssertionError("Native row editor changed the toggle or opened the wrong page");
    }
    private void checkNativeWorkbench(Minecraft mc,Screen editor){
        var fpsPanel=kiru.swing.hud.HudLayout.panel(kiru.swing.hud.HudLayout.Widget.FPS);
        double originalScale=fpsPanel.scale;
        var size=editor.children().stream().filter(c->c instanceof net.minecraft.client.gui.components.AbstractSliderButton b&&b.getMessage().getString().equals("Taille du panneau"))
            .map(AbstractWidget.class::cast).findFirst().orElseThrow(()->new AssertionError("FPS scale missing from its primary editor"));
        try{
            nativeClick(editor,size,originalScale>1.3?.2:.8);
            if(Math.abs(fpsPanel.scale-originalScale)<.1)throw new AssertionError("Direct FPS slider did not change panel scale");
        }finally{fpsPanel.scale=originalScale;kiru.swing.hud.HudLayout.save();}
        boolean pinned=UiOptions.current.module("fps").favourite;
        nativeClick(editor,control(editor,b->b.getMessage().getString().equals(pinned?"Épinglé":"Épingler")));
        if(UiOptions.current.module("fps").favourite==pinned)throw new AssertionError("Workbench pin control");
        nativeClick(editor,control(editor,b->b.getMessage().getString().equals(!pinned?"Épinglé":"Épingler")));
        nativeClick(editor,control(editor,b->b.getMessage().getString().equals("Apparence")));
        if(!(mc.gui.screen() instanceof ModuleOptionsScreen))throw new AssertionError("Scoped card appearance missing");
        nativeClick(mc.gui.screen(),control(mc.gui.screen(),b->b.getMessage().getString().equals("HUD")));
        if(!(mc.gui.screen() instanceof HudPanelSettingsScreen))throw new AssertionError("Scoped HUD options missing");
        nativeClick(mc.gui.screen(),control(mc.gui.screen(),b->b.getMessage().getString().equals("Réglages")));
        if(mc.gui.screen()!=editor)throw new AssertionError("Scope lost feature editor instance");
        editor.onClose();
        var screen=nativeIndex;
        if(mc.gui.screen()!=screen||screen.children().stream().noneMatch(c->c instanceof EditBox e&&e.getValue().equals("fps")))
            throw new AssertionError("Module settings lost the originating index/search");
        nativeClick(screen,control(screen,b->b.getMessage().getString().equals("Réglages")));
        if(!(mc.gui.screen() instanceof CompanionSettingsScreen))throw new AssertionError("Top settings tab did not open settings");
    }
    private static void checkNativeSettings(Screen screen){
        nativeSearch(screen,"Duree du defilement");
        if(screen.children().stream().noneMatch(child->child instanceof AbstractWidget w&&w.getMessage().getString().equals("Durée du défilement")))
            throw new AssertionError("Native settings search missed a different section or its accents");
        nativeSearch(screen,"zzzzzz");
        if(screen.children().stream().anyMatch(child->child instanceof AbstractWidget w&&w.getMessage().getString().equals("Durée du défilement")))
            throw new AssertionError("Native Ctrl+F replacement retained stale results");
        if(!screen.keyPressed(new KeyEvent(InputConstants.KEY_ESCAPE,0,0))||Minecraft.getInstance().gui.screen()!=screen)
            throw new AssertionError("Escape did not clear the native query before leaving settings");
        System.out.println("NATIVE_INDEX_INPUT_PASSED click, typing, section search, toggle and editor");
    }
    private void tick(CompanionApi api)throws Exception{
        var mc=api.client();
        if(++ticks>3500)throw new AssertionError("Timeout at stage "+stage+" on "+mc.gui.screen());
        TestWorld.tick(api);
        if(mc.gui.overlay()!=null||delay-->0)return;
        var screen=mc.gui.screen();
        switch(stage){
            case 0 -> {if(!(screen instanceof FirstLaunchScreen)&&!(screen instanceof TitleScreen))return;next();}
            case 1 -> {if(screen instanceof FirstLaunchScreen){sawSetup=true;if(!fresh)throw new AssertionError("Existing profile prompted for setup");capture(api,"setup");press(screen,"next","Continuer");next();}else if(screen instanceof TitleScreen&&!fresh){stage=4;delay=12;}else if(!fresh)throw new AssertionError("Title expected");}
            case 2 -> {press(screen,"next","Continuer");next();}
            case 3 -> {press(screen,"next","Terminer");next();}
            case 4 -> {if(!(screen instanceof TitleScreen))throw new AssertionError("Title expected after setup");capture(api,"title");press(screen,"modules","Modules");next();}
            case 5 -> {if(!(screen instanceof HubScreen))throw new AssertionError("Hub route");hub=screen;capture(api,"hub");if(WebUi.active(screen)){
                    directoryId=evaluate("String(current.directoryId)");
                    favouriteBefore=UiOptions.current.module("session").favourite;
                    press(screen,"pin:session");stage=82;delay=10;
                }else{press(screen,"settings","Réglages");next();}}
            case 82 -> {if(UiOptions.current.module("session").favourite==favouriteBefore)throw new AssertionError("Catalogue pin ignored");press(screen,"pin:session");stage=83;delay=10;}
            case 83 -> {if(UiOptions.current.module("session").favourite!=favouriteBefore)throw new AssertionError("Catalogue unpin ignored");press(screen,"panel:session");stage=84;delay=10;}
            case 84 -> {if(!"hud".equals(evaluate("current.module.view")))throw new AssertionError("Direct panel editor route");press(screen,"module:catalog");stage=85;delay=10;}
            case 85 -> {press(screen,"open:fps");stage=88;delay=12;}
            case 88 -> {if(!"fps".equals(evaluate("current.module.id")))throw new AssertionError("Wrong gear destination");press(screen,"module:sibling:session");stage=70;delay=12;}
            case 70 -> {
                if(!"session".equals(evaluate("current.module.id"))||!"options".equals(evaluate("current.module.view")))throw new AssertionError("Focused session settings expected");
                if(!"true".equals(evaluate("Array.from(document.querySelectorAll('.setting-row')).some(r=>r.innerText.includes('Revenu horaire'))")))throw new AssertionError("Session controls absent from primary workbench");
                capture(api,"module-workbench");press(screen,"module:favourite");stage=71;delay=10;
            }
            case 71 -> {
                if(UiOptions.current.module("session").favourite==favouriteBefore)throw new AssertionError("Module sheet favourite did not change");
                press(screen,"module:favourite");stage=72;delay=10;
            }
            case 72 -> {press(screen,"module:appearance");stage=73;delay=10;}
            case 73 -> {
                if(!"appearance".equals(evaluate("current.module.view")))throw new AssertionError("Web appearance route");
                press(screen,"module:hud");stage=74;delay=10;
            }
            case 74 -> {
                if(!"hud".equals(evaluate("current.module.view")))throw new AssertionError("Web HUD options route");
                capture(api,"module-hud");press(screen,"module:catalog");stage=75;delay=10;
            }
            case 75 -> {
                if(mc.gui.screen()!=hub||!directoryId.equals(evaluate("String(current.directoryId)"))||UiOptions.current.module("session").favourite!=favouriteBefore)throw new AssertionError("Module directory state did not return");
                System.out.println("MODULE_WORKBENCH_WEB_PASSED primary settings, pin, appearance, HUD and catalogue");
                press(screen,"settings","Réglages");stage=6;delay=12;
            }
            case 6 -> {if(!(screen instanceof CompanionSettingsScreen))throw new AssertionError("Settings route");capture(api,"settings");
                if(WebUi.active(screen)){
                    evaluate("var q=document.getElementById('settings-search');q.value='zzzzz';q.dispatchEvent(new Event('input',{bubbles:true}))");
                    if(!"0".equals(evaluate("String(Array.from(document.querySelectorAll('.setting-row')).filter(x=>x.offsetHeight>0).length)")))throw new AssertionError("Search left unrelated rows visible");
                    evaluate("q.value='contraste';q.dispatchEvent(new Event('input',{bubbles:true}))");
                    if(!"true".equals(evaluate("Array.from(document.querySelectorAll('.setting-row')).some(x=>x.offsetHeight>0 && x.innerText.toLowerCase().includes('contraste'))")))throw new AssertionError("Cross-section settings search");
                    capture(api,"settings-filter");
                }
                screen.onClose();next();}
            case 7 -> {if(mc.gui.screen()!=hub)throw new AssertionError("Settings return");mc.gui.setScreen(new TitleScreen());stage=21;delay=15;}
            case 21 -> {String id=evaluate("current.footer.find(a=>a.label==='Options').id");press(screen,id,"Options");stage=8;delay=15;}
            case 8 -> {if(!(screen instanceof net.minecraft.client.gui.screens.options.OptionsScreen))throw new AssertionError("Minecraft options route");capture(api,"game-options");mc.gui.setScreen(new TitleScreen());TestWorld.open(api);stage=17;delay=15;}
            case 17 -> {if(mc.level==null||mc.player==null||screen!=null)return;stage=9;delay=50;}
            case 9 -> {
                if(screen instanceof net.minecraft.client.gui.screens.ChatScreen || screen instanceof PauseScreen){
                    screen.onClose();delay=8;return;
                }
                if(screen!=null||mc.player==null){
                if(ticks%100==0)System.out.println("Waiting for gameplay: "+screen);
                return;
            }capture(api,"hud");net.minecraft.client.KeyMapping.click(com.mojang.blaze3d.platform.InputConstants.getKey("key.keyboard.right.shift"));stage=18;delay=16;}
            case 18 -> {if(!(screen instanceof HudEditor))throw new AssertionError("Right Shift expected HUD canvas; actual "+screen);capture(api,"world-hub");
                verifyHudGestures((HudEditor)screen);
                var bounds=kiru.swing.hud.HudLayout.bounds.get(kiru.swing.hud.HudLayout.Widget.SESSION);
                if(bounds==null||!((HudEditor)screen).webMouse(1,bounds.x()+4,bounds.y()+4,InputConstants.MOUSE_BUTTON_RIGHT))throw new AssertionError("HUD panel context click failed");
                stage=89;delay=12;}
            case 89 -> {if(screen instanceof HudEditor||!"session".equals(evaluate("current.module && current.module.id")))throw new AssertionError("HUD context opened wrong screen: "+screen);press(screen,"module:catalog");stage=90;delay=12;}
            case 90 -> {if(!(screen instanceof HudEditor))throw new AssertionError("HUD context return");press(screen,"modules","Modules");stage=86;delay=12;}
            case 86 -> {if(!(screen instanceof HubScreen))throw new AssertionError("Launcher catalogue route");screen.onClose();stage=87;delay=10;}
            case 87 -> {if(!(screen instanceof HudEditor))throw new AssertionError("Launcher return");press(screen,"widgets","Panneaux");stage=10;delay=15;}
            case 10 -> {if(!(screen instanceof HudEditor))throw new AssertionError("HUD editor");capture(api,"hud-editor");mc.gui.setScreen(new kiru.swing.cosmetics.CosmeticCatalogScreen(new HubScreen()));next();}
            case 11 -> {capture(api,"cosmetics");UiOptions.current.webUi=false;mc.gui.setScreen(new HubScreen());next();}
            case 12 -> {if(WebUi.active(screen))throw new AssertionError("Native hub expected");capture(api,"native-hub");nativeIndex=screen;checkNativeHub(mc,screen);stage=76;delay=12;}
            case 76 -> {capture(api,"native-module-workbench");checkNativeWorkbench(mc,screen);stage=13;delay=12;}
            case 13 -> {capture(api,"native-settings");checkNativeSettings(screen);mc.gui.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));next();}
            case 14 -> {capture(api,"inventory");mc.gui.setScreen(null);UiOptions.current.webHud=false;next();}
            case 15 -> {capture(api,"native-hud");UiOptions.current.webUi=true;mc.gui.setScreen(new PauseScreen(true));stage=19;delay=15;}
            case 19 -> {capture(api,"pause");mc.gui.setScreen(new kiru.swing.update.UpdateScreen(screen));stage=20;delay=15;}
            case 20 -> {
                capture(api,"updates");
                paletteParent=screen;
                var keyPress=net.minecraft.client.KeyboardHandler.class.getDeclaredMethod("keyPress",long.class,int.class,KeyEvent.class);
                keyPress.setAccessible(true);
                keyPress.invoke(mc.keyboardHandler,mc.getWindow().handle(),1,new KeyEvent(InputConstants.KEY_K,0,InputConstants.MOD_CONTROL));
                stage=41;delay=12;
            }
            case 41 -> {
                if(!(screen instanceof kiru.swing.modules.QuickActionsScreen))throw new AssertionError("Ctrl+K route");
                capture(api,"quick-navigation");
                var search=screen.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).findFirst().orElseThrow();
                if(screen.getFocused()!=search)throw new AssertionError("Palette search focus");
                search.setValue("raccourcis");
                screen.keyPressed(new KeyEvent(InputConstants.KEY_RETURN,0,0));stage=42;delay=12;
            }
            case 42 -> {
                if(!(screen instanceof kiru.swing.modules.KeybindScreen))throw new AssertionError("Palette Enter did not open shortcuts");
                screen.onClose();
                if(!(mc.gui.screen() instanceof kiru.swing.modules.QuickActionsScreen))throw new AssertionError("Shortcuts return");
                mc.gui.screen().onClose();
                if(mc.gui.screen()!=paletteParent)throw new AssertionError("Palette did not restore original destination");
                System.out.println("NAVIGATION_PALETTE_PASSED keyboard, search, open, return");
                stage=16;delay=12;
            }
            case 16 -> {String result="DESIGN_REVIEW_PASSED "+api.minecraftVersion()+" fresh="+fresh+" onboarding="+sawSetup;Files.writeString(output.resolve("result.txt"),result);System.out.println(result);done=true;mc.stop();}
        }
    }
    public static void initialize(CompanionApi api){
        var run=new DesignReviewSmoke();
        try{Files.createDirectories(run.output);}catch(Exception e){throw new IllegalStateException(e);}
        ClientTickEvents.END_CLIENT_TICK.register(mc->{if(!run.done)try{run.tick(api);}catch(Throwable e){run.done=true;e.printStackTrace();System.out.println("DESIGN_REVIEW_FAILED stage="+run.stage);mc.stop();}});
    }
}
