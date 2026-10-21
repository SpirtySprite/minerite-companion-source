package kiru.swing.addons;

import com.google.gson.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.jar.*;
import java.util.concurrent.TimeUnit;

public final class NativeAddonChecks {
    private static final String ID="companion_example",RELEASE="01234567-1234-1234-1234-0123456789ab";
    public static void main(String[] args)throws Exception {
        if(args.length>0&&args[0].equals("sleep")){Thread.sleep(2000);return;}
        var entry=entry();var rows=new JsonArray();rows.add(entry);var root=new JsonObject();root.addProperty("schema",1);root.add("addons",rows);
        var page=NativeAddonCatalogue.parse(root.toString());require(page.entries().size()==1,"Approved Java entry missing");
        var value=page.entries().getFirst();require(NativeAddonCatalogue.compatible(value,id->switch(id){case "minerite_companion"->"1.46.0-major-beta.4";case "minecraft"->kiru.swing.MinecraftTarget.VERSION;default->null;}),"Matching SDK dependency rejected");
        require(!NativeAddonCatalogue.compatible(value,id->id.equals("minerite_companion")?"1.45.0":kiru.swing.MinecraftTarget.VERSION),"Unsupported Companion version accepted");
        var bad=entry.deepCopy();bad.addProperty("download","https://plugins.voidwake.fr.evil.example/addon.jar");var foreignEntry=bad;reject(()->NativeAddonCatalogue.entry(foreignEntry));
        bad=entry.deepCopy();bad.addProperty("modId","minerite_companion");var protectedEntry=bad;reject(()->NativeAddonCatalogue.entry(protectedEntry));
        require(NativeAddonCatalogue.compare("1.1.0","1.0.0")>0&&NativeAddonCatalogue.compare("1.0.0-beta.1","1.0.0")<0,"Addon version ordering incorrect");
        Path directory=Files.createTempDirectory("companion-native-addons-").toAbsolutePath();
        try {
            Path mods=Files.createDirectories(directory.resolve("mods")),updates=Files.createDirectories(directory.resolve("updates"));
            Path old=mods.resolve("example-1.0.jar"),stage=updates.resolve("addon.pending"),plan=updates.resolve("pending.properties");
            jar(old,"1.0.0");jar(stage,"1.1.0");plan(plan,mods,old,stage);byte[] original=Files.readAllBytes(old);
            reject(()->NativeAddonInstaller.apply(plan,p->{throw new IOException("Approval withdrawn");}));require(Arrays.equals(original,Files.readAllBytes(old)),"Withdrawn approval changed installed mod");
            Files.writeString(stage,"corrupted",StandardOpenOption.APPEND);reject(()->NativeAddonInstaller.apply(plan,p->{}));require(Arrays.equals(original,Files.readAllBytes(old)),"Corrupt archive replaced installed mod");
            jar(stage,"1.1.0");plan(plan,mods,old,stage);Files.writeString(old,"external change",StandardOpenOption.APPEND);byte[] external=Files.readAllBytes(old);reject(()->NativeAddonInstaller.apply(plan,p->{}));require(Arrays.equals(external,Files.readAllBytes(old)),"External launcher change overwritten");
            jar(old,"1.0.0");jar(stage,"1.1.0");plan(plan,mods,old,stage);Path duplicate=mods.resolve("duplicate.jar");jar(duplicate,"0.9.0");reject(()->NativeAddonInstaller.apply(plan,p->{}));Files.delete(duplicate);
            NativeAddonInstaller.apply(plan,p->{});Path target=mods.resolve(NativeAddonInstaller.filename(ID,RELEASE));require(Files.exists(target)&&!Files.exists(old)&&!Files.exists(plan),"Prepared update not applied");require(NativeAddonInstaller.metadata(target).get("version").equals("1.1.0"),"Wrong JAR installed");
            try(var backups=Files.list(updates.resolve("backups"))){require(backups.anyMatch(path->path.getFileName().toString().endsWith(".bak")),"Old JAR backup missing");}
            Files.delete(target);jar(stage,"1.1.0");plan(plan,mods,null,stage);NativeAddonInstaller.apply(plan,p->{});require(Files.exists(target),"Fresh installation failed");Files.delete(target);
            jar(stage,"1.1.0");plan(plan,mods,null,stage);NativeAddonInstaller.cancel(plan);NativeAddonInstaller.apply(plan,p->{throw new AssertionError("Cancelled installation asked for approval");});require(!Files.exists(target)&&!Files.exists(stage),"Cancelled add-on was installed");
            var parsed=NativeAddonInstaller.Json.object("{\"id\":\"x\",\"nested\":[true,null,{\"text\":\"a\\n\\u00e9\"}],\"number\":1.5}");require(parsed.get("nested") instanceof List<?>,"Standalone JSON parser failed");reject(()->NativeAddonInstaller.Json.object("{\"id\":null,\"id\":\"spoof\"}"));
            jar(stage,"1.1.0");plan(plan,mods,null,stage);NativeAddonInstaller.cancel(plan);Path helper=updates.resolve("installer.jar");NativeAddonInstaller.writeHelper(helper);
            String executable=System.getProperty("os.name").toLowerCase(Locale.ROOT).contains("win")?"javaw.exe":"java";Path java=Path.of(System.getProperty("java.home"),"bin",executable);
            var child=new ProcessBuilder(java.toString(),"-cp",System.getProperty("java.class.path"),NativeAddonChecks.class.getName(),"sleep").redirectErrorStream(true).redirectOutput(updates.resolve("child.log").toFile()).start();
            var installer=new ProcessBuilder(java.toString(),"-cp",helper.toString(),NativeAddonInstaller.class.getName(),plan.toString(),Long.toString(child.pid())).redirectErrorStream(true).redirectOutput(updates.resolve("helper.log").toFile()).start();
            try{Thread.sleep(400);require(Files.exists(stage)&&Files.exists(plan),"Installer changed files while Minecraft process was alive");require(child.waitFor(8,TimeUnit.SECONDS)&&installer.waitFor(8,TimeUnit.SECONDS),"Standalone installer did not exit");require(installer.exitValue()==0&&!Files.exists(stage)&&!Files.exists(plan),"Standalone helper packaging or process-exit wait failed: "+Files.readString(updates.resolve("helper.log")));}
            finally{child.destroyForcibly();installer.destroyForcibly();}
        }finally{try(var files=Files.walk(directory)){for(var file:files.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(file);}}
        System.out.println("Native add-on catalogue, integrity, withdrawal, duplicate prevention, backup, cancellation and standalone helper checks passed");
    }
    private static JsonObject entry(){var row=new JsonObject();row.addProperty("id",RELEASE);row.addProperty("modId",ID);row.addProperty("type","java");row.addProperty("status","approved");row.addProperty("name","Example");row.addProperty("author","Companion");row.addProperty("description","A test extension");row.addProperty("category","module");row.addProperty("version","1.1.0");var targets=new JsonArray();targets.add(kiru.swing.MinecraftTarget.VERSION);row.add("minecraft",targets);var deps=new JsonObject();deps.addProperty("minerite_companion",">=1.46.0-major-beta.3");deps.addProperty("minecraft",kiru.swing.MinecraftTarget.VERSION);row.add("dependencies",deps);row.addProperty("size",1024);row.addProperty("sha256","a".repeat(64));row.addProperty("download","/minerite-companion/api/addons/files/"+RELEASE+"/addon.jar");return row;}
    private static void jar(Path path,String version)throws IOException{try(var out=new JarOutputStream(Files.newOutputStream(path))){out.putNextEntry(new JarEntry("fabric.mod.json"));out.write(("{\"schemaVersion\":1,\"id\":\""+ID+"\",\"version\":\""+version+"\",\"entrypoints\":{\"minerite-companion\":[\"example.Addon\"]},\"depends\":{\"minerite_companion\":\">=1.46.0-major-beta.3\"}}").getBytes(java.nio.charset.StandardCharsets.UTF_8));out.closeEntry();out.putNextEntry(new JarEntry("example/Addon.class"));out.write(new byte[]{1,2,3});out.closeEntry();}}
    private static void plan(Path plan,Path mods,Path old,Path stage)throws IOException{var p=new Properties();p.setProperty("schema","1");p.setProperty("id",ID);p.setProperty("release",RELEASE);p.setProperty("version","1.1.0");p.setProperty("minecraft",kiru.swing.MinecraftTarget.VERSION);p.setProperty("stage",stage.toString());p.setProperty("mods",mods.toString());p.setProperty("sha256",NativeAddonInstaller.hash(stage));p.setProperty("size",Long.toString(Files.size(stage)));p.setProperty("old",old==null?"":old.toString());if(old!=null)p.setProperty("oldSha256",NativeAddonInstaller.hash(old));try(var out=Files.newOutputStream(plan)){p.store(out,null);}}
    private interface Throwing{void run()throws Exception;}
    private static void reject(Throwing action)throws Exception{try{action.run();throw new AssertionError("Unsafe native add-on operation accepted");}catch(IOException|IllegalArgumentException expected){}}
    private static void require(boolean condition,String message){if(!condition)throw new AssertionError(message);}
}
