package kiru.swing.web;

import com.google.gson.*;
import java.io.*;
import java.nio.channels.FileChannel;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.zip.ZipInputStream;
import net.fabricmc.loader.api.FabricLoader;

public final class WebRuntime {
    public static void initialize(){
        if(Boolean.getBoolean("companion.web.disabled")||System.getProperty("companion.web.sdk")!=null)return;
        if(!System.getProperty("os.name","").toLowerCase(Locale.ROOT).startsWith("windows")||!Set.of("amd64","x86_64").contains(System.getProperty("os.arch","")))return;
        try(var manifest=WebRuntime.class.getResourceAsStream("/third-party/ultralight/runtime.json")){
            if(manifest==null)return;var data=JsonParser.parseReader(new InputStreamReader(manifest,java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();String hash=data.get("sha256").getAsString();if(!hash.matches("[a-f0-9]{64}"))throw new IOException("Invalid runtime digest");
            Path root=FabricLoader.getInstance().getConfigDir().resolve("minerite-companion/runtime/ultralight-1.4.0-"+hash.substring(0,16)).toAbsolutePath().normalize();Files.createDirectories(root);
            try(var channel=FileChannel.open(root.resolve("extract.lock"),StandardOpenOption.CREATE,StandardOpenOption.WRITE);var lock=channel.lock()){
                var files=data.getAsJsonObject("files");boolean ready=true;for(var entry:files.entrySet())if(!valid(target(root,entry.getKey()),entry.getValue().getAsJsonObject())){ready=false;break;}
                if(!ready){byte[] bytes;try(var in=WebRuntime.class.getResourceAsStream("/third-party/ultralight/windows-x64.zip")){if(in==null)throw new IOException("Missing runtime archive");bytes=in.readNBytes(32*1024*1024+1);}if(bytes.length>32*1024*1024||!digest(bytes).equals(hash))throw new IOException("Runtime archive checksum mismatch");
                    var seen=new HashSet<String>();try(var zip=new ZipInputStream(new ByteArrayInputStream(bytes))){java.util.zip.ZipEntry entry;while((entry=zip.getNextEntry())!=null){if(entry.isDirectory())continue;String name=entry.getName();if(!files.has(name)||!seen.add(name))throw new IOException("Unexpected runtime file");var expected=files.getAsJsonObject(name);Path file=target(root,name);int size=expected.get("size").getAsInt();if(size<0||size>64*1024*1024)throw new IOException("Runtime file too large");byte[] content=zip.readNBytes(size+1);if(content.length!=size||!digest(content).equals(expected.get("sha256").getAsString()))throw new IOException("Runtime file checksum mismatch");Files.createDirectories(file.getParent());Path temp=Files.createTempFile(file.getParent(),"runtime-",".part");try{Files.write(temp,content);try{Files.move(temp,file,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}catch(AtomicMoveNotSupportedException unsupported){Files.move(temp,file,StandardCopyOption.REPLACE_EXISTING);}}finally{Files.deleteIfExists(temp);}}}if(seen.size()!=files.size())throw new IOException("Incomplete runtime");
                }
            }
            System.setProperty("companion.web.sdk",root.toString());
        }catch(Exception failure){System.getLogger("MineriteCompanion").log(System.Logger.Level.WARNING,"Using native menus because the web runtime could not be prepared",failure);}
    }
    private static Path target(Path root,String name)throws IOException{Path file=root.resolve(name).normalize();if(!file.startsWith(root)||name.contains("\\")||name.startsWith("/")||name.contains(":"))throw new IOException("Invalid runtime path");return file;}
    private static boolean valid(Path file,JsonObject expected)throws Exception{if(!Files.isRegularFile(file)||Files.size(file)!=expected.get("size").getAsLong())return false;try(var in=Files.newInputStream(file)){var hash=MessageDigest.getInstance("SHA-256");byte[] buffer=new byte[65536];int n;while((n=in.read(buffer))!=-1)hash.update(buffer,0,n);return HexFormat.of().formatHex(hash.digest()).equals(expected.get("sha256").getAsString());}}
    private static String digest(byte[] bytes)throws Exception{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));}
    private WebRuntime(){}
}
