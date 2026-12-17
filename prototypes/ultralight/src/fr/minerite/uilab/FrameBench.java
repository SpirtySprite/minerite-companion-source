package fr.minerite.uilab;

import fr.minerite.companion.api.CompanionApi;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.core.component.DataComponents;
import kiru.swing.ui.UiOptions;

/** Disposable fixed-camera render-to-render benchmark. No live server or personal settings. */
public final class FrameBench {
    private static final String[] names={"hud","modules","prestige","return","native","inventory","prism"};
    private static final long[] frames=new long[120000];
    private static int phase=-1,count,age;
    private static long previous,start,titleAt;
    private static int loadingFrames,prismCapture,inventoryCapture;
    private static final boolean reloadBench=Boolean.getBoolean("companion.bench.reload");
    private static long reloadStart,lastFrame,maxGap;
    private static double initialZ;
    private static int changes,rendered,simulated;
    private static boolean moved,switched,shot;

    private static void testReload(Minecraft mc){
        if(reloadStart==0){
            var repo=mc.getResourcePackRepository();
            if(!(changes==0?repo.addPack("file/VectorTest"):repo.removePack("file/VectorTest")))
                throw new AssertionError("Fixture missing");
            initialZ=mc.player.getZ();
            rendered=simulated=0;
            maxGap=0;
            moved=switched=shot=false;
            reloadStart=lastFrame=System.nanoTime();
            mc.options.updateResourcePacks(repo);
            System.out.printf("RELOAD_REQUEST synchronousMs=%.1f%n",(System.nanoTime()-reloadStart)/1e6);
            return;
        }
        if(mc.gui.overlay()!=null){
            if(System.nanoTime()-reloadStart>90_000_000_000L)throw new AssertionError("Reload timed out");
            if(mc.isPaused())return;
            simulated++;
            mc.options.keyUp.setDown(simulated<=12);
            if(simulated==1)net.minecraft.client.KeyMapping.click(
                net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper.getBoundKeyOf(mc.options.keyHotbarSlots[changes+1]));
            if(mc.player.getInventory().getSelectedSlot()==changes+1)switched=true;
            if(Math.abs(mc.player.getZ()-initialZ)>.05)moved=true;
            if(simulated>=5&&!shot){shot=true;capture(mc,"playing-"+changes);}
            return;
        }
        mc.options.keyUp.setDown(false);
        boolean mounted=mc.getResourceManager().getResource(net.minecraft.resources.Identifier.parse("kiru:reload_test.txt")).isPresent();
        if(mounted!=(changes==0))throw new AssertionError("Incorrect resources");
        System.out.printf(Locale.ROOT,"RELOAD_RESULT mounted=%s ms=%.1f frames=%d maxGapMs=%.1f ticks=%d moved=%s hotbar=%s imports=%d%n",
            mounted,(System.nanoTime()-reloadStart)/1e6,rendered,maxGap/1e6,simulated,moved,switched,kiru.swing.modules.PickaxeLibrary.importedCount);
        reloadStart=0;
        if(++changes==2){
            done=true;
            recording.stop();
            try{recording.dump(mc.gameDirectory.toPath().resolve("reload.jfr"));}catch(Exception e){throw new RuntimeException(e);}
            recording.close();
            System.out.println("RELOAD_BENCH_FINISHED");
            mc.stop();
        }else age=180;
    }

    private static long uptime() {
        return java.lang.management.ManagementFactory.getRuntimeMXBean().getUptime();
    }

