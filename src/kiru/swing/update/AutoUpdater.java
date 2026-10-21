package kiru.swing.update;

import com.google.gson.*;
import java.io.*;
import java.net.URI;
import java.net.http.*;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import java.util.jar.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;

public final class AutoUpdater {
    public enum State { IDLE,CHECKING,AVAILABLE,CURRENT,DOWNLOADING,READY,FAILED,DEVELOPMENT }
    private static final ExecutorService worker=Executors.newSingleThreadExecutor(r->{var t=new Thread(r,"Minerite update checker");t.setDaemon(true);return t;});
    private static final HttpClient http=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).followRedirects(HttpClient.Redirect.NEVER).build();
    private static volatile State state=State.IDLE;
    private static volatile UpdateRules.Candidate candidate;
    private static volatile long received;
    private static boolean shown;
    public static String current(){return FabricLoader.getInstance().getModContainer(UpdateRules.MOD_ID).orElseThrow().getMetadata().getVersion().getFriendlyString();}
    public static State state(){return state;}
    public static UpdateRules.Candidate candidate(){return candidate;}
    public static UpdateSettings settings(){return kiru.swing.modules.ModuleSettings.data.updates;}
    public static double progress(){var update=candidate;return update==null?0:Math.clamp(received/(double)update.size(),0,1);}
    public static void initialize(){if(settings().checkAtStartup)check();}
    public static synchronized void check(){
        if(state==State.CHECKING||state==State.DOWNLOADING||state==State.READY)return;
        state=State.CHECKING;candidate=null;
        worker.execute(()->{try{
            if(installation()==null){state=State.DEVELOPMENT;return;}
            boolean previews=settings().developerMode;
            URI endpoint=URI.create("https://api.github.com/repos/"+UpdateRules.REPOSITORY+UpdateRules.releasePath(previews));
            var response=request(endpoint,false,HttpResponse.BodyHandlers.ofByteArray(),1048576);var releases=new JsonArray();
            if(response.statusCode()==200){var parsed=JsonParser.parseString(new String(response.body(),java.nio.charset.StandardCharsets.UTF_8));if(parsed.isJsonArray())releases=parsed.getAsJsonArray();else releases.add(parsed);}
            if(settings().developerMode!=previews){state=State.IDLE;check();return;}
            candidate=UpdateRules.select(releases,current(),previews);
            state=candidate==null?State.CURRENT:State.AVAILABLE;
        }catch(Exception failure){fail(failure);}});
    }
    public static void tick(){
        if(state!=State.AVAILABLE||shown)return;var mc=Minecraft.getInstance();
        if(mc.gui.screen() instanceof TitleScreen parent&&mc.gui.overlay()==null){shown=true;mc.gui.setScreen(new UpdateScreen(parent));}
    }
    public static void later(){shown=true;}
    public static void channelChanged(){shown=false;check();}
    public static synchronized void accept(){
        if(state!=State.AVAILABLE||candidate==null||kiru.swing.addons.NativeAddonManager.busyOrPending())return;
        var approved=candidate;state=State.DOWNLOADING;received=0;shown=true;
        worker.execute(()->{Path partial=null;try{
            Path old=installation();if(old==null)throw new IOException("Development installation");
            Path folder=FabricLoader.getInstance().getConfigDir().resolve("minerite-companion/updates").toAbsolutePath().normalize();Files.createDirectories(folder);
            partial=folder.resolve("download.part");Path staged=folder.resolve(UpdateRules.filename(approved.version())+".download");
            request(approved.url(),true,HttpDownloads.progress(HttpResponse.BodyHandlers.ofFile(partial,StandardOpenOption.CREATE,StandardOpenOption.WRITE,StandardOpenOption.TRUNCATE_EXISTING),value->received=value),approved.size());
            UpdateInstaller.validate(partial,approved.sha256(),approved.size(),approved.version());
            try(var jar=new JarFile(partial.toFile())){var metadata=JsonParser.parseString(new String(jar.getInputStream(jar.getJarEntry("fabric.mod.json")).readAllBytes(),java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
                if(!UpdateRules.companionId(metadata.get("id").getAsString())||!approved.version().equals(metadata.get("version").getAsString())||!UpdateRules.MINECRAFT.equals(metadata.getAsJsonObject("depends").get("minecraft").getAsString()))throw new IOException("Incompatible update");
                if(!UpdateCompatibility.matches(metadata,id->id.equals("java")?Integer.toString(Runtime.version().feature()):FabricLoader.getInstance().getModContainer(id).map(mod->mod.getMetadata().getVersion().getFriendlyString()).orElse(null)))throw new IOException("Update dependencies are not satisfied");}
            Files.move(partial,staged,StandardCopyOption.REPLACE_EXISTING);partial=null;
            Path helper=folder.resolve("installer.jar");try(var out=new JarOutputStream(Files.newOutputStream(helper));var bytes=UpdateInstaller.class.getResourceAsStream("UpdateInstaller.class")){
                if(bytes==null)throw new IOException("Missing installer");out.putNextEntry(new JarEntry("kiru/swing/update/UpdateInstaller.class"));bytes.transferTo(out);out.closeEntry();
            }
            var properties=new Properties();properties.setProperty("schema","1");properties.setProperty("stage",staged.toString());properties.setProperty("old",old.toString());properties.setProperty("mods",old.getParent().toString());properties.setProperty("oldSha256",UpdateInstaller.hash(old));properties.setProperty("sha256",approved.sha256());properties.setProperty("version",approved.version());properties.setProperty("size",Long.toString(approved.size()));
            Path plan=folder.resolve("pending.properties"),tmp=folder.resolve("pending.tmp");try(var out=Files.newOutputStream(tmp)){properties.store(out,null);}Files.move(tmp,plan,StandardCopyOption.REPLACE_EXISTING);
            String executable=System.getProperty("os.name").toLowerCase(Locale.ROOT).contains("win")?"javaw.exe":"java";
            Path java=Path.of(System.getProperty("java.home"),"bin",executable);
            new ProcessBuilder(java.toString(),"-cp",helper.toString(),UpdateInstaller.class.getName(),plan.toString(),Long.toString(ProcessHandle.current().pid())).directory(folder.toFile()).redirectErrorStream(true).redirectOutput(folder.resolve("installer.log").toFile()).start();
            state=State.READY;
        }catch(Exception failure){if(partial!=null)try{Files.deleteIfExists(partial);}catch(IOException ignored){}fail(failure);}});
    }
    private static Path installation()throws IOException{
        var loader=FabricLoader.getInstance();if(loader.isDevelopmentEnvironment())return null;
        var paths=loader.getModContainer(UpdateRules.MOD_ID).orElseThrow().getOrigin().getPaths();if(paths.size()!=1)return null;
        Path path=paths.getFirst().toAbsolutePath().normalize(),mods=loader.getGameDir().resolve("mods").toAbsolutePath().normalize();
        return Files.isRegularFile(path,LinkOption.NOFOLLOW_LINKS)&&!Files.isSymbolicLink(path)&&path.startsWith(mods)&&path.getFileName().toString().endsWith(".jar")?path:null;
    }
    private static <T> HttpResponse<T> request(URI initial,boolean binary,HttpResponse.BodyHandler<T> handler,long limit)throws IOException,InterruptedException{
        URI uri=initial;
        for(int redirects=0;redirects<5;redirects++){
            if(binary&&!UpdateRules.redirect(uri))throw new IOException("Untrusted download host");
            var builder=HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(30)).header("User-Agent","Minerite-Companion/"+current()).header("Accept",binary?"application/octet-stream":"application/vnd.github+json");
            var response=HttpDownloads.send(http,builder.GET().build(),handler,limit,Duration.ofSeconds(binary?120:20));
            if(response.statusCode()==200||!binary&&response.statusCode()==404)return response;
            if(binary&&Set.of(301,302,303,307,308).contains(response.statusCode())){uri=uri.resolve(response.headers().firstValue("location").orElseThrow(()->new IOException("Missing redirect")));continue;}
            throw new IOException("Update service returned HTTP "+response.statusCode());
        }
        throw new IOException("Too many download redirects");
    }
    private static void fail(Exception failure){state=State.FAILED;System.getLogger("MineriteUpdater").log(System.Logger.Level.WARNING,"Update unavailable: "+failure.getClass().getSimpleName());}
    private AutoUpdater(){}
}
