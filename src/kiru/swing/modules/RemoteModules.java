package kiru.swing.modules;

import java.net.URI;
import java.net.http.*;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

public final class RemoteModules {
    private static volatile Map<String,String> disabled=Map.of();
    private static final ScheduledExecutorService worker=Executors.newSingleThreadScheduledExecutor(r->{var t=new Thread(r,"Minerite module policy");t.setDaemon(true);return t;});
    private static final URI ENDPOINT=URI.create("https://raw.githubusercontent.com/SpirtySprite/minerite-companion/main/docs/module-policy.json");
    private static final HttpClient client=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).followRedirects(HttpClient.Redirect.NEVER).build();
    private static Path cache;
    private static String version;
    private static long revision;
    public static boolean allowed(String id){return !disabled.containsKey(id)&&(!id.equals("smartauto")||!disabled.containsKey("auto"));}
    public static String reason(String id){return disabled.getOrDefault(id,id.equals("smartauto")?disabled.getOrDefault("auto",""):"");}
    public static long revision(){return revision;}
    public static void initialize(){
        version=kiru.swing.update.AutoUpdater.current();cache=FabricLoader.getInstance().getConfigDir().resolve("minerite-companion/module-policy.json");
        try{if(Files.isRegularFile(cache)&&Files.size(cache)<=32768)disabled=ModulePolicy.applicable(ModulePolicy.parse(Files.readString(cache)),version);}catch(Exception ignored){}
        worker.scheduleWithFixedDelay(RemoteModules::refresh,0,60,TimeUnit.SECONDS);
    }
    private static void refresh(){
        try{
            var request=HttpRequest.newBuilder(URI.create(ENDPOINT+"?refresh="+System.currentTimeMillis())).timeout(Duration.ofSeconds(12)).header("Cache-Control","no-cache").header("User-Agent","Minerite-Companion/"+version).GET().build();
            var response=kiru.swing.update.HttpDownloads.send(client,request,HttpResponse.BodyHandlers.ofByteArray(),32768,Duration.ofSeconds(15));
            if(response.statusCode()!=200)throw new java.io.IOException("Policy HTTP "+response.statusCode());
            String json=new String(response.body(),java.nio.charset.StandardCharsets.UTF_8);
            var next=ModulePolicy.applicable(ModulePolicy.parse(json),version);
            Minecraft.getInstance().execute(()->apply(next));
            Files.createDirectories(cache.getParent());Path tmp=cache.resolveSibling("module-policy.tmp");Files.writeString(tmp,json);Files.move(tmp,cache,StandardCopyOption.REPLACE_EXISTING);
        }catch(Exception failure){System.getLogger("MineriteModules").log(System.Logger.Level.DEBUG,"Module policy unavailable; keeping last known policy");}
    }
    private static void apply(Map<String,String> next){
        if(disabled.equals(next))return;
        var previous=disabled;disabled=next;revision++;
        enforce();
        var mc=Minecraft.getInstance();
        if(!Objects.equals(previous.get("textures"),next.get("textures")))mc.reloadResourcePacks();
        var screen=mc.gui.screen();
        if(screen!=null&&!next.keySet().stream().allMatch(previous::containsKey)){
            if(mc.player!=null)mc.player.closeContainer();
            mc.gui.setScreen(new HubScreen());
        }
    }
    public static void enforce(){if(!allowed("auto"))AutoMining.stop();if(!allowed("smartauto"))SmartMining.stop("Désactivé par l’administrateur");}
    public static boolean chat(){return allowed("chat")&&ModuleSettings.data.chatStyle.enabled;}
    private RemoteModules(){}
}
