package kiru.swing.clicker;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.Strictness;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;

public final class ClickerStore {
    public record Loaded(ClickerState state,long savedAt,boolean earning,boolean readOnly,String warning){}
    private static final Gson JSON=new GsonBuilder().setStrictness(Strictness.STRICT).create();
    private static final int MAX_BYTES=262144;
    private final Path file;
    private boolean readOnly;

    public ClickerStore(Path file){this.file=file.toAbsolutePath().normalize();}

    public synchronized Loaded load(){
        if(readOnly)return future();
        try{return read(file,"");}
        catch(FutureSave newer){return future();}
        catch(IOException invalid){
            try{return read(backup(),"La sauvegarde de secours a été restaurée.");}
            catch(FutureSave newer){return future();}
            catch(IOException unavailable){
                String warning=Files.notExists(file)&&Files.notExists(backup())?"":"La sauvegarde est illisible. Un nouveau départ a été chargé ; le fichier original est conservé.";
                return new Loaded(new ClickerState(),0,false,false,warning);
            }
        }
    }

    private Loaded future(){
        readOnly=true;
        return new Loaded(new ClickerState(),0,false,true,"Cette sauvegarde nécessite une version plus récente du client.");
    }

    private Loaded read(Path path,String warning)throws IOException{
        return decode(StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(readBytes(path))).toString(),warning);
    }

    private static byte[] readBytes(Path path)throws IOException{
        if(Files.size(path)>MAX_BYTES)throw new IOException("Clicker save is too large");
        byte[] bytes;
        try(var stream=Files.newInputStream(path)){bytes=stream.readNBytes(MAX_BYTES+1);}
        if(bytes.length>MAX_BYTES)throw new IOException("Clicker save is too large");
        return bytes;
    }

    private Loaded decode(String source,String warning)throws IOException{
        try{
            JsonElement parsed=JSON.fromJson(source,JsonElement.class);
            if(parsed==null||!parsed.isJsonObject())throw new IOException("Invalid clicker save");
            JsonObject root=parsed.getAsJsonObject();
            long schema=integer(root.get("schema"));
            if(schema>ClickerState.SCHEMA)throw new FutureSave();
            if(schema<1||!root.has("state")||!root.get("state").isJsonObject())throw new IOException("Invalid clicker save");
            JsonObject data=root.getAsJsonObject("state");
            if(data.has("schema")){
                long stateSchema=integer(data.get("schema"));
                if(stateSchema>ClickerState.SCHEMA)throw new FutureSave();
                if(stateSchema<1)throw new IOException("Invalid clicker state version");
            }
            ClickerState state=JSON.fromJson(data,ClickerState.class);
            long time=root.has("savedAt")?Math.max(0,integer(root.get("savedAt"))):0;
            boolean earning=false;
            if(root.has("earning")){
                var value=root.get("earning");
                if(!value.isJsonPrimitive()||!value.getAsJsonPrimitive().isBoolean())throw new IOException("Invalid earning flag");
                earning=value.getAsBoolean();
            }
            return new Loaded(new ClickerGame(state).state(),time,earning,false,warning);
        }catch(RuntimeException invalid){throw new IOException("Invalid clicker save",invalid);}
    }

    private static long integer(JsonElement value)throws IOException{
        try{
            if(value==null||!value.isJsonPrimitive()||!value.getAsJsonPrimitive().isNumber())throw new IOException("Invalid integer");
            return value.getAsBigDecimal().longValueExact();
        }catch(ArithmeticException|NumberFormatException invalid){throw new IOException("Invalid integer",invalid);}
    }

    public static String snapshot(ClickerState state,long savedAt,boolean earning){
        if(state==null)throw new IllegalArgumentException("Missing clicker state");
        var root=new JsonObject();
        root.addProperty("schema",ClickerState.SCHEMA);
        root.addProperty("savedAt",Math.max(0,savedAt));
        root.addProperty("earning",earning);
        root.add("state",JSON.toJsonTree(state));
        return JSON.toJson(root);
    }

    public synchronized Path archive(String snapshot)throws IOException{
        if(readOnly)throw new IOException("Clicker save belongs to a newer version");
        if(snapshot==null||snapshot.length()>MAX_BYTES)throw new IOException("Invalid archive");
        byte[] bytes=snapshot.getBytes(StandardCharsets.UTF_8);
        if(bytes.length>MAX_BYTES)throw new IOException("Clicker save is too large");
        decode(snapshot,"");
        Path directory=file.getParent().resolve("archives");Files.createDirectories(directory);
        Path target=directory.resolve("partie-"+java.time.Instant.now().toEpochMilli()+"-"+java.util.UUID.randomUUID()+".json");
        atomicWrite(target,bytes);return target;
    }

    public synchronized void write(String snapshot)throws IOException{
        if(readOnly)throw new IOException("Clicker save belongs to a newer version");
        if(snapshot==null||snapshot.length()>MAX_BYTES)throw new IOException("Clicker save is too large or missing");
        byte[] bytes=snapshot.getBytes(StandardCharsets.UTF_8);
        if(bytes.length>MAX_BYTES)throw new IOException("Clicker save is too large");
        decode(snapshot,"");
        Files.createDirectories(file.getParent());
        if(Files.exists(backup())){
            try{read(backup(),"");}
            catch(FutureSave newer){readOnly=true;throw newer;}
            catch(IOException invalid){}
        }
        if(Files.exists(file)){
            boolean valid=false;
            try{read(file,"");valid=true;}
            catch(FutureSave newer){readOnly=true;throw newer;}
            catch(IOException invalid){preserveDamaged();}
            if(valid){
                atomicWrite(backup(),readBytes(file));
            }
        }
        atomicWrite(file,bytes);
    }

    private void preserveDamaged()throws IOException{
        Path damaged=file.resolveSibling(file.getFileName()+".damaged");
        if(Files.exists(damaged))damaged=Files.createTempFile(file.getParent(),file.getFileName()+".damaged-","");
        Files.copy(file,damaged,StandardCopyOption.REPLACE_EXISTING);
    }

    private static void atomicWrite(Path target,byte[] bytes)throws IOException{
        Path temporary=Files.createTempFile(target.getParent(),target.getFileName()+".",".tmp");
        try{
            try(var channel=FileChannel.open(temporary,StandardOpenOption.WRITE)){
                ByteBuffer buffer=ByteBuffer.wrap(bytes);
                while(buffer.hasRemaining())channel.write(buffer);
                channel.force(true);
            }
            try{Files.move(temporary,target,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
            catch(AtomicMoveNotSupportedException unsupported){Files.move(temporary,target,StandardCopyOption.REPLACE_EXISTING);}
        }finally{Files.deleteIfExists(temporary);}
    }

    private Path backup(){return file.resolveSibling(file.getFileName()+".bak");}
    private static final class FutureSave extends IOException{}
}


