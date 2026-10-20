package kiru.swing.update;

import java.io.*;
import java.net.URI;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;

public final class PatchNotesService {
    private static volatile List<PatchNotesCatalog.Release> releases=load();
    private static boolean requested;
    public static List<PatchNotesCatalog.Release> releases(){return releases;}
    private static List<PatchNotesCatalog.Release> load(){
        try(var stream=PatchNotesService.class.getResourceAsStream("/assets/kiru/patch-notes.json")){return stream==null?List.of():PatchNotesCatalog.read(new InputStreamReader(stream,StandardCharsets.UTF_8));}catch(Exception ignored){return List.of();}
    }
    public static synchronized void refresh(){
        if(requested)return;requested=true;
        var thread=new Thread(()->{try{
            var http=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
            var request=HttpRequest.newBuilder(URI.create("https://raw.githubusercontent.com/"+UpdateRules.REPOSITORY+"/main/assets/kiru/patch-notes.json")).timeout(Duration.ofSeconds(15)).header("User-Agent","Minerite-Companion").GET().build();
            var response=HttpDownloads.send(http,request,HttpResponse.BodyHandlers.ofByteArray(),524288,Duration.ofSeconds(15));
            if(response.statusCode()!=200)return;var updated=PatchNotesCatalog.read(new StringReader(new String(response.body(),StandardCharsets.UTF_8)));if(!updated.isEmpty())releases=updated;
        }catch(Exception ignored){}},"Minerite patch notes");thread.setDaemon(true);thread.start();
    }
    private PatchNotesService(){}
}
