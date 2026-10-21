package test.companion;

import fr.minerite.companion.api.CompanionAddon;
import fr.minerite.companion.api.CompanionApi;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.world.item.ItemStack;

public final class ApiProbe implements CompanionAddon {
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    @Override public void initialize(CompanionApi api){
        check(api.apiVersion()==1,"API version");
        check(api.addonId().equals("companion_api_probe"),"Fabric-owned identity");
        var metadata=net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer(CompanionApi.MOD_ID).orElseThrow().getMetadata();
        check(metadata.getId().equals("minerite_companion")&&metadata.getName().equals("Minerite Companion"),"Canonical Companion identity");
        check(metadata.getProvides().contains("kiru_pickaxe_swing"),"Legacy add-on dependency alias");
        var itemModule=api.register(CompanionApi.Definition.item("safe-icon","Icon probe","Register an item icon before world data exists","minecraft:writable_book",false));
        check(itemModule.id().endsWith(":safe-icon"),"Lazy item icon registration");
        var localSession=api.register(new CompanionApi.Definition("session","Local session","Own namespace",ItemStack.EMPTY,false));
        check(localSession.id().equals("java:companion_api_probe:session"),"Built-in names stay in the add-on namespace");
        try{api.register(new CompanionApi.Definition("java:another:session","Invalid","Foreign namespace",ItemStack.EMPTY,false));throw new AssertionError("Foreign module identifier accepted");}catch(IllegalArgumentException expected){}
        var originalHud=api.ui().hudLayout();
        var placement=new CompanionApi.HudPlacement(.8,.2,1.25);
        try{new CompanionApi.HudPlacement(Double.NaN,0,1);throw new AssertionError("Invalid HUD coordinates accepted");}catch(IllegalArgumentException expected){}
        try{originalHud.put(CompanionApi.HudWidget.FPS,placement);throw new AssertionError("Mutable HUD snapshot");}catch(UnsupportedOperationException expected){}
        var module=api.register(new CompanionApi.Definition("probe-module","API probe","Lifecycle test",ItemStack.EMPTY,true));
        var layout=new java.util.EnumMap<CompanionApi.HudWidget,CompanionApi.HudPlacement>(CompanionApi.HudWidget.class);
        layout.put(CompanionApi.HudWidget.FPS,placement);module.hudLayout(layout);layout.clear();
        module.enabled(true);
        var setting=module.toggle("enabled","Setting named enabled","Separate preference namespace",false);
        setting.set(true);check(setting.get(),"Setting round trip");
        var number=module.number("bounded","Bounded","Bounds",3,0,10);
        try{number.set(Double.NaN);throw new AssertionError("NaN accepted");}catch(IllegalArgumentException expected){}
        try{number.set(11.0);throw new AssertionError("Out-of-range value accepted");}catch(IllegalArgumentException expected){}
        var first=api.snapshot(CompanionApi.Data.PLAYER).getAsJsonObject();first.addProperty("probe",true);
        check(!api.snapshot(CompanionApi.Data.PLAYER).getAsJsonObject().has("probe"),"Snapshot isolation");
        int[] enabled={0},disabled={0},timer={0},events={0},removed={0},phase={0};
        net.minecraft.client.gui.screens.Screen[] owned={null};
        Object[] nativeEntry={null};
        module.onEnable(()->enabled[0]++);
        module.onDisable(()->{check(!module.active(),"Cleanup must run inactive");disabled[0]++;});
        module.every(1,()->timer[0]++);
        module.on(CompanionApi.Event.TICK,payload->events[0]++);
        module.on(CompanionApi.Event.TICK,payload->removed[0]++).close();
        var faulty=api.register(new CompanionApi.Definition("faulty-module","Fault probe","Expected isolated exception",ItemStack.EMPTY,true));
        faulty.every(1,()->{throw new IllegalStateException("Expected API probe failure");});
        ClientTickEvents.END_CLIENT_TICK.register(client->{
            if(phase[0]<0)return;
            if(phase[0]==0&&(client.gui.overlay()!=null||!(client.gui.screen() instanceof net.minecraft.client.gui.screens.TitleScreen)))return;
            try{
                int step=++phase[0];
                if(Boolean.getBoolean("companion.nativeCatalogueSmoke")&&step>=45&&step<95&&nativeEntry[0]==null){
                    var manager=Class.forName("kiru.swing.addons.NativeAddonManager");
                    for(var entry:(java.util.List<?>)manager.getMethod("available").invoke(null))if(entry.getClass().getMethod("id").invoke(entry).equals("companion_java_example")){nativeEntry[0]=entry;manager.getMethod("queue",entry.getClass()).invoke(null,entry);break;}
                }
                if(Boolean.getBoolean("companion.nativeCatalogueSmoke")&&step==95){
                    check(nativeEntry[0]!=null,"Live approved Java catalogue entry");
                    var manager=Class.forName("kiru.swing.addons.NativeAddonManager");var job=manager.getMethod("job",String.class).invoke(null,"companion_java_example");
                    check(job!=null&&job.getClass().getField("state").get(job).toString().equals("READY"),"Live approved JAR downloaded and staged: "+(job==null?"missing":job.getClass().getField("message").get(job)));
                    manager.getMethod("cancel",String.class).invoke(null,"companion_java_example");
                    check(job.getClass().getField("state").get(job).toString().equals("CANCELLED"),"Prepared native installation cancelled");
                    System.out.println("NATIVE_ADDON_LIVE_CATALOGUE_DOWNLOAD_CANCEL_PASSED "+api.minecraftVersion());
                }
                if(step==30){var hub=(net.minecraft.client.gui.screens.Screen)Class.forName("kiru.swing.modules.HubScreen").getConstructor().newInstance();module.enabled(true);module.openScreen(()->hub);}
                if(step==35){var screen=(net.minecraft.client.gui.screens.Screen)Class.forName("kiru.swing.addons.NativeAddonsScreen").getConstructor(net.minecraft.client.gui.screens.Screen.class,boolean.class).newInstance(null,false);module.openScreen(()->screen);}
                if(step==37){var screen=(net.minecraft.client.gui.screens.Screen)Class.forName("kiru.swing.addons.NativeAddonsScreen").getConstructor(net.minecraft.client.gui.screens.Screen.class,boolean.class).newInstance(null,true);module.openScreen(()->screen);}
                if(step==39){check(client.gui.screen().getClass().getName().equals("kiru.swing.addons.NativeAddonsScreen"),"Native catalogue initialized and rendered");System.out.println("NATIVE_ADDON_SCREENS_RUNTIME_PASSED "+api.minecraftVersion());}
                if(step==40)module.enabled(false);
                if(step==4){
                    check(placement.equals(api.ui().hudLayout().get(CompanionApi.HudWidget.FPS)),"Layout overlay and copied input");
                    check(module.active()&&enabled[0]==1,"Activation");check(timer[0]>0&&events[0]>0,"Managed callbacks");
                    check(removed[0]==0,"Unsubscribe");check(!faulty.active()&&faulty.status().contains("Erreur"),"Fault isolation");
                    module.enabled(false);check(disabled[0]==1&&!module.active(),"Immediate disable");timer[0]=events[0]=0;
                    check(api.ui().hudLayout().equals(originalHud),"Original layout restored without saving over it");
                }
                if(step==8){check(timer[0]==0&&events[0]==0,"Disabled callbacks stopped");module.enabled(true);check(enabled[0]==2&&module.active(),"Reactivation");check(placement.equals(api.ui().hudLayout().get(CompanionApi.HudWidget.FPS)),"Layout resumes");}
                if(step==12){
                    check(timer[0]>0&&events[0]>0,"Callbacks resume");module.enabled(false);
                }
                if(step==60){
                    module.enabled(true);
                    owned[0]=api.ui().settingsScreen(null,"Java API probe","Native screen integration",page->{
                        page.group("Settings");
                        page.toggle("Visible","Boolean setting",setting::get,()->setting.set(!setting.get()));
                        page.number("Position","Number setting",number::get,0,10,"",number::set);
                        page.info("Data","Read-only row",api::minecraftVersion);
                        page.action("Action","Native action",()->"Ready",()->number.set(5.0));
                    });
                    module.openScreen(()->owned[0]);
                }
                if(step==65)check(client.gui.screen()==owned[0]&&owned[0].width>0,"Native Companion settings screen");
                if(step==80){module.enabled(false);check(client.gui.screen()!=owned[0],"Owned screen closed on disable");System.out.println("JAVA_API_RUNTIME_PROBE_PASSED "+api.minecraftVersion());}
                if(step==100){phase[0]=-1;client.stop();}
            }catch(Throwable failure){phase[0]=-1;failure.printStackTrace();System.out.println("JAVA_API_RUNTIME_PROBE_FAILED");client.stop();}
        });
    }
}
