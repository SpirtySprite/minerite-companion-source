package kiru.swing.addons;

import com.google.gson.*;
import java.io.*;
import java.net.URI;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import java.util.jar.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

public final class NativeAddonManager {
    public enum State { DOWNLOADING,READY,FAILED,CANCELLED }
    public static final class Job {
        public final NativeAddonCatalogue.Entry entry;
        public volatile State state=State.DOWNLOADING;
        public volatile long received;
        public volatile Path plan;
        public volatile boolean cancelled;
        public volatile String message="Téléchargement en cours…";
        private JsonObject metadata;
        private Job(NativeAddonCatalogue.Entry entry){this.entry=entry;}
    }
    private static final ExecutorService io=Executors.newSingleThreadExecutor(task->{var thread=new Thread(task,"Companion Java catalogue");thread.setDaemon(true);return thread;});
    private static final HttpClient http=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).followRedirects(HttpClient.Redirect.NEVER).build();
    private static final Map<String,Job> jobs=new ConcurrentHashMap<>();
    private static volatile List<NativeAddonCatalogue.Entry> entries=List.of();
    private static volatile boolean checking,started,shown;
    private static long nextRefresh;
    public static volatile String status="Catalogue Java en attente";
    private static final Path ROOT=FabricLoader.getInstance().getConfigDir().resolve("minerite-companion/java-addons/updates").toAbsolutePath().normalize();
    public static void initialize(){net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STARTED.register(client->{started=true;refresh();});}
    private static void changed(){Minecraft.getInstance().execute(()->AddonManager.revision++);}
    public static List<NativeAddonCatalogue.Entry> available(){return entries;}
    public static List<Job> jobs(){return jobs.values().stream().sorted(Comparator.comparing(job->job.entry.name())).toList();}
    public static Job job(String id){return jobs.get(id);}
    public static boolean checking(){return checking;}
    public static boolean busyOrPending(){return jobs.values().stream().anyMatch(job->job.state==State.DOWNLOADING||job.state==State.READY);}
    public static String installedVersion(String id){return FabricLoader.getInstance().getModContainer(id).filter(mod->mod.getMetadata().getId().equals(id)).map(mod->mod.getMetadata().getVersion().getFriendlyString()).orElse(null);}
    private static String dependency(String id){return id.equals("java")?Integer.toString(Runtime.version().feature()):id.equals("minecraft")?kiru.swing.MinecraftTarget.VERSION:FabricLoader.getInstance().getModContainer(id).map(mod->mod.getMetadata().getVersion().getFriendlyString()).orElse(null);}
    public static boolean conflict(NativeAddonCatalogue.Entry entry){return FabricLoader.getInstance().getModContainer(entry.id()).isPresent()&&JavaAddons.installed().stream().noneMatch(addon->addon.id.equals(entry.id()));}
    public static boolean compatible(NativeAddonCatalogue.Entry entry){return !conflict(entry)&&NativeAddonCatalogue.compatible(entry,NativeAddonManager::dependency);}
    public static boolean newer(NativeAddonCatalogue.Entry entry){var installed=installedVersion(entry.id());return installed==null||NativeAddonCatalogue.compare(entry.version(),installed)>0;}
    public static List<NativeAddonCatalogue.Entry> updates(){return entries.stream().filter(entry->installedVersion(entry.id())!=null&&newer(entry)&&compatible(entry)).toList();}
    public static boolean coreUpdateBusy(){var state=kiru.swing.update.AutoUpdater.state();return state==kiru.swing.update.AutoUpdater.State.DOWNLOADING||state==kiru.swing.update.AutoUpdater.State.READY;}
    public static String action(NativeAddonCatalogue.Entry entry){var job=job(entry.id());if(job!=null){if(job.state==State.DOWNLOADING)return Math.round(job.received*100.0/entry.size())+" %";if(job.state==State.READY)return "Prête · redémarrer";}if(!compatible(entry))return "Dépendances requises";if(!newer(entry))return "Installée";return installedVersion(entry.id())==null?"Installer":"Mettre à jour";}
    public static void refresh(){
        if(checking||!AddonManager.allowed())return;checking=true;nextRefresh=System.currentTimeMillis()+60000;changed();
        io.execute(()->{try{
            var latest=new LinkedHashMap<String,NativeAddonCatalogue.Entry>();String cursor="";var visited=new HashSet<String>();
            for(int page=0;page<64;page++){
                URI uri=URI.create(NativeAddonCatalogue.API+"/catalogue?minecraft="+kiru.swing.MinecraftTarget.VERSION+(cursor.isEmpty()?"":"&cursor="+cursor));
                var data=NativeAddonCatalogue.parse(text(uri,524288));
                for(var entry:data.entries())if(entry.minecraft().contains(kiru.swing.MinecraftTarget.VERSION)){var previous=latest.get(entry.id());if(previous==null||compatible(entry)&&!compatible(previous)||compatible(entry)==compatible(previous)&&NativeAddonCatalogue.compare(entry.version(),previous.version())>0)latest.put(entry.id(),entry);}
                cursor=data.cursor();if(cursor.isEmpty())break;if(!visited.add(cursor)||page==63)throw new IOException("Catalogue pagination limit");
            }
            entries=latest.values().stream().sorted(Comparator.comparing(NativeAddonCatalogue.Entry::name)).toList();status="Catalogue Java à jour";
        }catch(Exception failure){status="Catalogue Java indisponible · réessayez plus tard";}finally{checking=false;changed();}});
    }
    public static void tick(){
        if(!started)return;
        if(!AddonManager.allowed()){for(var job:jobs())if(job.state==State.READY||job.state==State.DOWNLOADING)cancel(job.entry.id());return;}
        if(System.currentTimeMillis()>=nextRefresh&&!checking)refresh();
        var mc=Minecraft.getInstance();
        if(!shown&&!checking&&!updates().isEmpty()&&!coreUpdateBusy()&&mc.gui.screen() instanceof net.minecraft.client.gui.screens.TitleScreen parent&&mc.gui.overlay()==null){shown=true;mc.gui.setScreen(new NativeAddonsScreen(parent,true));}
    }
    public static void queue(NativeAddonCatalogue.Entry entry){
        if(!AddonManager.allowed()||coreUpdateBusy()||!entries.contains(entry)||!compatible(entry)||!newer(entry))return;
        var previous=job(entry.id());if(previous!=null&&(previous.state==State.READY||previous.state==State.DOWNLOADING))return;
        var job=new Job(entry);jobs.put(entry.id(),job);changed();
        io.execute(()->download(job));
    }
    private static void download(Job job){
        Path partial=null;
        try{
            if(job.cancelled)return;
            if(!AddonManager.allowed()||coreUpdateBusy())throw new IOException("Installation bloquée par un autre changement");
            var entry=approved(job.entry);
            Path mods=FabricLoader.getInstance().getGameDir().resolve("mods").toAbsolutePath().normalize();Files.createDirectories(mods);mods=mods.toRealPath();
            Path old=null;var installed=FabricLoader.getInstance().getModContainer(entry.id());
            if(installed.isPresent()){
                var paths=installed.get().getOrigin().getPaths();if(paths.size()!=1)throw new IOException("Cette installation doit être mise à jour manuellement");
                old=paths.getFirst().toAbsolutePath().normalize();if(!old.getParent().toRealPath().equals(mods)||Files.isSymbolicLink(old)||!Files.isRegularFile(old,LinkOption.NOFOLLOW_LINKS))throw new IOException("Le JAR installé ne se trouve pas directement dans mods");
            }
            Path directory=ROOT.resolve(UUID.randomUUID().toString());Files.createDirectories(directory);partial=directory.resolve("download.part");
            var response=kiru.swing.update.HttpDownloads.send(http,HttpRequest.newBuilder(entry.download()).timeout(Duration.ofSeconds(30)).header("User-Agent","Minerite-Companion-Java-Addons").GET().build(),kiru.swing.update.HttpDownloads.progress(HttpResponse.BodyHandlers.ofFile(partial,StandardOpenOption.CREATE_NEW,StandardOpenOption.WRITE),value->job.received=value),entry.size(),Duration.ofSeconds(120));
            if(response.statusCode()!=200)throw new IOException("Téléchargement refusé ou version retirée");
            NativeAddonInstaller.validate(partial,entry.id(),entry.version(),entry.sha256(),entry.size());
            var metadata=new Gson().toJsonTree(NativeAddonInstaller.metadata(partial)).getAsJsonObject();
            job.metadata=metadata;
            if(!kiru.swing.update.UpdateCompatibility.matches(metadata,NativeAddonManager::dependency))throw new IOException("Les dépendances du JAR ne sont pas satisfaites");
            if(!compatibleWithOtherMods(metadata,entry.id(),entry.version()))throw new IOException("Cette version est incompatible avec un autre mod installé");
            if(job.cancelled||!AddonManager.allowed())throw new IOException("Installation annulée");
            approved(entry);
            Path staged=directory.resolve("addon.pending");Files.move(partial,staged);partial=null;
            var plan=new Properties();plan.setProperty("schema","1");plan.setProperty("id",entry.id());plan.setProperty("release",entry.release());plan.setProperty("version",entry.version());plan.setProperty("minecraft",kiru.swing.MinecraftTarget.VERSION);plan.setProperty("stage",staged.toString());plan.setProperty("mods",mods.toString());plan.setProperty("sha256",entry.sha256());plan.setProperty("size",Long.toString(entry.size()));plan.setProperty("old",old==null?"":old.toString());if(old!=null)plan.setProperty("oldSha256",NativeAddonInstaller.hash(old));
            Path file=directory.resolve("pending.properties"),temporary=directory.resolve("pending.tmp");try(var output=Files.newOutputStream(temporary)){plan.store(output,null);}Files.move(temporary,file);job.plan=file;
            if(job.cancelled||!AddonManager.allowed()){NativeAddonInstaller.cancel(file);job.state=State.CANCELLED;job.message="Installation annulée";changed();return;}
            Path helper=directory.resolve("installer.jar");NativeAddonInstaller.writeHelper(helper);
            String executable=System.getProperty("os.name").toLowerCase(Locale.ROOT).contains("win")?"javaw.exe":"java";
            Path java=Path.of(System.getProperty("java.home"),"bin",executable);
            new ProcessBuilder(java.toString(),"-cp",helper.toString(),NativeAddonInstaller.class.getName(),file.toString(),Long.toString(ProcessHandle.current().pid())).directory(directory.toFile()).redirectErrorStream(true).redirectOutput(directory.resolve("installer.log").toFile()).start();
            job.state=State.READY;job.message="Prête : installation à la fermeture du jeu";
        }catch(Exception failure){if(partial!=null)try{Files.deleteIfExists(partial);}catch(IOException ignored){}job.state=job.cancelled?State.CANCELLED:State.FAILED;job.message=job.cancelled?"Installation annulée":"Installation impossible : "+failure.getMessage();}
        finally{changed();}
    }
    private static NativeAddonCatalogue.Entry approved(NativeAddonCatalogue.Entry expected)throws IOException,InterruptedException {
        var root=JsonParser.parseString(text(URI.create(NativeAddonCatalogue.API+"/releases/"+expected.release()),131072)).getAsJsonObject();if(root.get("schema").getAsInt()!=1)throw new IOException("Invalid approval response");var actual=NativeAddonCatalogue.entry(root.getAsJsonObject("addon"));if(!actual.equals(expected))throw new IOException("La publication a changé : actualisez le catalogue");return actual;
    }
    private static String text(URI uri,int limit)throws IOException,InterruptedException {var response=kiru.swing.update.HttpDownloads.send(http,HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(20)).header("Cache-Control","no-cache").header("User-Agent","Minerite-Companion-Java-Addons").GET().build(),HttpResponse.BodyHandlers.ofByteArray(),limit,Duration.ofSeconds(25));if(response.statusCode()!=200)throw new IOException("Catalogue ou publication indisponible");return new String(response.body(),StandardCharsets.UTF_8);}
    private static boolean compatibleWithOtherMods(JsonObject proposed,String id,String version){
        java.util.function.Function<String,String> future=key->{if(key.equals(id))return version;var job=jobs.get(key);return job!=null&&(job.state==State.READY||job.state==State.DOWNLOADING)?job.entry.version():dependency(key);};
        if(!kiru.swing.update.UpdateCompatibility.matches(proposed,future))return false;
        for(var job:jobs())if(job.state==State.READY||job.state==State.DOWNLOADING){if(!NativeAddonCatalogue.compatible(job.entry,future))return false;if(job.metadata!=null&&!kiru.swing.update.UpdateCompatibility.matches(job.metadata,future))return false;}
        for(var container:FabricLoader.getInstance().getAllMods()){
            if(container.getMetadata().getId().equals(id))continue;
            for(var dependency:container.getMetadata().getDependencies())if(dependency.getModId().equals(id)){
                try{boolean matches=dependency.matches(net.fabricmc.loader.api.Version.parse(version));if(dependency.getKind()==net.fabricmc.loader.api.metadata.ModDependency.Kind.DEPENDS&&!matches||dependency.getKind()==net.fabricmc.loader.api.metadata.ModDependency.Kind.BREAKS&&matches)return false;}catch(Exception failure){return false;}
            }
        }
        var breaks=proposed.getAsJsonObject("breaks");if(breaks!=null)for(var field:breaks.entrySet()){var actual=future.apply(field.getKey());if(actual!=null){var value=new JsonObject();var dep=new JsonObject();dep.add(field.getKey(),field.getValue());value.add("depends",dep);if(kiru.swing.update.UpdateCompatibility.matches(value,future))return false;}}
        return true;
    }
    public static void cancel(String id){var job=job(id);if(job==null||job.state!=State.DOWNLOADING&&job.state!=State.READY)return;try{if(job.plan!=null)NativeAddonInstaller.cancel(job.plan);job.cancelled=true;job.state=State.CANCELLED;job.message="Installation annulée";}catch(IOException failure){job.message="Annulation impossible : réessayez avant de fermer le jeu";}changed();}
    private NativeAddonManager(){}
}
