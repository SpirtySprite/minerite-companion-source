package kiru.swing.update;

import java.io.*;
import java.nio.file.*;
import java.security.*;
import java.time.Instant;
import java.util.*;
import java.util.jar.JarFile;
import java.util.regex.Pattern;

public final class UpdateInstaller {
    public static void main(String[] args){
        if(args.length!=2)return;Path plan=Path.of(args[0]).toAbsolutePath().normalize();
        try{long pid=Long.parseLong(args[1]);if(pid<=0||pid==ProcessHandle.current().pid())throw new IOException("Invalid game process");var process=ProcessHandle.of(pid);if(process.isPresent())process.get().onExit().join();apply(plan);}
        catch(Exception failure){result(plan,"failed",failure.getClass().getSimpleName()+": "+failure.getMessage());}
    }
    public static String hash(Path path)throws IOException{
        try{var digest=MessageDigest.getInstance("SHA-256");try(var input=Files.newInputStream(path)){byte[] buffer=new byte[65536];int count;while((count=input.read(buffer))!=-1)digest.update(buffer,0,count);}return HexFormat.of().formatHex(digest.digest());}catch(NoSuchAlgorithmException failure){throw new IOException(failure);}
    }
    public static void validate(Path jar,String hash,long size,String version)throws IOException{
        if(!Files.isRegularFile(jar,LinkOption.NOFOLLOW_LINKS)||Files.isSymbolicLink(jar)||Files.size(jar)!=size||!hash(jar).equals(hash))throw new IOException("Update integrity check failed");
        try(var zip=new JarFile(jar.toFile(),true)){
            var entry=zip.getJarEntry("fabric.mod.json");if(entry==null||entry.getSize()>65536)throw new IOException("Missing mod metadata");
            String json;try(var stream=zip.getInputStream(entry)){json=new String(stream.readNBytes(65537),java.nio.charset.StandardCharsets.UTF_8);}
            boolean current=Pattern.compile("\"id\"\\s*:\\s*\"minerite_companion\"").matcher(json).find();
            boolean legacy=Pattern.compile("\"id\"\\s*:\\s*\"kiru_pickaxe_swing\"").matcher(json).find();
            if(!current&&!legacy)throw new IOException("Incompatible mod identity");
            for(String[] field:new String[][]{{"version",version},{"minecraft",kiru.swing.MinecraftTarget.VERSION}})if(!Pattern.compile("\""+field[0]+"\"\\s*:\\s*\""+Pattern.quote(field[1])+"\"").matcher(json).find())throw new IOException("Incompatible update metadata");
            if(zip.getJarEntry(current?"kiru/swing/MineriteCompanion.class":"kiru/swing/KiruSwing.class")==null)throw new IOException("Missing mod entrypoint");
        }
    }
    public static void apply(Path plan)throws IOException{
        plan=plan.toAbsolutePath().normalize();if(Files.isSymbolicLink(plan))throw new IOException("Invalid update plan");
        var p=new Properties();try(var in=Files.newInputStream(plan)){p.load(in);}
        Path root=plan.getParent().toRealPath(),stage=Path.of(p.getProperty("stage")).toAbsolutePath().normalize(),old=Path.of(p.getProperty("old")).toAbsolutePath().normalize(),mods=Path.of(p.getProperty("mods")).toRealPath();
        String version=p.getProperty("version"),expected=p.getProperty("sha256"),oldHash=p.getProperty("oldSha256");long size=Long.parseLong(p.getProperty("size"));
        if(!"1".equals(p.getProperty("schema"))||!version.matches("[0-9]+\\.[0-9]+\\.[0-9]+(?:-[0-9A-Za-z]+(?:[.-][0-9A-Za-z]+)*)?")||!expected.matches("[a-f0-9]{64}")||size<1||size>67108864)throw new IOException("Invalid update plan");
        if(!stage.getParent().toRealPath().equals(root)||!old.getParent().toRealPath().equals(mods)||Files.isSymbolicLink(old)||Files.isSymbolicLink(stage)||!Files.isRegularFile(old,LinkOption.NOFOLLOW_LINKS)||!hash(old).equals(oldHash))throw new IOException("Installation changed since update approval");
        validate(stage,expected,size,version);
        Path target=mods.resolve("minerite-companion-"+version+"+"+kiru.swing.MinecraftTarget.VERSION+".jar"),temporary=mods.resolve(".minerite-update-"+UUID.randomUUID()+".tmp");
        if(Files.exists(target)&&!target.equals(old))throw new IOException("Target version already exists");
        Path backups=root.resolve("backups");Files.createDirectories(backups);
        Path backup=backups.resolve(old.getFileName()+"."+Instant.now().toEpochMilli()+".bak");
        boolean moved=false;
        try{
            Files.copy(stage,temporary);validate(temporary,expected,size,version);
            Files.move(old,backup);moved=true;
            try{Files.move(temporary,target,StandardCopyOption.ATOMIC_MOVE);}catch(AtomicMoveNotSupportedException ignored){Files.move(temporary,target);}
        }catch(IOException failure){if(moved&&!Files.exists(old))Files.move(backup,old);throw failure;}
        finally{Files.deleteIfExists(temporary);}
        Files.deleteIfExists(stage);Files.deleteIfExists(plan);result(plan,"installed",version);
    }
    private static void result(Path plan,String status,String detail){
        try{var p=new Properties();p.setProperty("status",status);p.setProperty("detail",String.valueOf(detail));try(var out=Files.newOutputStream(plan.resolveSibling("result.properties"))){p.store(out,null);}}catch(Exception ignored){}
    }
    private UpdateInstaller(){}
}
