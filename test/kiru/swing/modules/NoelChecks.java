package kiru.swing.modules;

import java.util.List;
import com.google.gson.Gson;

public final class NoelChecks {
    public static void main(String[] args){
        for(int day=0;day<24;day++){
            long click=day*1_000_000_000L;
            require(!NoelPacing.canReopen(click,click+999_999_999L),"Early calendar reopen");
            require(NoelPacing.canReopen(click,click+1_000_000_000L),"One second from click");
            require(NoelPacing.canReopen(click,click+1_300_000_000L),"Extra wait after slow response");
        }
        require(NoelHolograms.day("§c§lJour 1")==1,"Formatted header missed");
        require(NoelHolograms.day("Jour 24")==24,"Last day missed");
        for(String invalid:List.of("Jour 0","Jour 25","Jour 999","Bonjour 1","Jour 1 récompense"))
            require(NoelHolograms.day(invalid)==0,"Unrelated label accepted: "+invalid);
        var matches=NoelHolograms.detect(List.of(line("§cJour 1",0,2,0),line("§fsapin",0,1.75,0),
            line("Jour 2",3,2,0),line("cadeau",3,1.75,0),line("Boutique",0,3,0)));
        require(matches.size()==2&&matches.get(0).day()==1&&matches.get(0).code().equals("sapin")
            &&matches.get(1).code().equals("cadeau"),"Neighboring holograms mixed up");
        require(NoelHolograms.detect(List.of(line("Jour 1",0,2,0),line("sapin",1,1.75,0))).isEmpty(),"Distant text paired");
        require(NoelHolograms.detect(List.of(line("Jour 1",0,2,0),line("sapin",0,2.25,0))).isEmpty(),"Text above header paired");
        require(NoelHolograms.detect(List.of(line("Jour 1",0,2,0),line("sapin",0,.5,0))).isEmpty(),"Separate hologram paired");
        require(NoelHolograms.detect(List.of(line("Jour 1",0,2,0),line("sapin",.1,1.75,0),line("cadeau",-.1,1.75,0))).isEmpty(),"Ambiguous text guessed");
        var multiline=NoelHolograms.detect(List.of(line("§cJour 24\n§fPère Noël",0,2,0)));
        require(multiline.size()==1&&multiline.getFirst().code().equals("Père Noël"),"Multiline display missed");
        require(NoelHolograms.detect(List.of(line("Jour 1\nsapin\nCliquez ici",0,2,0))).isEmpty(),"Extra menu text accepted");
        for(String header:List.of("✦ Jour n° 4 ✦", "[Jour #4]", "Jour\u00a0４", "Jour \u200b4", "DAY 4"))
            require(NoelHolograms.day(header)==4,"Decorated header missed: "+header);
        var spaced=NoelHolograms.detect(List.of(line("Jour 4",0,2,0),line("Code : flocon",.3,1,0)));
        require(spaced.size()==1&&spaced.getFirst().code().equals("flocon"),"Wider spacing or code prefix missed");
        var blankLines=NoelHolograms.detect(List.of(line("\nJour 4\n\nCode : flocon\n",0,2,0)));
        require(blankLines.size()==1&&blankLines.getFirst().code().equals("flocon"),"Blank display lines missed");
        var adjacent=NoelHolograms.detect(List.of(line("Jour 3",0,2,0),line("Jour 4",.35,2,0),line("flocon",.35,1.75,0)));
        require(adjacent.size()==1&&adjacent.getFirst().day()==4,"Code stolen from closer day");
        var tiny=NoelHolograms.detect(List.of(line("ᴊᴏᴜʀ 10",0,2,0),line("ᴄᴏᴅᴇ : Givre-É7",0,1.995,0),
            line("Jour 11",.004,2,0),line("Noix",.004,1.995,0)));
        require(tiny.size()==2&&tiny.get(0).code().equals("Givre-É7")&&tiny.get(1).code().equals("Noix"),"Miniature columns lost or mixed");
        var anchored=NoelHolograms.detect(List.of(line("Jour 3",0,2,0),line("Code : flocon",0,2,0)));
        require(anchored.size()==1&&anchored.getFirst().code().equals("flocon"),"Explicit coincident label missed");
        require(NoelHolograms.detect(List.of(line("Jour 3",0,2,0),line("Boutique",0,2,0))).isEmpty(),"Guessed a coincident unlabelled name");
        require(NoelHolograms.detect(List.of(line("Jour 3",0,2,0),line("Jour 4",0,2,0),line("Code : sapin",0,2,0))).isEmpty(),"Ambiguous day guessed");
        var scanner=new NoelHolograms.Scanner();
        for(int i=0;i<600;i++){
            var moving=List.of(line("Jour 3",i,2,0),line("Code : sapin",i+(i%2),1.75,0),line("Other "+i,1250,15,12));
            var scan=scanner.scan(moving);
            require(scan.headers().getFirst().x()==i&&scan.codes().size()==1-i%2,"A cached label retained its last position");
        }
        scanner.clear();
        require(scanner.scan(List.of()).headers().isEmpty(),"Cleared cache retained a day");
        require(scanner.scan(List.of(line("Jour 3\nCode : sapin\nunrelated",0,2,0))).codes().isEmpty(),"Long label truncated into a valid code");
        var inline=NoelHolograms.scan(List.of(line("Jour 12 · Code : Éclat-42",0,2,0),line("Jour 13 - Récompense",3,2,0)));
        require(inline.headers().size()==1&&inline.codes().size()==1&&inline.codes().getFirst().code().equals("Éclat-42"),"Inline code or unrelated caption misclassified");
        var headerOnly=NoelHolograms.headers(List.of(line("Jour 4",0,2,0)));
        var memory=new NoelSightings();memory.update(headerOnly,List.of());
        require(memory.markers().size()==1&&memory.markers().getFirst().found().code().isEmpty(),"Incomplete hologram hidden");
        memory.update(headerOnly,spaced);memory.update(List.of(),List.of());
        require(memory.markers().getFirst().remembered()&&memory.markers().getFirst().found().code().equals("flocon"),"Unloaded marker lost");
        memory.update(headerOnly,List.of());
        require(!memory.markers().getFirst().remembered()&&memory.markers().getFirst().found().code().equals("flocon"),"Partial reload lost known code");
        memory.clear();require(memory.markers().isEmpty(),"World change retained stale positions");
        var discoveries=new NoelDiscoveries();var stored=new java.util.LinkedHashMap<Integer,String>();
        require(discoveries.record(stored,matches),"New discoveries not recorded");
        require(!discoveries.record(stored,matches),"Repeated scan changed saved codes");
        require(discoveries.poll().day()==1&&discoveries.poll().day()==2&&discoveries.poll()==null,"New titles overwritten or duplicated");
        var reconnect=new NoelDiscoveries();reconnect.record(stored,matches);
        require(reconnect.poll()==null,"Saved codes re-announced after reconnect");
        discoveries.record(stored,List.of(new NoelHolograms.Found(1,"étoile",0,2,0)));
        require(stored.get(1).equals("étoile")&&discoveries.poll()==null,"Corrected code re-announced an already known day");
        discoveries.record(stored,headerOnly);require(!stored.containsKey(4)&&discoveries.poll()==null,"Header without code announced");
        discoveries.record(stored,spaced);discoveries.clear();require(discoveries.poll()==null,"World reset retained pending titles");
        var settings=new NoelCalendar.Settings();settings.calendars.put("server-a|2026",new java.util.LinkedHashMap<>(java.util.Map.of(1,"sapin")));
        var restored=new Gson().fromJson(new Gson().toJson(settings),NoelCalendar.Settings.class);
        require(restored.enabled&&restored.calendars.get("server-a|2026").get(1).equals("sapin")
            &&!restored.calendars.containsKey("server-a|2027")&&!restored.calendars.containsKey("server-b|2026"),"Saved calendar scope lost");
        require(new Gson().fromJson("{}",ModuleSettings.Data.class).noel.enabled,"Old configuration migration failed");
        System.out.println("NOEL_CHECKS_PASSED formatted and multiline holograms, spatial pairing, false positives, saved codes");
    }
    private static NoelHolograms.Line line(String text,double x,double y,double z){return new NoelHolograms.Line(text,x,y,z);}
    private static void require(boolean value,String message){if(!value)throw new IllegalStateException(message);}
}