    private static void capture(Minecraft mc,String name) {
        net.minecraft.client.Screenshot.takeScreenshot(mc.gameRenderer.mainRenderTarget(),image->{
            try { image.writeToFile(mc.gameDirectory.toPath().resolve(name+".png")); }
            catch(java.io.IOException failure) { throw new RuntimeException(failure); }
            finally { image.close(); }
        });
    }
    private static boolean enabled,opened,done;
    private static jdk.jfr.Recording recording;
    public static void frame(){
        if(!enabled)return;
        if(reloadStart!=0){
            long now=System.nanoTime();
            maxGap=Math.max(maxGap,now-lastFrame);
            lastFrame=now;
            rendered++;
        }
        if(!opened&&!done&&titleAt==0){
            Minecraft mc=Minecraft.getInstance();
            if(mc.gui.overlay() instanceof net.minecraft.client.gui.screens.LoadingOverlay){
                if(++loadingFrames==1)System.out.println("BENCH_SPLASH jvmMs="+uptime());
                if(loadingFrames==10)capture(mc,"launch");
            }
            if(mc.gui.overlay()==null&&mc.gui.screen() instanceof net.minecraft.client.gui.screens.TitleScreen){
                titleAt=System.nanoTime();
                System.out.println("BENCH_TITLE jvmMs="+uptime()+" loadingFrames="+loadingFrames);
            }
        }
        if(start==0)return;
        long now=System.nanoTime();
        if(now>=start&&previous>=start&&count<frames.length)frames[count++]=now-previous;
        previous=now;
    }
    private static void report(){
        if(count<10)throw new IllegalStateException("Missing frames");
        Arrays.sort(frames,0,count);
        int tail=Math.max(1,(count+99)/100);
        double mean=Arrays.stream(frames,0,count).average().orElseThrow()/1e6;
        double low=1e9/Arrays.stream(frames,count-tail,count).average().orElseThrow();
        System.out.printf(Locale.ROOT,"BENCH %s n=%d fps=%.1f low1=%.1f mean=%.3f median=%.3f p99=%.3f max=%.3f over16=%d active=%s throttle=%s screen=%s%n",
            names[phase],count,1000/mean,low,mean,frames[count/2]/1e6,frames[count-tail]/1e6,frames[count-1]/1e6,
            Arrays.stream(frames,0,count).filter(t->t>16666667).count(),Minecraft.getInstance().isWindowActive(),Minecraft.getInstance().getFramerateLimitTracker().getThrottleReason(),Minecraft.getInstance().gui.screen()==null?"game":Minecraft.getInstance().gui.screen().getClass().getSimpleName());
    }
    public static void initialize(CompanionApi api){
        if(!Boolean.getBoolean("companion.uilab.disposable"))throw new IllegalStateException();
        enabled=true;
        System.out.println("BENCH_INIT jvmMs="+uptime());
        kiru.swing.modules.ModuleSettings.data.setupVersion=1;
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(mc->{
            if(done||(mc.gui.overlay()!=null&&reloadStart==0))return;
            try{
                if(!opened){if(!(mc.gui.screen() instanceof net.minecraft.client.gui.screens.TitleScreen)){mc.gui.setScreen(new net.minecraft.client.gui.screens.TitleScreen());return;}
                    if(titleAt==0||System.nanoTime()-titleAt<500_000_000L)return;
                    capture(mc,"menu");
                    if(Boolean.getBoolean("companion.bench.launchOnly")){
                        done=true;
                        System.out.println("LAUNCH_BENCH_PASSED");
                        mc.stop();
                        return;
                    }
                    opened=true;
                    TestWorld.open(api);
                }
                TestWorld.tick(api);
                if(mc.level==null||mc.player==null)return;
                mc.getFramerateLimitTracker().onInputReceived();
                age++;
                if(age==10){
                    mc.options.pauseOnLostFocus=false;
                    var server=mc.getSingleplayerServer();
                    server.execute(()->{
                        for(String command:List.of("time set noon","weather clear","fill -5 144 -3 5 150 26 stone",
                            "fill -3 145 -2 3 149 25 air","fill 0 145 -1 0 145 25 rail[shape=north_south]",
                            "tp @a 0.5 145 0.5 0 0","fill 4 146 5 4 147 6 diamond_ore",
                            "setblock -2 147 5 wall_torch[facing=east]","setblock -2 147 15 wall_torch[facing=east]"))
                            server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),command);
                    });
                }
                if(age==60){
                    var tool=new ItemStack(Items.DIAMOND_PICKAXE);
                    tool.set(DataComponents.CUSTOM_NAME,Component.literal("Pioche Mythique"));
                    tool.set(DataComponents.LORE,new net.minecraft.world.item.component.ItemLore(List.of(Component.literal("Objectifs d’évolution"),Component.literal("Miner 250/1000 débris"),Component.literal("Posséder 1/2 lingots mythiques"))));
                    mc.player.getInventory().setItem(0,tool);
                    for(int i=1;i<36;i++)mc.player.getInventory().setItem(i,new ItemStack(i%2==0?Items.GOLD_INGOT:Items.NETHERITE_SCRAP,32));
                    var counter=new net.minecraft.server.level.ServerBossEvent(UUID.randomUUID(),Component.literal("\ua447 2,500,000 \ua437 0"),net.minecraft.world.BossEvent.BossBarColor.BLUE,net.minecraft.world.BossEvent.BossBarOverlay.PROGRESS);
                    mc.gui.hud.getBossOverlay().update(net.minecraft.network.protocol.game.ClientboundBossEventPacket.createAddPacket(counter));
                    recording=new jdk.jfr.Recording(jdk.jfr.Configuration.getConfiguration("profile"));
                    recording.start();
                }
                if(age<260)return;
                if(reloadBench&&phase==0&&start==0){testReload(mc);return;}
                if(phase==5&&age==inventoryCapture)capture(mc,"inventory");
                if(phase==6&&age==prismCapture)capture(mc,"prism");
                if(phase>=0&&System.nanoTime()-start<10_000_000_000L)return;
                start=0;
                if(phase>=0)report();
                if(reloadBench&&phase==0){testReload(mc);return;}
                if(++phase==names.length){
                    done=true;recording.stop();recording.dump(mc.gameDirectory.toPath().resolve("frames.jfr"));recording.close();
                    System.out.println("FRAME_BENCH_PASSED");mc.stop();return;
                }
                UiOptions.current.webHud=phase!=4;
                mc.gui.setScreen(switch(phase){
                    case 1 -> new kiru.swing.modules.HubScreen();
                    case 2 -> new kiru.swing.craft.PrestigeScreen(null);
                    case 5 -> {
                        inventoryCapture=age+28;
                        mc.gameMode.setLocalMode(net.minecraft.world.level.GameType.SURVIVAL);
                        yield new kiru.swing.menus.CompanionInventoryScreen(mc.player);
                    }
                    case 6 -> {
                        prismCapture=age+28;
                        var s=kiru.swing.cosmetics.LocalCosmetics.settings();
                        s.enabled=s.nocturne=s.braise=s.orrery=true;
                        s.wingStyle="glacier_wings";s.wings="open";
                        s.companionStyle="glacier_companion";s.beltStyle="glacier_waist";
                        s.accessories.putAll(Map.of("hat","glacier_hat","bandana","glacier_bandana",
                            "wrists","glacier_wrist","ankles","glacier_ankle"));
                        kiru.swing.modules.ModuleSettings.selectModel("kiru_library:skins/glacier_pickaxe");
                        mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
                        yield null;
                    }
                    default -> null;
                });
                System.out.println("BENCH_START "+names[phase]+" "+mc.getWindow().getWidth()+"x"+mc.getWindow().getHeight()+" webHud="+UiOptions.current.webHud);
                previous=0;count=0;start=System.nanoTime()+2_000_000_000L;
            }catch(Throwable failure){failure.printStackTrace();done=true;mc.stop();}
        });
    }
}
