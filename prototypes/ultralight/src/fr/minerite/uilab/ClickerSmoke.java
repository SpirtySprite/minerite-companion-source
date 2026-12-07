package fr.minerite.uilab;

import com.google.gson.Gson;
import com.mojang.blaze3d.platform.InputConstants;
import fr.minerite.companion.api.CompanionApi;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import kiru.swing.clicker.*;
import kiru.swing.modules.ModuleSettings;
import kiru.swing.ui.UiOptions;
import kiru.swing.web.WebUi;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.input.*;

public final class ClickerSmoke {
    private static final Gson JSON=new Gson();
    private static final List<String> TABS=List.of("mine","crew","forge","research","expeditions","collection","prestige");
    private static final List<String> CURRENCIES=List.of("coins","gems","essence","stars");
    private static int ticks;
    private static boolean started,finished,restored;
    private static Screen parent;
    private static ClickerScreen screen;
    private static ClickerGame originalGame;
    private static ModuleSettings.Data originalSettings;
    private static double originalScale,before,heldClicks,scroll;
    private static boolean originalReadOnly,canScroll;
    private static double wheelDown;
    private static long originalSequence;
    private static Path progress;
    private static double[] heldPoint;
    private static String machine,research,zone,objective,upgrade;
    private static double reward,stars,performanceBlocks,performanceCoins,performanceDamage;
    private static java.util.Map<String,Integer> performanceMachines;

