package kiru.swing.addons;

import java.io.*;
import java.net.*;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.*;
import java.time.Duration;
import java.util.*;
import java.util.jar.*;

public final class NativeAddonInstaller {
    public interface Approval { void verify(Properties plan) throws IOException; }
    public static void main(String[] args) {
        if(args.length!=2)return;Path plan=Path.of(args[0]).toAbsolutePath().normalize();
        try { long pid=Long.parseLong(args[1]);if(pid<=0||pid==ProcessHandle.current().pid())throw new IOException("Invalid Minecraft process");var process=ProcessHandle.of(pid);if(process.isPresent())process.get().onExit().join();apply(plan); }
        catch(Exception failure){result(plan,"failed",failure.getMessage());}
    }
    public static String hash(Path path)throws IOException {
        try{var digest=MessageDigest.getInstance("SHA-256");try(var input=Files.newInputStream(path)){byte[] buffer=new byte[65536];int read;while((read=input.read(buffer))!=-1)digest.update(buffer,0,read);}return HexFormat.of().formatHex(digest.digest());}catch(NoSuchAlgorithmException failure){throw new IOException(failure);}
    }
    public static String filename(String id,String release) { return "minerite-addon-"+id+"-"+release+".jar"; }
    public static void writeHelper(Path file)throws IOException {
        try(var output=new JarOutputStream(Files.newOutputStream(file))){copyClass(output,NativeAddonInstaller.class);for(var nested:NativeAddonInstaller.class.getDeclaredClasses())copyClass(output,nested);}
    }
    private static void copyClass(JarOutputStream output,Class<?> type)throws IOException {String name=type.getName().replace('.','/')+".class";try(var input=type.getResourceAsStream("/"+name)){if(input==null)throw new IOException("Missing installation helper");output.putNextEntry(new JarEntry(name));input.transferTo(output);output.closeEntry();}}
    public static Map<String,Object> metadata(Path file)throws IOException {
        try(var jar=new JarFile(file.toFile())){var entry=jar.getJarEntry("fabric.mod.json");if(entry==null)return Map.of();try(var input=jar.getInputStream(entry)){byte[] bytes=input.readNBytes(65537);if(bytes.length>65536)throw new IOException("Mod metadata too large");return Json.object(new String(bytes,StandardCharsets.UTF_8));}}
    }
    public static void validate(Path file,String id,String version,String expected,long size)throws IOException {
        if(!Files.isRegularFile(file,LinkOption.NOFOLLOW_LINKS)||Files.isSymbolicLink(file)||size<1||size>8388608||Files.size(file)!=size||!hash(file).equals(expected))throw new IOException("Add-on integrity check failed");
        var data=metadata(file);if(!id.equals(data.get("id"))||!version.equals(data.get("version"))||!(data.get("entrypoints") instanceof Map<?,?> entrypoints)||!entrypoints.containsKey("minerite-companion")||!(data.get("depends") instanceof Map<?,?> depends)||!depends.containsKey("minerite_companion"))throw new IOException("Add-on identity or entrypoint changed");
    }
    public static void apply(Path plan)throws IOException { apply(plan,NativeAddonInstaller::approval); }
    public static void apply(Path plan,Approval approval)throws IOException {
        plan=plan.toAbsolutePath().normalize();if(Files.isSymbolicLink(plan))throw new IOException("Invalid installation plan");var p=new Properties();try(var in=Files.newInputStream(plan)){p.load(in);}Path root=plan.getParent().toRealPath();
        Path stage=Path.of(p.getProperty("stage")).toAbsolutePath().normalize();if(Files.isSymbolicLink(stage)||!stage.getParent().toRealPath().equals(root))throw new IOException("Invalid staging path");
        if(Boolean.parseBoolean(p.getProperty("cancelled","false"))){Files.deleteIfExists(stage);Files.deleteIfExists(plan);result(plan,"cancelled","Installation annulée");return;}
        String id=p.getProperty("id",""),version=p.getProperty("version",""),release=p.getProperty("release",""),expected=p.getProperty("sha256","");long size=Long.parseLong(p.getProperty("size","0"));
        if(!"1".equals(p.getProperty("schema"))||!id.matches("[a-z][a-z0-9_-]{1,63}")||Set.of("minerite_companion","kiru_pickaxe_swing","fabric-api","fabricloader","minecraft","java").contains(id)||!version.matches("[0-9A-Za-z][0-9A-Za-z.+_-]{0,79}")||!release.matches("[a-f0-9]{8}(?:-[a-f0-9]{4}){3}-[a-f0-9]{12}")||!expected.matches("[a-f0-9]{64}")||!Set.of("26.2","26.3").contains(p.getProperty("minecraft")))throw new IOException("Invalid installation plan");
        Path mods=Path.of(p.getProperty("mods")).toRealPath(),target=mods.resolve(filename(id,release)),old=p.getProperty("old","").isEmpty()?null:Path.of(p.getProperty("old")).toAbsolutePath().normalize();
        if(old!=null){
            if(!old.getParent().toRealPath().equals(mods)||Files.isSymbolicLink(old)||!Files.isRegularFile(old,LinkOption.NOFOLLOW_LINKS)||!hash(old).equals(p.getProperty("oldSha256")))throw new IOException("Installed add-on changed since approval");
            var previous=metadata(old);if(!id.equals(previous.get("id"))||!(previous.get("entrypoints") instanceof Map<?,?> entries)||!entries.containsKey("minerite-companion"))throw new IOException("Le fichier JAR existant ne correspond pas à cette extension Java.");
        }
        validate(stage,id,version,expected,size);
        if(Files.exists(target))throw new IOException("Target file already exists");
        try(var files=Files.newDirectoryStream(mods,"*.jar")){for(Path file:files){if(file.equals(old))continue;if(id.equals(metadata(file).get("id")))throw new IOException("A duplicate mod ID is already present");}}
        approval.verify(p);
        Path backups=root.resolve("backups");if(Files.isSymbolicLink(backups))throw new IOException("Invalid backup directory");Files.createDirectories(backups);
        Path backup=old==null?null:backups.resolve(old.getFileName()+"."+UUID.randomUUID()+".bak"),temporary=mods.resolve(".companion-addon-"+UUID.randomUUID()+".tmp");boolean moved=false;
        try {
            Files.copy(stage,temporary);validate(temporary,id,version,expected,size);
            if(old!=null){Files.move(old,backup);moved=true;}
            try{Files.move(temporary,target,StandardCopyOption.ATOMIC_MOVE);}catch(AtomicMoveNotSupportedException ignored){Files.move(temporary,target);}
        }catch(IOException failure){if(moved&&!Files.exists(old))Files.move(backup,old);throw failure;}
        finally{Files.deleteIfExists(temporary);}
        try{Files.deleteIfExists(stage);Files.deleteIfExists(plan);}catch(IOException ignored){}
        result(plan,"installed",id+" "+version);
    }
    public static void cancel(Path plan)throws IOException {
        var p=new Properties();try(var input=Files.newInputStream(plan)){p.load(input);}p.setProperty("cancelled","true");Path temporary=plan.resolveSibling("cancel.tmp");try(var output=Files.newOutputStream(temporary)){p.store(output,null);}try{Files.move(temporary,plan,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}catch(AtomicMoveNotSupportedException ignored){Files.move(temporary,plan,StandardCopyOption.REPLACE_EXISTING);}
    }
    private static void approval(Properties p)throws IOException {
        URI uri=URI.create("https://plugins.voidwake.fr/minerite-companion/api/addons/releases/"+p.getProperty("release"));
        var client=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).followRedirects(HttpClient.Redirect.NEVER).build();
        var future=client.sendAsync(HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(20)).header("User-Agent","Minerite-Companion-Addon-Installer").GET().build(),HttpResponse.BodyHandlers.limiting(HttpResponse.BodyHandlers.ofByteArray(),131072));
        try {
            var response=future.get(25,java.util.concurrent.TimeUnit.SECONDS);
            if(response.statusCode()!=200)throw new IOException("Approval unavailable or withdrawn");
            var root=Json.object(new String(response.body(),StandardCharsets.UTF_8));if(!(root.get("addon") instanceof Map<?,?> addon)||!"approved".equals(addon.get("status"))||!p.getProperty("release").equals(addon.get("id"))||!p.getProperty("id").equals(addon.get("modId"))||!p.getProperty("version").equals(addon.get("version"))||!p.getProperty("sha256").equals(addon.get("sha256"))||!(addon.get("size") instanceof Number number)||number.longValue()!=Long.parseLong(p.getProperty("size"))||!(addon.get("minecraft") instanceof List<?> targets)||!targets.contains(p.getProperty("minecraft")))throw new IOException("Approved release changed");
        }catch(InterruptedException failure){future.cancel(true);Thread.currentThread().interrupt();throw new IOException("Approval interrupted",failure);}catch(java.util.concurrent.ExecutionException|java.util.concurrent.TimeoutException failure){future.cancel(true);throw new IOException("Approval unavailable",failure);}
    }
    private static void result(Path plan,String state,String detail){try{var p=new Properties();p.setProperty("status",state);p.setProperty("detail",String.valueOf(detail));try(var out=Files.newOutputStream(plan.resolveSibling("result.properties"))){p.store(out,null);}}catch(Exception ignored){}}
    public static final class Json {
        private final String text;private int at,depth;
        private Json(String text){this.text=text;}
        @SuppressWarnings("unchecked") public static Map<String,Object> object(String text)throws IOException {var parser=new Json(text);Object result=parser.value();parser.space();if(!(result instanceof Map<?,?>)||parser.at!=text.length())throw new IOException("Invalid JSON object");return (Map<String,Object>)result;}
        private void space(){while(at<text.length()&&" \r\n\t".indexOf(text.charAt(at))>=0)at++;}
        private char take()throws IOException{if(at>=text.length())throw new IOException("Unexpected end of JSON");return text.charAt(at++);}
        private Object value()throws IOException {
            if(++depth>48)throw new IOException("JSON nesting limit");space();char ch=take();Object result;
            if(ch=='{'){var map=new LinkedHashMap<String,Object>();space();if(at<text.length()&&text.charAt(at)=='}'){at++;result=map;}else{while(true){space();if(take()!='\"')throw new IOException("Invalid JSON key");String key=string();space();if(take()!=':'||map.containsKey(key))throw new IOException("Duplicate or invalid JSON key");map.put(key,value());space();char end=take();if(end=='}')break;if(end!=',')throw new IOException("Invalid JSON object");}result=map;}}
            else if(ch=='['){var list=new ArrayList<Object>();space();if(at<text.length()&&text.charAt(at)==']'){at++;result=list;}else{while(true){list.add(value());space();char end=take();if(end==']')break;if(end!=',')throw new IOException("Invalid JSON array");}result=list;}}
            else if(ch=='\"')result=string();
            else if(ch=='t'&&text.startsWith("rue",at)){at+=3;result=true;}else if(ch=='f'&&text.startsWith("alse",at)){at+=4;result=false;}else if(ch=='n'&&text.startsWith("ull",at)){at+=3;result=null;}
            else {int start=at-1;while(at<text.length()&&"0123456789+-.eE".indexOf(text.charAt(at))>=0)at++;String number=text.substring(start,at);if(!number.matches("-?(?:0|[1-9][0-9]*)(?:\\.[0-9]+)?(?:[eE][+-]?[0-9]+)?"))throw new IOException("Invalid JSON value");try{result=new java.math.BigDecimal(number);}catch(NumberFormatException failure){throw new IOException("Invalid JSON number");}}
            depth--;return result;
        }
        private String string()throws IOException {var out=new StringBuilder();while(true){char ch=take();if(ch=='\"')return out.toString();if(ch<32)throw new IOException("Invalid JSON string");if(ch=='\\'){ch=take();switch(ch){case '\"','\\','/'->out.append(ch);case 'b'->out.append('\b');case 'f'->out.append('\f');case 'n'->out.append('\n');case 'r'->out.append('\r');case 't'->out.append('\t');case 'u'->{if(at+4>text.length())throw new IOException("Invalid Unicode escape");try{out.append((char)Integer.parseInt(text.substring(at,at+4),16));}catch(NumberFormatException failure){throw new IOException("Invalid Unicode escape");}at+=4;}default->throw new IOException("Invalid JSON escape");}}else out.append(ch);}}
    }
    private NativeAddonInstaller(){}
}
