package fr.minerite.uilab;

import fr.minerite.companion.api.CompanionApi;
import kiru.swing.web.UltralightView;
import kiru.swing.web.WebUi;
import kiru.swing.wiki.WikiBrowserScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import java.nio.file.Path;

public final class WikiBrowserSmoke {
    private static boolean started,done;
    private static int age,phase;
    private static WikiBrowserScreen screen;
    private static double scroll,originalScale;
    private static Object field(Object owner,String name)throws Exception{var f=owner.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(owner);}
    private static UltralightView chrome()throws Exception{var f=WebUi.class.getDeclaredField("view");f.setAccessible(true);return (UltralightView)f.get(null);}
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    public static void initialize(CompanionApi api){
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(mc->{if(done)return;try{
            if(!started){if(!(mc.gui.screen() instanceof TitleScreen)||mc.gui.overlay()!=null)return;started=true;screen=new WikiBrowserScreen(mc.gui.screen());mc.gui.setScreen(screen);}
            if(++age>1200)throw new AssertionError("Live wiki test timed out at phase "+phase);
            if(mc.gui.screen()!=screen&&phase<5)return;
            var remote=(UltralightView)field(screen,"website");
            if(phase==0){
                if(remote==null||remote.loading()||remote.evaluate("document.links.length>10&&document.body.innerText.length>1000").equals("false"))return;
                check(remote.url().startsWith("https://mineritecommunity.fr/wiki/"),"Actual website did not load");
                check(remote.evaluate("typeof window.takeEvents").equals("undefined"),"Local command bridge leaked into the website");
                check(((java.lang.foreign.MemorySegment)field(remote,"session")).address()!=0,"Website did not get an isolated session");
                remote.evaluate("localStorage.setItem('companionIsolationProbe','remote')");
                check(chrome().evaluate("(function(){try{return localStorage.getItem('companionIsolationProbe')===null}catch(error){return error.name==='SecurityError'}})()").equals("true"),"Website shares local UI storage");
                int x=(int)field(screen,"x"),y=(int)field(screen,"y"),w=(int)field(screen,"w"),h=(int)field(screen,"h");
                scroll=Double.parseDouble(remote.evaluate("String(scrollY)"));
                WebUi.wheel(screen,x+w/2.0,y+h/2.0,0,-5);phase=1;age=0;
            }else if(phase==1&&age>10){
                check(Double.parseDouble(remote.evaluate("String(scrollY)"))>scroll,"Wheel-down failed to scroll the real website down");
                String[] center=remote.evaluate("(function(){var e=Array.from(document.querySelectorAll('input')).find(function(n){return n.getBoundingClientRect().width>0});window.wikiProbeInput=e;e.scrollIntoView({block:'center'});var r=e.getBoundingClientRect();return (r.left+r.width/2)+','+(r.top+r.height/2)})()").split(",");
                int x=(int)field(screen,"x"),y=(int)field(screen,"y"),w=(int)field(screen,"w"),h=(int)field(screen,"h");
                double mx=x+Double.parseDouble(center[0])*remote.scale()*w/remote.width(),my=y+Double.parseDouble(center[1])*remote.scale()*h/remote.height();
                WebUi.mouse(screen,1,mx,my,0);WebUi.mouse(screen,2,mx,my,0);
                for(int cp:"prestige".codePoints().toArray())check(screen.charTyped(new net.minecraft.client.input.CharacterEvent(cp)),"Character not routed to website");
                phase=7;age=0;
            }else if(phase==7&&age>10){
                check(remote.evaluate("wikiProbeInput.value").equals("prestige"),"Actual website search did not receive text");
                screen.keyPressed(new net.minecraft.client.input.KeyEvent(com.mojang.blaze3d.platform.InputConstants.KEY_A,0,com.mojang.blaze3d.platform.InputConstants.MOD_CONTROL));
                screen.keyPressed(new net.minecraft.client.input.KeyEvent(com.mojang.blaze3d.platform.InputConstants.KEY_BACKSPACE,0,0));phase=8;age=0;
            }else if(phase==8&&age>10){
                check(remote.evaluate("wikiProbeInput.value").isEmpty(),"Website search editing failed");originalScale=remote.scale();
                chrome().evaluate("document.querySelector('[data-action=larger]').click()");phase=9;age=0;
            }else if(phase==9&&age>10){
                check(remote.scale()>originalScale,"Website zoom did not increase");
                chrome().evaluate("document.querySelector('[data-action=smaller]').click()");phase=10;age=0;
            }else if(phase==10&&age>10){
                check(Math.abs(remote.scale()-originalScale)<.001,"Website zoom did not return to default");
                remote.evaluate("document.querySelector('a[href=\"#progression\"]').click()");phase=2;age=0;
            }else if(phase==2&&age>20){
                check(remote.evaluate("(function(){var r=document.getElementById('progression').getBoundingClientRect();return r.top<innerHeight&&r.bottom>0})()").equals("true"),"Actual wiki anchor did not scroll to progression");
                net.minecraft.client.Screenshot.takeScreenshot(mc.gameRenderer.mainRenderTarget(),image->{try{image.writeToFile(Path.of(System.getProperty("companion.uilab.root"),"build","live-wiki-"+api.minecraftVersion()+".png"));}catch(Exception failure){throw new IllegalStateException(failure);}finally{image.close();}});
                remote.loadUrl("https://mineritecommunity.fr/guides/");phase=3;age=0;
            }else if(phase==3&&age>15&&!remote.loading()&&remote.url().contains("/guides/")){
                check(remote.canGoBack(),"Website history missing");
                chrome().evaluate("document.querySelector('[data-action=previous]').click()");phase=4;age=0;
            }else if(phase==4&&age>15&&!remote.loading()&&remote.url().contains("/wiki/")){
                check(remote.canGoForward(),"Forward history missing");
                chrome().evaluate("document.querySelector('[data-action=next]').click()");phase=6;age=0;
            }else if(phase==6&&age>15&&!remote.loading()&&remote.url().contains("/guides/")){
                chrome().evaluate("document.querySelector('[data-action=offline]').click()");phase=5;age=0;
            }else if(phase==5&&age>10){
                check(mc.gui.screen() instanceof kiru.swing.wiki.WikiScreen,"Offline fallback failed");
                check(field(screen,"website")==null,"Remote view survived closing the browser");
                check(WebUi.active(mc.gui.screen()),"Local UI did not survive closing isolated website session");
                System.out.println("LIVE_WIKI_BROWSER_SMOKE_PASSED "+api.minecraftVersion()+" actual website, wheel, search typing/editing, zoom, anchors, back, forward, isolated storage, no command bridge, offline fallback and disposal");done=true;mc.stop();
            }
        }catch(Throwable failure){failure.printStackTrace();System.out.println("LIVE_WIKI_BROWSER_SMOKE_FAILED");done=true;mc.stop();}});
    }
    private WikiBrowserSmoke(){}
}