    private static java.lang.reflect.Field field(String name)throws Exception{var f=ClickerRuntime.class.getDeclaredField(name);f.setAccessible(true);return f;}
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    private static String js(String expression)throws Exception{var f=WebUi.class.getDeclaredField("view");f.setAccessible(true);return ((kiru.swing.web.UltralightView)f.get(null)).evaluate(expression);}
    private static String action(String name){return "[data-ck-action='"+name+"']";}
    private static String row(String list,String id,String name){return "[data-ck-list='"+list+"'] [data-ck-key='"+id+"'] "+action(name);}
    private static double[] point(String selector)throws Exception{String[] values=js("(function(){var e=Array.from(document.querySelectorAll("+JSON.toJson(selector)+")).find(function(n){var b=n.getBoundingClientRect();return b.width>0&&b.height>0});if(!e)throw Error('Missing visible control');e.scrollIntoView({block:'center',behavior:'instant'});var r=e.getBoundingClientRect();return (r.left+r.width/2)/innerWidth+','+(r.top+r.height/2)/innerHeight})()").split(",");return new double[]{Double.parseDouble(values[0])*screen.width,Double.parseDouble(values[1])*screen.height};}
    private static MouseButtonEvent event(double[] p){return new MouseButtonEvent(p[0],p[1],new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT,0));}
    private static void click(String selector)throws Exception{var p=point(selector);screen.mouseMoved(p[0],p[1]);screen.mouseClicked(event(p),false);screen.mouseReleased(event(p));}
    private static void tab(String name)throws Exception{
        String group=switch(name){case "mine"->"play";case "camp"->"camp";case "crew","forge","research"->"workshop";case "prestige"->"heritage";default->"discoveries";};
        click(".ck-primary-nav "+action("group")+"[data-ck-value='"+group+"']");
        if(!List.of("mine","prestige","camp").contains(name))click(".ck-subtabs "+action("tab")+"[data-ck-value='"+name+"']");
    }
    private static void key(int code){screen.keyPressed(new KeyEvent(code,0,0));WebUi.key(screen,new KeyEvent(code,0,0),false);}
    private static ClickerState state(){return ClickerRuntime.game().state();}
    private static void money(String currency,double amount)throws Exception{ClickerState.class.getField(currency).setDouble(state(),amount);}
    private static void isolate(CompanionApi api)throws Exception{
        originalGame=ClickerRuntime.game();originalSettings=ModuleSettings.data;originalScale=UiOptions.current.menuScale;
        originalReadOnly=field("readOnly").getBoolean(null);originalSequence=field("actionSequence").getLong(null);
        progress=Path.of(System.getProperty("companion.uilab.root")).resolve("build/clicker-smoke/"+api.minecraftVersion()+"/config/minerite-clicker/progress.json");
        Files.createDirectories(progress.getParent());
        field("store").set(null,new ClickerStore(progress));
        ((AtomicReference<?>)field("pending").get(null)).set(null);
        field("game").set(null,new ClickerGame(new ClickerState()));field("readOnly").setBoolean(null,false);
        ModuleSettings.data=JSON.fromJson(JSON.toJson(originalSettings),ModuleSettings.Data.class);ModuleSettings.data.clickerEnabled=true;
        UiOptions.current.menuScale=.8;
    }
    private static void restore()throws Exception{
        if(restored||originalGame==null)return;restored=true;
        ModuleSettings.data=originalSettings;UiOptions.current.menuScale=originalScale;
        field("game").set(null,originalGame);field("readOnly").setBoolean(null,originalReadOnly);field("actionSequence").setLong(null,originalSequence);
        ((AtomicReference<?>)field("pending").get(null)).set(null);
        ClickerRuntime.save();
    }
    public static void initialize(CompanionApi api){
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(client->{
            if(finished||client.gui.overlay()!=null)return;
            try{
                if(!started){if(!(client.gui.screen() instanceof TitleScreen))return;started=true;parent=client.gui.screen();isolate(api);}
                ticks++;check(ticks<1600,"Clicker smoke timeout");
                if(Boolean.getBoolean("companion.web.clickerPerf")){
                    if(ticks==20){
                        var actual=Path.of(System.getProperty("user.home"),"AppData/Roaming/ModrinthApp/profiles/Kazu I guess/config/minerite-clicker/progress.json");
                        if(Files.isRegularFile(actual)){
                            Path fixture=progress.getParent().resolve("player-fixture-"+java.util.UUID.randomUUID()).resolve("progress.json");
                            Files.createDirectories(fixture.getParent());Files.copy(actual,fixture);
                            field("game").set(null,new ClickerGame(new ClickerStore(fixture).load().state()));
                        }
                        performanceMachines=new java.util.HashMap<>(state().machines);state().machines.clear();
                        screen=new ClickerScreen(parent);client.gui.setScreen(screen);
                    }
                    if(ticks==40)WebUi.measure();
                    if(ticks==100){
                        System.out.println("CLICKER_PERF_PLAYER_IDLE "+WebUi.measured());
                        state().machines.putAll(performanceMachines);state().machines.merge("apprentice",50,Math::max);
                        performanceBlocks=state().blocks;performanceCoins=state().coins;performanceDamage=state().totalDamage;
                    }
                    if(ticks==120)WebUi.measure();
                    if(ticks==180){
                        check(state().blocks>performanceBlocks||state().totalDamage>performanceDamage,"Performance fixture did not produce anything");
                        System.out.println("CLICKER_PERF_PLAYER_ACTIVE "+WebUi.measured()+" blocks_gained="+(state().blocks-performanceBlocks)+" coins_gained="+(state().coins-performanceCoins));
                        tab("camp");
                        if(state().adventure.contract.isEmpty())ClickerAdventure.action(state(),"contractStart","blocks");
                    }
                    if(ticks==200)WebUi.measure();
                    if(ticks==260){System.out.println("CLICKER_PERF_CAMP_ACTIVE "+WebUi.measured());restore();finished=true;client.stop();}
                    return;
                }

                if(ticks==20){check(WebUi.enabled(),"Web interface disabled");screen=new ClickerScreen(parent);client.gui.setScreen(screen);}
                if(ticks==40){check(WebUi.active(screen),"Clicker is not using WebUi");check(js("current.kind").equals("clicker"),"Dedicated clicker model missing");check(js("document.querySelectorAll('.ck-primary-nav [data-ck-action=group]').length").equals("5"),"Five primary sections missing");check(js("document.querySelector('[data-ck-action=mine]').tagName==='BUTTON' && !!document.querySelector('[data-ck-action=mine]').getAttribute('aria-label')").equals("true"),"Mine control is not accessible");js("window.clickerSmokeMine=document.querySelector('[data-ck-action=mine]')");check(js("!!document.querySelector('.ck-node-art img') && document.querySelector('.ck-node-art img').complete && document.querySelector('.ck-node-art img').naturalWidth>0").equals("true"),"Cached ore artwork did not load");before=state().totalClicks;}
                if(ticks==45){Path first=Path.of(System.getProperty("companion.uilab.root")).resolve("build/clicker-start-"+api.minecraftVersion()+".png");net.minecraft.client.Screenshot.takeScreenshot(client.gameRenderer.mainRenderTarget(),image->{try{image.writeToFile(first);}catch(Exception failure){throw new RuntimeException(failure);}finally{image.close();}});}
                if(ticks==50)click(action("mine"));
                if(ticks==60){check(state().totalClicks==before+1,"Native mine press did not reach Java");heldClicks=state().totalClicks;heldPoint=point(action("mine"));screen.mouseClicked(event(heldPoint),false);}
                if(ticks==70)screen.mouseReleased(event(heldPoint));
                if(ticks==80){check(state().totalClicks==heldClicks+1,"Held mouse generated repeated mining");before=state().totalClicks;js("document.activeElement.blur();window.clickerKeyEvents=[];document.addEventListener('keydown',function(e){clickerKeyEvents.push({key:e.key,keyCode:e.keyCode,code:e.code,target:e.target.tagName,focus:document.activeElement.tagName})})");key(InputConstants.KEY_SPACE);}
                if(ticks==90){System.out.println("CLICKER_KEY_DIAGNOSTIC before="+before+" after="+state().totalClicks+" events="+js("JSON.stringify(window.clickerKeyEvents)")+" state="+js("JSON.stringify({tab:document.querySelector('.clicker-game').getAttribute('data-ck-tab'),disabled:document.querySelector('.ck-ore-button').disabled,focus:document.activeElement.tagName})"));check(state().totalClicks==before+1,"Space did not mine through native keyboard path");before=state().totalClicks;for(int i=0;i<24;i++)click(action("mine"));}
                if(ticks==100){check(state().totalClicks>before&&state().totalClicks-before<=12,"Rapid mouse clicks bypassed limit or did nothing");}
                if(ticks==120){before=state().totalClicks;for(int i=0;i<24;i++)ClickerRuntime.action("mine","");check(state().totalClicks-before==12,"Java rolling click cap is not 12");}
                if(ticks>=140&&ticks<=200&&ticks%10==0)tab(TABS.get((ticks-140)/10));
                if(ticks>=145&&ticks<=205&&ticks%10==5){String expected=TABS.get((ticks-145)/10);check(screen.model().get("tab").getAsString().equals(expected),"Tab bridge failed: "+expected);check(js("document.querySelector('.clicker-game').getAttribute('data-ck-tab')").equals(expected),"Tab DOM failed: "+expected);}
                if(ticks==210){var item=ClickerCatalog.MACHINES.getFirst();machine=item.id();money("coins",ClickerRuntime.game().cost(machine,1)+ClickerRuntime.game().cost(machine,10)*4);tab("crew");}
                if(ticks==220)click(row("crew",machine,"buy"));
                if(ticks==230){check(state().machines.getOrDefault(machine,0)==1,"Single recruit failed");click(action("quantity")+"[data-ck-value='10']");}
                if(ticks==240)click(row("crew",machine,"buy"));
                if(ticks==250){
                    check(state().machines.getOrDefault(machine,0)==11,"Ten recruit failed");
                    state().prestigeCount=1;for(var value:ClickerCatalog.ZONES)state().unlockedZones.add(value.id());
                    for(var value:ClickerCatalog.MACHINES)state().machines.put(value.id(),10);
                    for(var value:ClickerCatalog.RESEARCH)state().research.put(value.id(),1);
                    tab("forge");
                }
                if(ticks>=260&&ticks<=350&&ticks%30==20){String currency=CURRENCIES.get((ticks-260)/30);var item=ClickerCatalog.UPGRADES.stream().filter(u->u.currency().equals(currency)).findFirst().orElseThrow();upgrade=item.id();money(currency,ClickerRuntime.game().cost(upgrade,10)*2);String filter=switch(item.kind()){case "passive"->"passive";case "reward","gems","essence"->"reward";default->"click";};click(action("forge-filter")+"[data-ck-value='"+filter+"']");}
                if(ticks>=270&&ticks<=360&&ticks%30==0)click(row("forge",upgrade,"buy"));
                if(ticks>=280&&ticks<=370&&ticks%30==10)check(state().upgrades.getOrDefault(upgrade,0)>0,"Upgrade purchase failed: "+upgrade);
                if(ticks==390){
                    tab("crew");js("var main=document.querySelector('.ck-main');main.style.scrollBehavior='auto';main.scrollTop=0");
                    canScroll=js("document.querySelector('.ck-main').scrollHeight>document.querySelector('.ck-main').clientHeight+1").equals("true");
                    if(canScroll){var position=point(".ck-main");screen.mouseMoved(position[0],position[1]);screen.mouseScrolled(position[0],position[1],0,-3);}
                }
                if(ticks==395&&canScroll){wheelDown=Double.parseDouble(js("document.querySelector('.ck-main').scrollTop"));check(wheelDown>0,"Wheel down did not move content downward");var position=point(".ck-main");screen.mouseScrolled(position[0],position[1],0,2);}
                if(ticks==400){scroll=Double.parseDouble(js("document.querySelector('.ck-main').scrollTop"));if(canScroll)check(scroll<wheelDown,"Wheel up did not reverse scrolling");}
                if(ticks==405){check(Math.abs(Double.parseDouble(js("document.querySelector('.ck-main').scrollTop"))-scroll)<2,"Model updates reset scroll");check(js("window.clickerSmokeMine===document.querySelector('[data-ck-action=mine]')").equals("true"),"Mine button replaced by model updates");}
                if(ticks==410){state().machines.clear();state().research.clear();var item=ClickerCatalog.RESEARCH.stream().filter(r->r.requires().isEmpty()).findFirst().orElseThrow();research=item.id();money(item.currency(),item.cost()*2);tab("research");}
                if(ticks==420)click(row("research",research,"research"));
                if(ticks==430)check(state().research.containsKey(research),"Research purchase failed");
                if(ticks==440){state().machines.put("cart",5);state().unlockedZones.clear();state().unlockedZones.add("quarry");state().zone="quarry";var item=ClickerCatalog.ZONES.get(1);zone=item.id();state().blocks=Math.max(state().blocks,item.requiredBlocks());money("coins",item.unlockCost()*2);tab("expeditions");}
                if(ticks==450)click(action("zone")+"[data-ck-value='"+zone+"']");
                if(ticks==460)check(state().unlockedZones.contains(zone)&&state().zone.equals(zone),"Expedition unlock and select failed");
                if(ticks==470){var item=ClickerCatalog.MISSIONS.stream().filter(o->o.metric().equals("blocks")).findFirst().orElseThrow();objective=item.id();state().blocks=Math.max(state().blocks,item.target());tab("collection");}
                if(ticks==480)click(row("collection",objective,"claim"));
                if(ticks==490){check(ClickerRuntime.game().claimed(objective),"Objective reward was not claimed");double gems=state().gems;check(!ClickerRuntime.action("claim",objective)&&state().gems==gems,"Objective paid twice");}
                if(ticks==500){state().prestigeCount=0;state().runCoins=ClickerGame.PRESTIGE_THRESHOLD;reward=ClickerRuntime.game().prestigeReward();stars=state().stars;tab("prestige");}
                if(ticks==510)click(action("confirm-prestige"));
                if(ticks==520){check(js("!document.querySelector('.ck-dialog-backdrop').hidden").equals("true"),"Prestige confirmation did not open");click(action("cancel-prestige"));}
                if(ticks==530){check(state().prestigeCount==0&&js("document.querySelector('.ck-dialog-backdrop').hidden").equals("true"),"Prestige cancel reset progress");click(action("confirm-prestige"));}
                if(ticks==540)key(InputConstants.KEY_ESCAPE);
                if(ticks==550){check(client.gui.screen()==screen,"Escape closed the game before the confirmation");check(js("document.querySelector('.ck-dialog-backdrop').hidden").equals("true"),"Escape did not dismiss confirmation");click(action("confirm-prestige"));}
                if(ticks==560)click(action("prestige"));
                if(ticks==570){check(state().prestigeCount==1&&state().stars==stars+reward,"Prestige confirmation did not pay expected reward");check(state().machines.isEmpty()&&state().zone.equals(ClickerCatalog.ZONES.getFirst().id()),"Prestige did not reset expedition");check(state().research.containsKey(research)&&ClickerRuntime.game().claimed(objective),"Prestige lost permanent progress");tab("mine");}
                if(ticks==590){check(js("window.clickerSmokeMine===document.querySelector('[data-ck-action=mine]')").equals("true"),"Mine DOM identity did not survive all tabs");ClickerRuntime.save();var write=ClickerRuntime.class.getDeclaredMethod("writePending");write.setAccessible(true);write.invoke(null);check(Files.isRegularFile(progress),"Progress file missing");var loaded=new ClickerStore(progress).load();check(loaded.state().prestigeCount==1&&loaded.state().research.containsKey(research),"Progress did not survive store reload");}
                if(ticks==600){Path image=Path.of(System.getProperty("companion.uilab.root")).resolve("build/clicker-"+api.minecraftVersion()+".png");Files.createDirectories(image.getParent());net.minecraft.client.Screenshot.takeScreenshot(client.gameRenderer.mainRenderTarget(),nativeImage->{try{nativeImage.writeToFile(image);}catch(Exception failure){throw new RuntimeException(failure);}finally{nativeImage.close();}});}
                if(ticks==610){state().packs.put("prospection",1);tab("packs");}
                if(ticks==620)click(action("pack")+"[data-ck-value='prospection']");
                if(ticks==630){
                    check(ClickerPacks.packCount(state(),"prospection")==0,"Native pack opening did not consume its pack");
                    check(state().cards.values().stream().mapToInt(Integer::intValue).sum()==ClickerPacks.pack("prospection").cards(),"Native pack opening did not award expected cards");
                    state().prestigeCount=3;state().stars=ClickerLegacy.requiredStars(state())+100;tab("prestige");
                }
                if(ticks==640)click(action("confirm-legacy"));
                if(ticks==650){
                    check(js("!document.querySelector('.ck-dialog-backdrop').hidden").equals("true"),"Heritage confirmation did not open");
                    check(js("document.querySelector('[data-ck-dialog-reset]').textContent").equals(screen.model().getAsJsonObject("legacy").get("description").getAsString()),"Heritage dialog shows incorrect reset details");
                    click(action("cancel-prestige"));
                }
                if(ticks==660){check(ClickerLegacy.resets(state())==0&&js("document.querySelector('.ck-dialog-backdrop').hidden").equals("true"),"Cancelling heritage changed progression");click(action("confirm-legacy"));}
                if(ticks==670)click(action("prestige"));
                if(ticks==680){
                    check(ClickerLegacy.resets(state())==1,"Native heritage confirmation did not reset");
                    check(state().machines.isEmpty()&&state().research.keySet().stream().allMatch(ClickerLegacy::validKey),"Heritage did not reset ordinary progression");
                    check(!state().cards.isEmpty()&&ClickerRuntime.game().claimed(objective),"Heritage lost cards or claimed objectives");
                    ClickerRuntime.save();var write=ClickerRuntime.class.getDeclaredMethod("writePending");write.setAccessible(true);write.invoke(null);
                    var loaded=new ClickerStore(progress).load();check(ClickerLegacy.resets(loaded.state())==1&&!loaded.state().cards.isEmpty(),"Heritage or cards did not survive store reload");
                }
                if(ticks==690)tab("camp");
                if(ticks==700)click("[data-camp-action=contractStart][data-camp-value=clicks]");
                if(ticks==710){check(state().adventure.contract.equals("clicks"),"Camp contract did not start");state().totalClicks+=state().adventure.contractGoal;}
                if(ticks==720)click("[data-camp-action=contractClaim]");
                if(ticks==730){check(state().adventure.contracts==1&&state().adventure.shards==10,"Camp contract reward");click("[data-camp-action=page][data-camp-value=routes]");}
                if(ticks==740)click("[data-camp-action=routeStart]");
                if(ticks==750)click("[data-camp-action=routeChoice][data-camp-value=safe]");
                if(ticks==760)click("[data-camp-action=routeBank]");
                if(ticks==770){check(state().adventure.expeditions==1&&state().adventure.shards==15,"Camp route bank");state().adventure.shards=100;click("[data-camp-action=page][data-camp-value=artifacts]");}
                if(ticks==780)click("[data-camp-action=artifactCraft][data-camp-value=hammer]");
                if(ticks==790)click("[data-camp-action=artifactEquip][data-camp-value=hammer]");
                if(ticks==800){check(state().adventure.equipped.contains("hammer"),"Camp artifact equip");click("[data-camp-action=profession][data-camp-value=miner]");}
                if(ticks==810){check(state().adventure.profession.equals("miner"),"Camp profession");click("[data-camp-action=page][data-camp-value=trials]");}
                if(ticks==820)click("[data-camp-action=prompt][data-camp-value='challengeStart|manual']");
                if(ticks==830){check(js("!document.querySelector('.ca-modal-backdrop').hidden").equals("true"),"Trial confirmation missing");key(InputConstants.KEY_ESCAPE);}
                if(ticks==840){check(state().adventure.challenge.isEmpty()&&client.gui.screen()==screen,"Trial Escape changed game");click("[data-camp-action=prompt][data-camp-value='challengeStart|manual']");}
                if(ticks==850)click(".ca-modal [data-camp-action=confirm]");
                if(ticks==860){check(state().adventure.challenge.equals("manual")&&ClickerRuntime.game().passiveDamage()==0,"Manual trial rules");state().totalClicks+=state().adventure.challengeGoal;}
                if(ticks==870)click("[data-camp-action=challengeClaim]");
                if(ticks==880){check(state().adventure.challenges.getOrDefault("manual",0)==1,"Trial completion");state().research.put("legacy_resets",3);state().adventure.seals=6;click("[data-camp-action=page][data-camp-value=destiny]");}
                if(ticks==890)click("[data-camp-action=prompt][data-camp-value='rebirth|confirm']");
                if(ticks==900)click(".ca-modal [data-camp-action=confirm]");
                if(ticks==910){check(state().adventure.rebirths==1&&state().adventure.cores==2,"Renaissance native reset");state().adventure.rebirths=3;state().adventure.seals=20;for(String id:ClickerAdventure.CHALLENGES)state().adventure.challenges.put(id,1);}
                if(ticks==920)click("[data-camp-action=prompt][data-camp-value='singularity|confirm']");
                if(ticks==930)key(InputConstants.KEY_ESCAPE);
                if(ticks==940){check(state().adventure.singularities==0,"Cosmic reset ignored cancellation");click("[data-camp-action=prompt][data-camp-value='singularity|confirm']");}
                if(ticks==950)click(".ca-modal [data-camp-action=confirm]");
                if(ticks==960){check(state().adventure.singularities==1&&state().adventure.darkStars==1&&state().adventure.cores==0,"Singularity native reset");ClickerRuntime.save();var write=ClickerRuntime.class.getDeclaredMethod("writePending");write.setAccessible(true);write.invoke(null);var saved=new ClickerStore(progress).load().state();check(saved.adventure.singularities==1&&saved.adventure.equipped.contains("hammer")&&!saved.cards.isEmpty(),"Camp progression persistence");}
                if(ticks==970){Path shot=Path.of(System.getProperty("companion.uilab.root")).resolve("build/clicker-camp-"+api.minecraftVersion()+".png");net.minecraft.client.Screenshot.takeScreenshot(client.gameRenderer.mainRenderTarget(),image->{try{image.writeToFile(shot);}catch(Exception failure){throw new RuntimeException(failure);}finally{image.close();}});}
                if(ticks==980){key(InputConstants.KEY_ESCAPE);check(client.gui.screen()==parent,"Escape did not return to title screen");restore();finished=true;System.out.println("CLICKER_GAME_SMOKE_PASSED "+api.minecraftVersion()+" input, five sections, nine views, upgrades, research, regions, packs, four reset layers, contracts, routes, artifact equipment, professions, trial confirmation, cancellation and persistent camp");client.stop();}

            }catch(Throwable failure){failure.printStackTrace();System.out.println("CLICKER_GAME_SMOKE_FAILED "+api.minecraftVersion()+" tick="+ticks);try{restore();}catch(Exception restoreFailure){restoreFailure.printStackTrace();}finished=true;client.stop();}
        });
    }
    private ClickerSmoke(){}
}
