package kiru.swing.wiki;

import com.google.gson.Gson;
import java.io.Reader;
import java.text.Normalizer;
import java.util.*;

 
public final class WikiCatalog {
    public record Section(String title,List<String> lines){}
    public record Entry(String id,String category,String title,String subtitle,List<Section> sections,String source,String target,String world){
        public String searchable(){return title+" "+subtitle+" "+sections.stream().map(s->s.title()+" "+String.join(" ",s.lines())).reduce("",(a,b)->a+" "+b);}
        public String calculator(){
            if(!category.equals("recettes"))return "";
            String name=normalize(title);
            if(!name.startsWith("lingot de netherite "))return "";
            return switch(name.substring("lingot de netherite ".length())){
                case "legendaire","ultime","antique","mythique","ancestral"->name.substring("lingot de netherite ".length())+"_ingot";
                default->"";
            };
        }
    }
    private record Data(int schema,String source,String sourceName,String retrieved,List<Entry> entries){}
    public final String source,sourceName,retrieved;
    public final List<Entry> entries;
    private WikiCatalog(Data data){
        if(data==null||data.schema!=1||data.entries==null||data.entries.isEmpty()||!"https://mineritecommunity.fr/wiki/".equals(data.source))throw new IllegalArgumentException("Invalid wiki snapshot");
        var ids=new HashSet<String>();
        for(var e:data.entries){
            if(e.id==null||!ids.add(e.id)||!List.of("pioches","prestiges","minerais","recettes").contains(e.category)||e.title==null||e.sections==null||e.sections.isEmpty()||e.source==null||!e.source.startsWith(data.source+"#"))throw new IllegalArgumentException("Invalid wiki entry");
            for(var s:e.sections)if(s.title==null||s.lines==null||s.lines.isEmpty()||s.lines.stream().anyMatch(Objects::isNull))throw new IllegalArgumentException("Invalid wiki facts");
        }
        java.time.Instant.parse(data.retrieved);
        source=data.source;sourceName=data.sourceName;retrieved=data.retrieved;entries=List.copyOf(data.entries);
    }
    public static WikiCatalog read(Reader input){return new WikiCatalog(new Gson().fromJson(input,Data.class));}
    public Entry entry(String id){return entries.stream().filter(e->e.id.equals(id)).findFirst().orElse(null);}
    public List<Entry> search(String query,String category,String world,Set<String> favourites){
        var tokens=normalize(query).split("\\s+");
        return entries.stream().filter(e->category.equals("tous")||category.equals("favoris")&&favourites.contains(e.id)||e.category.equals(category))
            .filter(e->world.isEmpty()||world.equals(e.world))
            .filter(e->{String text=normalize(e.searchable());return Arrays.stream(tokens).allMatch(text::contains);}).toList();
    }
    public Entry reference(String line){
        String text=normalize(line).replace("lingot(s)","lingot").replace("lingots","lingot");
        String kind=text.contains("pioche")?"pioches":text.contains("lingot")?"recettes":"";
        if(kind.isEmpty())return null;
        
        return entries.stream().filter(e->e.category.equals(kind)).sorted(Comparator.comparingInt((Entry e)->e.title.length()).reversed())
            .filter(e->{String name=normalize(e.title);if(text.contains(name))return true;
                if(!kind.equals("recettes"))return false;
                String material=name.replaceFirst("^lingot (?:de netherite |d'|de )?","");
                return text.matches(".*(?<![a-z])"+java.util.regex.Pattern.quote(material)+"(?![a-z]).*");}).findFirst().orElse(null);
    }
    public static String normalize(String value){return Normalizer.normalize(value==null?"":value,Normalizer.Form.NFD).replaceAll("\\p{M}","").replace('’','\'').toLowerCase(Locale.FRANCE).strip();}
}
