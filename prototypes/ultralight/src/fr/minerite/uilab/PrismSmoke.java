package fr.minerite.uilab;

import fr.minerite.companion.api.CompanionApi;
import java.nio.file.Files;
import java.nio.file.Path;
import kiru.swing.cosmetics.CosmeticCatalogScreen;
import kiru.swing.cosmetics.LocalCosmetics;
import kiru.swing.modules.AppearanceScreen;
import kiru.swing.modules.ModuleSettings;
import kiru.swing.web.UltralightView;
import kiru.swing.web.WebUi;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

final class PrismSmoke {
    private static boolean opened,done;
    private static int ticks,waitTicks;
    private static String initial;
    private static final kiru.swing.modules.PreviewOrbit orbit=new kiru.swing.modules.PreviewOrbit();
    private static String js(String script) throws Exception {
        var field=WebUi.class.getDeclaredField("view");
        field.setAccessible(true);
        var view=(UltralightView)field.get(null);
        if(view==null)throw new AssertionError("No web view");
        return view.evaluate(script);
    }
    private static void expect(String expr) throws Exception {
        if(!"true".equals(js("!!("+expr+")")))throw new AssertionError(expr+" "+js("JSON.stringify([current.kind,current.choice,document.body.innerText.slice(0,240)])"));
    }
    private static void click(String action) throws Exception {
        js("document.querySelector(\"[data-action='"+action+"']\").click()");
    }
    private static void capture(CompanionApi api,String file) {
        net.minecraft.client.Screenshot.takeScreenshot(api.client().gameRenderer.mainRenderTarget(), image->{
            try {
                var out=Path.of(System.getProperty("companion.uilab.root"),"build","prism");
                Files.createDirectories(out);
                image.writeToFile(out.resolve(file+".png"));
            } catch(java.io.IOException failure){throw new IllegalStateException(failure);}
            finally{image.close();}
        });
    }
    static void initialize(CompanionApi api) {
        if(!Boolean.getBoolean("companion.uilab.disposable"))throw new AssertionError("Use a disposable review profile");
        ClientTickEvents.END_CLIENT_TICK.register(mc->{
            if(done||mc.gui.overlay()!=null)return;
            try {
                if(!opened){
                    ModuleSettings.data.setupVersion=1;
                    if(!(mc.gui.screen() instanceof TitleScreen)){mc.gui.setScreen(new TitleScreen());return;}
                    mc.options.tutorialStep=net.minecraft.client.tutorial.TutorialSteps.NONE;
                    opened=true;
                    TestWorld.open(api);
                }
                TestWorld.tick(api);
                if(mc.level==null||mc.player==null)return;
                ticks++;
                var s=LocalCosmetics.settings();
                switch(ticks) {
                    case 32 -> {
                        mc.options.pauseOnLostFocus=false;

                        initial=ModuleSettings.data.appearance.model;
                        mc.gui.setScreen(new CosmeticCatalogScreen(null));
                    }
                    case 58 -> {
                        capture(api,"locker");
                        expect("current.kind==='wardrobe'&&current.items.length>=51&&current.choice==='glacier_wings'&&document.querySelectorAll('.lk-card').length===current.items.length");
                        if(s.nocturne)throw new AssertionError("Preview changed saved wings");
                        click("signature");
                    }
                    case 83 -> { capture(api,"flourish");click("equip"); }
                    case 94 -> {
                        if(!s.nocturne||!s.wingStyle.equals("glacier_wings"))throw new AssertionError("Wing equip");
                        click("group:5");
                    }
                    case 103 -> {expect("current.items.length===8 && current.choice==='glacier_companion'");click("try:hanami_companion");}
                    case 114 -> {capture(api,"companions");click("order");}
                    case 122 -> {expect("current.order===1");click("group:0");}
                    case 130 -> js("var q=document.getElementById('search');q.value='eclat polaire';q.dispatchEvent(new Event('input',{bubbles:true}))");
                    case 139 -> { expect("current.items.length===1 && current.worn");click("equip"); }
                    case 149 -> {
                        if(s.nocturne)throw new AssertionError("Removal failed");
                        mc.gui.setScreen(new AppearanceScreen());
                    }
                    case 170 -> {
                        capture(api,"pickaxes");
                        expect("current.kind==='studio'&&current.total>=75&&current.choice==='kiru_library:skins/glacier_pickaxe'");
                        click("try:kiru_library:skins/hanami_pickaxe");
                    }
                    case 180 -> {
                        expect("current.chosen==='Mille pétales'");
                        if(!initial.equals(ModuleSettings.data.appearance.model))throw new AssertionError("Preview changed saved tool");
                        capture(api,"preview");
                        click("try:kiru_library:skins/glacier_pickaxe");
                    }
                    case 191 -> click("equip");
                    case 200 -> {
                        if(!ModuleSettings.data.appearance.model.endsWith("glacier_pickaxe"))throw new AssertionError("Tool equip");
                        js("var sc=document.querySelector('.lk-scroll');sc.scrollTop=438");
                    }
                    case 211 -> {expect("sc.scrollTop>0");capture(api,"scroll");click("equipped");}
                    case 222 -> {
                        expect("current.items.length===1&&current.worn");
                        mc.gui.setScreen(null);
                        mc.player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(Items.NETHERITE_PICKAXE));
                    }
                    case 241 -> {
                        capture(api,"in-hand");
                        s.nocturne=true;s.wings="open";s.wingStyle="glacier_wings";
                        mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
                    }
                    case 284 -> {capture(api,"in-game");mc.gui.setScreen(new CosmeticCatalogScreen(null));}
                    case 304 -> {click("try:glacier_hat");}
                    case 314 -> click("equip");
                    case 322 -> click("try:glacier_bandana");
                    case 330 -> click("equip");
                    case 338 -> click("try:glacier_waist");
                    case 346 -> click("equip");
                    case 354 -> click("try:glacier_wrist");
                    case 362 -> click("equip");
                    case 370 -> click("try:glacier_ankle");
                    case 378 -> click("equip");
                    case 386 -> click("try:glacier_companion");
                    case 394 -> click("equip");
                    case 405 -> {capture(api,"full-locker");mc.gui.setScreen(null);mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);}
                    case 419 -> {
                        capture(api,"full-outfit");
                        mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
                        ModuleSettings.selectModel("kiru_library:skins/hanami_pickaxe");
                    }
                    case 434 -> { capture(api,"in-hand-hanami");ModuleSettings.selectModel("kiru_library:skins/elytrae_pickaxe"); }
                    case 448 -> { capture(api,"in-hand-elytrae");ModuleSettings.selectModel("kiru_library:skins/polar_pickaxe"); }
                    case 462 -> { capture(api,"in-hand-polar");ModuleSettings.selectModel("kiru_library:skins/umbra_pickaxe"); }
                    case 476 -> {
                        capture(api,"in-hand-umbra");
                        ModuleSettings.selectModel("kiru_library:extras/necros_pickaxe");
                    }
                    case 487 -> {
                        capture(api,"reference-hand");
                        ModuleSettings.selectModel("kiru_library:skins/glacier_pickaxe");
                        mc.player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND,new ItemStack(Items.NETHERITE_PICKAXE));
                    }
                    case 501 -> {
                        capture(api,"both-hands");
                        kiru.swing.compat.MinecraftAccess.swingMainHand(mc.player);
                    }
                    case 502,503,504,505,506,507,508 -> capture(api,"swing-"+(ticks-501));
                    case 515 -> {
                        mc.player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND,ItemStack.EMPTY);
                        mc.gui.setScreen(new AppearanceScreen());
                    }
                    case 532 -> {
                        if(!"true".equals(js("!!document.querySelector('[data-action=enlarge]')"))) {
                            if (++waitTicks < 40) {ticks--;return;}
                            capture(api,"enlarge-failure");
                            System.out.println("PRISM_SCREEN="+mc.gui.screen());
                            expect("current.locker && current.hasPlayer && current.choice && !current.isolated && document.querySelector('[data-action=enlarge]')");
                        }
                        click("enlarge");
                    }
                    case 543 -> {expect("current.fullscreen");click("back");}
                    case 554 -> {expect("current.locker && current.kind==='studio'");click("settings");}
                    case 566 -> {mc.gui.screen().onClose();}
                    case 577 -> {
                        expect("current.locker && current.kind==='studio'");
                        if(s.accessories.size()!=4||!s.braise||!s.orrery)throw new AssertionError("Incomplete set");
                        s.nocturne=false;s.braise=false;s.orrery=false;s.accessories.clear();
                        ModuleSettings.selectModel("kiru_library:skins/glacier_pickaxe");
                        click("try:kiru_library:skins/glacier_pickaxe");
                    }
                    case 586 -> {
                        orbit.yaw=-84;orbit.pitch=0;
                        mc.gui.setScreen(new kiru.swing.modules.PickaxePreviewScreen(mc.gui.screen(),orbit));
                    }
                    case 600 -> {capture(api,"grip-side");orbit.yaw=-49;}
                    case 615 -> {capture(api,"grip-angle");orbit.yaw=67;}
                    case 630 -> {capture(api,"grip-other");mc.gui.screen().onClose();}
                    case 642 -> {
                        expect("current.locker && current.kind==='studio'");

                        if(!LocalCosmetics.error().isEmpty())throw new AssertionError(LocalCosmetics.error());
                        System.out.println("PRISM_SMOKE_PASSED locker search, sort, trial, categories, equip, removal, studio, preview, scroll and filters");
                        done=true;mc.stop();
                    }
                }
            }catch(Throwable failure){failure.printStackTrace();System.out.println("PRISM_SMOKE_FAILED at "+ticks);done=true;mc.stop();}
        });
    }
}
