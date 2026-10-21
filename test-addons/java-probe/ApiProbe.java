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
        var module=api.register(new CompanionApi.Definition("probe-module","API probe","Lifecycle test",ItemStack.EMPTY,true));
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
        module.onEnable(()->enabled[0]++);
        module.onDisable(()->{check(!module.active(),"Cleanup must run inactive");disabled[0]++;});
        module.every(1,()->timer[0]++);
        module.on(CompanionApi.Event.TICK,payload->events[0]++);
        module.on(CompanionApi.Event.TICK,payload->removed[0]++).close();
        var faulty=api.register(new CompanionApi.Definition("faulty-module","Fault probe","Expected isolated exception",ItemStack.EMPTY,true));
        faulty.every(1,()->{throw new IllegalStateException("Expected API probe failure");});
        ClientTickEvents.END_CLIENT_TICK.register(client->{
            if(phase[0]<0)return;
            try{
                int step=++phase[0];
                if(step==4){
                    check(module.active()&&enabled[0]==1,"Activation");check(timer[0]>0&&events[0]>0,"Managed callbacks");
                    check(removed[0]==0,"Unsubscribe");check(!faulty.active()&&faulty.status().contains("Erreur"),"Fault isolation");
                    module.enabled(false);check(disabled[0]==1&&!module.active(),"Immediate disable");timer[0]=events[0]=0;
                }
                if(step==8){check(timer[0]==0&&events[0]==0,"Disabled callbacks stopped");module.enabled(true);check(enabled[0]==2&&module.active(),"Reactivation");}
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
