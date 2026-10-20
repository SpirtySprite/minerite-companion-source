package kiru.swing.modules;

import java.nio.file.*;
import java.util.concurrent.atomic.AtomicReference;

public final class SettingsWriterChecks {
    public static void main(String[] args)throws Exception{
        Path folder=Files.createTempDirectory("companion-settings-");Path file=folder.resolve("settings.json");var failure=new AtomicReference<java.io.IOException>();
        try{
            Files.writeString(file,"previous");
            try(var writer=new SettingsWriter(file,failure::set)){
                for(int i=0;i<200;i++)writer.submit("{\"value\":"+i+"}");
                writer.flush();require(Files.readString(file).equals("{\"value\":199}"),"Latest slider value not persisted");
                try(var racing=java.util.concurrent.Executors.newFixedThreadPool(2)){
                    var edits=racing.submit(()->{for(int i=0;i<400;i++)writer.submit("edit-"+i);});
                    var flushes=racing.submit(()->{for(int i=0;i<40;i++)writer.flush();});
                    edits.get(10,java.util.concurrent.TimeUnit.SECONDS);flushes.get(10,java.util.concurrent.TimeUnit.SECONDS);
                }
                writer.flush();require(Files.readString(file).equals("edit-399"),"Concurrent saves lost the newest preference or deadlocked");
                writer.submit("final");
            }
            require(failure.get()==null&&Files.readString(file).equals("final"),"Shutdown lost pending preferences");
            require(!Files.exists(folder.resolve("settings.json.tmp")),"Temporary file left behind");
            Path blocked=folder.resolve("blocked");Files.writeString(blocked,"keep");
            try(var writer=new SettingsWriter(blocked.resolve("settings.json"),failure::set)){writer.submit("changed");writer.flush();}
            require(failure.get()!=null&&Files.readString(blocked).equals("keep"),"Write failure damaged existing data or was hidden");
        }finally{try(var paths=Files.walk(folder)){for(var path:paths.sorted(java.util.Comparator.reverseOrder()).toList())Files.deleteIfExists(path);}}
        var original=new ModuleSettings.Appearance();var gson=new com.google.gson.Gson();int counter=1;
        for(var field:ModuleSettings.Appearance.class.getFields())if(field.getType()==double.class)field.setDouble(original,counter++);
        original.enabled=false;original.glint=false;original.model="custom";original.style="Sweep";original.mirrorLeftHand=false;original.authoredAnimation=false;
        for(var field:ModuleSettings.HandPose.class.getFields())if(field.getType()==double.class)field.setDouble(original.thirdPerson,counter++);
        var copy=original.copy();require(gson.toJson(original).equals(gson.toJson(copy)),"Appearance copy lost fields");
        copy.thirdPerson.x=999;require(original.thirdPerson.x!=999,"Appearance presets share mutable hand poses");
        System.out.println("SETTINGS_WRITER_CHECKS_PASSED coalesced values, shutdown flush, failed writes, full deep appearance copy");
    }
    private static void require(boolean value,String message){if(!value)throw new AssertionError(message);}
}
