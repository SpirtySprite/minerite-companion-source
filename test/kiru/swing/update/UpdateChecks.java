package kiru.swing.update;

import com.google.gson.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.jar.*;

public final class UpdateChecks {
    public static void main(String[] args)throws Exception{
        require(UpdateRules.MOD_ID.equals("minerite_companion")&&UpdateRules.companionId("minerite_companion")&&UpdateRules.companionId("kiru_pickaxe_swing")&&!UpdateRules.companionId("another_mod"),"Mod identity migration failed");
        if(UpdateRules.preview("1.46.0-major-stable")||!UpdateRules.preview("1.46.0-major-beta.1")||UpdateRules.compare("1.46.0-major-stable","1.46.0-major-beta.2")<=0||UpdateRules.compare("1.46.0-minor-stable","1.46.0")!=0)throw new AssertionError("Named release ordering failed");

        require(UpdateRules.releasePath(false).equals("/releases/latest")&&UpdateRules.releasePath(true).contains("/releases?"),"Stable discovery can be hidden by a long series of beta releases");
        require(UpdateRules.compare("1.41.0","1.41.0-rc.9")>0&&UpdateRules.compare("1.41.0-rc.10","1.41.0-rc.2")>0&&UpdateRules.compare("2.0.0","1.999.999")>0,"Version ordering failed");
        for(String version:List.of("../bad","1.0","v1.0.0","1.0.0/evil","01.2.3"))require(!UpdateRules.version(version),"Unsafe version accepted");
        String otherMinecraft=UpdateRules.MINECRAFT.equals("26.2")?"26.3":"26.2";
        var mixed=release("9.0.0","b".repeat(64));var wrong=mixed.getAsJsonArray("assets").get(0).deepCopy().getAsJsonObject();wrong.addProperty("name","minerite-companion-9.0.0+"+otherMinecraft+".jar");wrong.addProperty("browser_download_url","https://github.com/"+UpdateRules.REPOSITORY+"/releases/download/v9.0.0/"+wrong.get("name").getAsString());mixed.getAsJsonArray("assets").add(wrong);
        var mixedReleases=new JsonArray();mixedReleases.add(mixed);require(UpdateRules.select(mixedReleases,"1.44.0",false).url().toString().endsWith(UpdateRules.filename("9.0.0")),"Wrong Minecraft artifact selected");
        mixed.getAsJsonArray("assets").remove(0);require(UpdateRules.select(mixedReleases,"1.44.0",false)==null,"Other Minecraft version accepted");
        String hash="a".repeat(64);var releases=new JsonArray();releases.add(release("1.42.0-rc.1",hash));releases.add(release("1.41.0",hash));
        require(UpdateRules.select(releases,"1.40.0",false).version().equals("1.41.0"),"Stable users received prerelease");
        require(UpdateRules.select(releases,"1.40.0-rc.1",false).version().equals("1.41.0"),"Beta installation bypassed disabled Developer mode");
        require(UpdateRules.select(releases,"1.40.0-rc.1",true).version().equals("1.42.0-rc.1"),"Preview channel ignored");
        require(UpdateRules.select(releases,"1.42.0",true)==null,"Updater allowed downgrade");
        var bad=release("1.43.0",hash);bad.getAsJsonArray("assets").get(0).getAsJsonObject().addProperty("browser_download_url","https://example.com/evil.jar");
        var invalid=new JsonArray();invalid.add(bad);require(UpdateRules.select(invalid,"1.40.0",true)==null,"Foreign asset URL trusted");
        bad=release("1.43.0",hash);bad.getAsJsonArray("assets").get(0).getAsJsonObject().remove("digest");invalid=new JsonArray();invalid.add(bad);require(UpdateRules.select(invalid,"1.40.0",true)==null,"Unsigned asset metadata accepted");
        require(!UpdateRules.redirect(java.net.URI.create("http://github.com/file"))&&!UpdateRules.redirect(java.net.URI.create("https://github.com.evil.example/file")),"Insecure redirect allowed");
        Path root=Files.createTempDirectory("minerite-update-checks-").toAbsolutePath();
        try{
            Path mods=Files.createDirectories(root.resolve("mods")),config=Files.createDirectories(root.resolve("updates"));
            Path old=mods.resolve("current.jar"),staged=config.resolve("download.jar"),plan=config.resolve("pending.properties");
            jar(old,"1.40.0",UpdateRules.LEGACY_MOD_ID);jar(staged,"1.41.0");
            Path preferences=root.resolve("preferences.json");Files.writeString(preferences,"keep this configuration");
            writePlan(plan,old,staged,"1.41.0");
            byte[] original=Files.readAllBytes(old);String good=UpdateInstaller.hash(staged);
            Files.writeString(staged,"tampered",StandardOpenOption.APPEND);
            expectFailure(()->UpdateInstaller.apply(plan));require(Arrays.equals(original,Files.readAllBytes(old)),"Corrupt download changed installed mod");
            jar(staged,"1.41.0");writePlan(plan,old,staged,"1.41.0");Files.writeString(old,"external change",StandardOpenOption.APPEND);
            byte[] changed=Files.readAllBytes(old);expectFailure(()->UpdateInstaller.apply(plan));require(Arrays.equals(changed,Files.readAllBytes(old)),"External launcher change was overwritten");
            jar(old,"1.40.0");jar(staged,"1.41.0");writePlan(plan,old,staged,"1.41.0");
            Path target=mods.resolve(UpdateRules.filename("1.41.0"));Files.writeString(target,"do not overwrite");
            expectFailure(()->UpdateInstaller.apply(plan));require(Files.readString(target).equals("do not overwrite")&&Files.exists(old),"Existing target overwritten");Files.delete(target);
            good=UpdateInstaller.hash(staged);UpdateInstaller.apply(plan);
            require(!Files.exists(old)&&!Files.exists(plan)&&Files.exists(target)&&UpdateInstaller.hash(target).equals(good),"Validated update did not install");
            require(Files.readString(preferences).equals("keep this configuration")&&Files.list(config.resolve("backups")).count()==1,"Update changed preferences or lost backup");
            jar(old,"1.40.0");jar(staged,"1.41.0");writePlan(plan,old,staged,"1.41.0");Files.delete(target);
            String javaExecutable=Path.of(System.getProperty("java.home"),"bin",System.getProperty("os.name").toLowerCase(Locale.ROOT).contains("win")?"java.exe":"java").toString();
            var waiter=new ProcessBuilder(javaExecutable,"-cp",System.getProperty("java.class.path"),Waiter.class.getName()).start();
            String installerCp=Path.of(UpdateInstaller.class.getProtectionDomain().getCodeSource().getLocation().toURI()).toString();
            var installer=new ProcessBuilder(javaExecutable,"-cp",installerCp,UpdateInstaller.class.getName(),plan.toString(),Long.toString(waiter.pid())).start();
            Thread.sleep(300);require(Files.exists(old)&&Files.exists(plan),"Installer replaced mod before game process exited");
            waiter.waitFor();require(installer.waitFor(10,java.util.concurrent.TimeUnit.SECONDS)&&Files.exists(target)&&!Files.exists(old),"Standalone installer did not update after process exit");
            Path incompatible=config.resolve("incompatible.jar");jar(incompatible,"1.99.0");expectFailure(()->UpdateInstaller.validate(incompatible,UpdateInstaller.hash(incompatible),Files.size(incompatible),"1.41.0"));
            jar(incompatible,"1.99.0",UpdateRules.LEGACY_MOD_ID);UpdateInstaller.validate(incompatible,UpdateInstaller.hash(incompatible),Files.size(incompatible),"1.99.0");
            jar(incompatible,"1.99.0","unrelated_mod");expectFailure(()->UpdateInstaller.validate(incompatible,UpdateInstaller.hash(incompatible),Files.size(incompatible),"1.99.0"));
        }finally{try(var files=Files.walk(root)){for(var path:files.sorted(Comparator.reverseOrder()).toList()){if(!path.startsWith(root))throw new AssertionError("Invalid test cleanup");Files.deleteIfExists(path);}}}
        System.out.println("UPDATE_CHECKS_PASSED version/channel selection, trusted URLs, corrupt downloads, compatibility, rollback guards, backups, preserved configuration and standalone post-exit installation");
    }
    private static JsonObject release(String version,String hash){
        var r=new JsonObject();r.addProperty("draft",false);r.addProperty("prerelease",version.contains("-"));r.addProperty("tag_name","v"+version);var a=new JsonObject();a.addProperty("name",UpdateRules.filename(version));a.addProperty("size",1024);a.addProperty("digest","sha256:"+hash);a.addProperty("browser_download_url","https://github.com/"+UpdateRules.REPOSITORY+"/releases/download/v"+version+"/"+UpdateRules.filename(version));var assets=new JsonArray();assets.add(a);r.add("assets",assets);return r;
    }
    private static void jar(Path file,String version)throws IOException{jar(file,version,UpdateRules.MOD_ID);}
    private static void jar(Path file,String version,String id)throws IOException{try(var out=new JarOutputStream(Files.newOutputStream(file))){out.putNextEntry(new JarEntry("fabric.mod.json"));out.write(("{\"id\":\""+id+"\",\"version\":\""+version+"\",\"depends\":{\"minecraft\":\""+UpdateRules.MINECRAFT+"\"}}").getBytes(StandardCharsets.UTF_8));out.closeEntry();out.putNextEntry(new JarEntry(id.equals(UpdateRules.LEGACY_MOD_ID)?"kiru/swing/KiruSwing.class":"kiru/swing/MineriteCompanion.class"));out.write(new byte[]{1,2,3});out.closeEntry();}}
    private static void writePlan(Path file,Path old,Path staged,String version)throws IOException{var p=new Properties();p.setProperty("schema","1");p.setProperty("old",old.toString());p.setProperty("mods",old.getParent().toString());p.setProperty("stage",staged.toString());p.setProperty("oldSha256",UpdateInstaller.hash(old));p.setProperty("sha256",UpdateInstaller.hash(staged));p.setProperty("size",Long.toString(Files.size(staged)));p.setProperty("version",version);try(var out=Files.newOutputStream(file)){p.store(out,null);}}
    private static void expectFailure(Throwing action)throws Exception{try{action.run();throw new AssertionError("Invalid update accepted");}catch(IOException expected){}}
    private interface Throwing {void run()throws Exception;}
    public static final class Waiter {public static void main(String[] args)throws InterruptedException{Thread.sleep(1800);}}
    private static void require(boolean value,String message){if(!value)throw new AssertionError(message);}
}
