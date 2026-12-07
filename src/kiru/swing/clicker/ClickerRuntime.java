package kiru.swing.clicker;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.Identifier;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import kiru.swing.modules.ModuleSettings;
import kiru.swing.modules.RemoteModules;

public final class ClickerRuntime {
    private static ClickerGame game;
    private static ClickerStore store;
    private static KeyMapping key;
    private static final AtomicReference<String> pending=new AtomicReference<>();
    private static final ScheduledExecutorService writer=Executors.newSingleThreadScheduledExecutor(r->{var t=new Thread(r,"Companion clicker saves");t.setDaemon(true);return t;});
    private static final long inputOrigin=System.nanoTime();
    private static final Object writeLock=new Object();
    private static long tickAt,saveAt,lastWall,retryAt;
    private static int writeFailures;
    private static volatile boolean closing;
    private static boolean readOnly,wasEarning;
    private static String notice="",packNotice="";
    private static double offlineSeconds,offlineCoins,offlineBlocks;
    private static long actionSequence;
    public static void initialize(){
        store=new ClickerStore(FabricLoader.getInstance().getConfigDir().resolve("minerite-clicker/progress.json"));
        key=KeyMappingHelper.registerKeyMapping(new KeyMapping("key.kiru.clicker",com.mojang.blaze3d.platform.InputConstants.UNKNOWN.getValue(),KeyMapping.Category.register(Identifier.fromNamespaceAndPath("kiru","clicker"))));
        ClientTickEvents.END_CLIENT_TICK.register(mc->{tick();while(key.consumeClick())if(mc.gui.screen()==null)open(null);});
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc->close());
        writer.scheduleWithFixedDelay(ClickerRuntime::writePending,1,1,TimeUnit.SECONDS);
    }
    private static void load(){
        if(game!=null)return;var loaded=store.load();game=new ClickerGame(loaded.state());readOnly=loaded.readOnly();notice=loaded.warning();
        long now=System.currentTimeMillis();lastWall=Math.max(now,loaded.savedAt());
        if(loaded.earning()&&enabled()&&now>loaded.savedAt()&&loaded.savedAt()>0){
            double beforeCoins=game.state().coins,beforeBlocks=game.state().blocks;
            offlineSeconds=game.advanceOffline(Math.min(ClickerGame.OFFLINE_LIMIT,(now-loaded.savedAt())/1000.0));
            offlineCoins=Math.max(0,game.state().coins-beforeCoins);offlineBlocks=Math.max(0,game.state().blocks-beforeBlocks);
        }
        tickAt=System.nanoTime();saveAt=tickAt;wasEarning=enabled();
        if(!readOnly){
            String snapshot=ClickerStore.snapshot(game.state(),lastWall,enabled());
            try{store.write(snapshot);}
            catch(Exception failure){
                var checked=store.load();
                if(checked.readOnly()){readOnly=true;wasEarning=false;notice=checked.warning();}
                else{pending.set(snapshot);notice="La sauvegarde est temporairement indisponible.";}
            }
        }
    }
    public static ClickerGame game(){load();return game;}
    public static boolean enabled(){return !readOnly&&ModuleSettings.data.clickerEnabled&&RemoteModules.allowed("clicker");}
    public static boolean canEnable(){return !readOnly&&RemoteModules.allowed("clicker");}
    public static void enabled(boolean value){
        load();tick();
        if(value&&!canEnable())return;
        ModuleSettings.data.clickerEnabled=value;ModuleSettings.save();
        tickAt=System.nanoTime();wasEarning=enabled();save();
    }
    public static void tick(){
        if(game==null){load();return;}
        if(closing)return;
        long now=System.nanoTime();double seconds=Math.max(0,(now-tickAt)/1_000_000_000.0);tickAt=now;
        boolean earning=enabled();
        if(earning&&wasEarning){
            if(seconds>5){
                double beforeCoins=game.state().coins,beforeBlocks=game.state().blocks;
                offlineSeconds=game.advanceOffline(Math.min(ClickerGame.OFFLINE_LIMIT,seconds));
                offlineCoins=Math.max(0,game.state().coins-beforeCoins);
                offlineBlocks=Math.max(0,game.state().blocks-beforeBlocks);
                save();
            }else game.advance(seconds);
        }
        if(earning!=wasEarning){wasEarning=earning;save();}
        if(now-saveAt>10_000_000_000L){save();saveAt=now;}
    }
    public static void open(Screen parent){
        load();if(!RemoteModules.allowed("clicker"))return;
        Minecraft.getInstance().gui.setScreen(new ClickerScreen(parent));
    }
    public static boolean action(String id,String value){
        load();tick();if(id==null||closing||!RemoteModules.allowed("clicker"))return false;
        if("enable".equals(id)){if(!canEnable())return false;enabled(true);return enabled();}
        if(id.equals("dismissOffline")){offlineSeconds=offlineCoins=offlineBlocks=0;return true;}
        if(!enabled())return false;
        boolean changed=false;
        try{
            changed=switch(id){
                case "mine"->game.click(inputMillis());
                case "buy"->{var data=com.google.gson.JsonParser.parseString(value).getAsJsonObject();yield game.buy(data.get("id").getAsString(),data.has("amount")?data.get("amount").getAsInt():1);}
                case "zone"->{if(!game.zoneUnlocked(value))game.unlockZone(value);yield game.selectZone(value);}
                case "research"->game.research(value);
                case "claim"->game.claim(value);
                case "ability"->game.activate(value,inputMillis());
                case "prestige"->"confirm".equals(value)&&game.prestige();
                case "legacy"->"confirm".equals(value)&&ClickerLegacy.reset(game.state());
                case "restart"->"confirm".equals(value)&&restart();
                case "legacyResearch"->ClickerLegacy.buy(game.state(),value);
                case "pack"->{var draws=ClickerPacks.open(game.state(),value);if(!draws.isEmpty())packNotice=draws.stream().map(draw->{var card=ClickerPacks.card(draw.cardId());return card.name()+" · niv. "+draw.level()+(draw.upgraded()?" ↑":"")+(draw.converted()?" · converti en essence":"");}).collect(java.util.stream.Collectors.joining("   /   "));yield !draws.isEmpty();}
                default->id.startsWith("camp:")&&ClickerAdventure.action(game.state(),id.substring(5),value);
            };
        }catch(RuntimeException invalid){return false;}
        if(changed){actionSequence++;if(!id.equals("restart")&&!notice.equals("La sauvegarde est temporairement indisponible."))notice="";if(!id.equals("mine"))save();}
        return changed;
    }
    private static boolean restart(){
        synchronized(writeLock){
            try{
                long now=System.currentTimeMillis();
                store.archive(ClickerStore.snapshot(game.state(),now,enabled()));
                var fresh=new ClickerGame(new ClickerState());
                store.write(ClickerStore.snapshot(fresh.state(),now,enabled()));
                pending.set(null);game=fresh;packNotice="";offlineSeconds=offlineCoins=offlineBlocks=0;
                tickAt=System.nanoTime();saveAt=tickAt;lastWall=now;wasEarning=enabled();
                notice="Nouvelle partie. La précédente a été conservée dans le dossier archives.";
                return true;
            }catch(java.io.IOException failure){notice="Impossible de créer une archive. Votre partie a été conservée.";return false;}
        }
    }
    private static long inputMillis(){return Math.max(0,(System.nanoTime()-inputOrigin)/1_000_000);}
    public static void save(){
        if(game==null||store==null||readOnly||closing)return;
        lastWall=Math.max(lastWall,System.currentTimeMillis());
        pending.set(ClickerStore.snapshot(game.state(),lastWall,enabled()));
    }
    private static void writePending(){writePending(false);}
    private static void writePending(boolean flush){
        synchronized(writeLock){
            if(!flush&&retryAt!=0&&System.nanoTime()-retryAt<0)return;
            String snapshot=pending.getAndSet(null);
            if(snapshot==null)return;
            try{
                store.write(snapshot);
                if(writeFailures>0)Minecraft.getInstance().execute(()->{if(notice.equals("La sauvegarde est temporairement indisponible."))notice="";});
                writeFailures=0;retryAt=0;
            }catch(Exception failure){
                var checked=store.load();
                if(checked.readOnly()){
                    pending.set(null);
                    Minecraft.getInstance().execute(()->{readOnly=true;wasEarning=false;notice=checked.warning();});
                    return;
                }
                pending.compareAndSet(null,snapshot);
                writeFailures=Math.min(4,writeFailures+1);
                long delay=switch(writeFailures){case 1->5;case 2->15;case 3->30;default->60;};
                retryAt=System.nanoTime()+TimeUnit.SECONDS.toNanos(delay);
                Minecraft.getInstance().execute(()->notice="La sauvegarde est temporairement indisponible.");
                if(writeFailures==1)System.getLogger("Companion clicker").log(System.Logger.Level.WARNING,"Impossible d enregistrer la mine de poche",failure);
            }
        }
    }
    public static void close(){
        if(closing)return;
        if(game!=null){tick();save();}
        closing=true;
        writer.execute(()->writePending(true));
        writer.shutdown();
        try{
            if(!writer.awaitTermination(5,TimeUnit.SECONDS))System.getLogger("Companion clicker").log(System.Logger.Level.WARNING,"La sauvegarde de la mine de poche est encore en cours.");
        }catch(InterruptedException interrupted){Thread.currentThread().interrupt();}
    }
    public static void minedBlock(){var mc=Minecraft.getInstance();var server=mc.getCurrentServer();if(game!=null&&enabled()&&server!=null&&(server.ip.equalsIgnoreCase("minerite.fr")||server.ip.toLowerCase(java.util.Locale.ROOT).endsWith(".minerite.fr")||server.ip.toLowerCase(java.util.Locale.ROOT).matches("(?:[a-z0-9-]+\\.)*minerite\\.fr:[0-9]+")))ClickerPacks.awardMining(game.state(),1);}
    public static String packNotice(){return packNotice;}
    public static String notice(){return notice;}
    public static double offlineSeconds(){return offlineSeconds;}
    public static double offlineCoins(){return offlineCoins;}
    public static double offlineBlocks(){return offlineBlocks;}
    public static long sequence(){return actionSequence;}
    private ClickerRuntime(){}
}
