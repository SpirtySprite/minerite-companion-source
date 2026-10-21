package kiru.swing.update;

import com.google.gson.*;
import java.io.Reader;
import java.util.*;

public final class PatchNotesCatalog {
    public record Section(String title,List<String> items){}
    public record Release(String version,String date,String channel,String title,String summary,List<Section> sections){
        public boolean beta(){return channel.equals("beta");}
        public String searchable(){return version+" "+title+" "+summary+" "+sections;}
    }
    public static List<Release> read(Reader reader){
        var root=JsonParser.parseReader(reader).getAsJsonObject();var result=new ArrayList<Release>();var seen=new HashSet<String>();
        for(var raw:root.getAsJsonArray("releases")){
            if(result.size()>=100)break;try{
                var entry=raw.getAsJsonObject();String version=text(entry,"version",64),channel=text(entry,"channel",16),date=text(entry,"date",16);
                if(!UpdateRules.version(version)||!seen.add(version)||!Set.of("beta","stable").contains(channel)||UpdateRules.preview(version)!=channel.equals("beta"))continue;
                java.time.LocalDate.parse(date);var sections=new ArrayList<Section>();
                for(var rawSection:entry.getAsJsonArray("sections")){
                    if(sections.size()>=12)break;var section=rawSection.getAsJsonObject();var items=new ArrayList<String>();
                    for(var item:section.getAsJsonArray("items")){if(items.size()>=40)break;String line=item.getAsString();if(line.length()<=1000&&!line.isBlank())items.add(line);}
                    sections.add(new Section(text(section,"title",100),List.copyOf(items)));
                }
                result.add(new Release(version,date,channel,text(entry,"title",160),text(entry,"summary",1200),List.copyOf(sections)));
            }catch(RuntimeException ignored){}
        }
        result.sort((a,b)->UpdateRules.compare(b.version,a.version));return List.copyOf(result);
    }
    public static List<Release> filter(List<Release> releases,String channel){return releases.stream().filter(r->channel.equals("all")||r.channel.equals(channel)).toList();}
    private static String text(JsonObject object,String field,int max){String value=object.get(field).getAsString().strip();if(value.length()>max||value.isEmpty())throw new IllegalArgumentException("Invalid release notes");return value;}
    private PatchNotesCatalog(){}
}
