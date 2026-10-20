package kiru.swing.update;

import java.nio.file.*;
import java.io.StringReader;

public final class PatchNotesChecks {
    public static void main(String[] args)throws Exception{
        java.util.List<PatchNotesCatalog.Release> notes;
        try(var reader=Files.newBufferedReader(Path.of("assets/kiru/patch-notes.json"))){notes=PatchNotesCatalog.read(reader);}
        String current=com.google.gson.JsonParser.parseString(Files.readString(Path.of("fabric.mod.json"))).getAsJsonObject().get("version").getAsString();
        require(notes.size()>=6&&notes.getFirst().version().equals(current),"Release history incomplete or unordered");
        var stable=PatchNotesCatalog.filter(notes,"stable");var beta=PatchNotesCatalog.filter(notes,"beta");
        require(!stable.isEmpty()&&stable.stream().allMatch(release->!release.version().contains("-"))&&beta.stream().allMatch(release->release.version().contains("-"))&&stable.size()+beta.size()==notes.size(),"Stable and beta history mixed");
        for(var release:notes)require(!release.sections().isEmpty()&&release.sections().stream().allMatch(section->!section.items().isEmpty()),"Release has no structured patch notes");
        String json="{\"releases\":[{\"version\":\"2.0.0\",\"date\":\"2026-10-20\",\"channel\":\"stable\",\"title\":\"Stable\",\"summary\":\"Notes\",\"sections\":[]},{\"version\":\"2.1.0-beta.1\",\"date\":\"2026-10-20\",\"channel\":\"stable\",\"title\":\"Wrong channel\",\"summary\":\"Notes\",\"sections\":[]}]}";
        var fixture=PatchNotesCatalog.read(new StringReader(json));require(fixture.size()==1&&fixture.getFirst().channel().equals("stable"),"Invalid channel/version pairing accepted");
        require(!new UpdateSettings().developerMode,"Developer mode must be off by default");
        System.out.println("PATCH_NOTES_CHECKS_PASSED version history, stable/beta labels, structured sections, filtering and developer-mode default");
    }
    private static void require(boolean value,String message){if(!value)throw new AssertionError(message);}
}
