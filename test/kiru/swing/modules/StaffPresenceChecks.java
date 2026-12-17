package kiru.swing.modules;

import com.google.gson.Gson;
import java.util.Arrays;
import java.util.List;
import static kiru.swing.modules.StaffPresence.Source.*;

public final class StaffPresenceChecks {
    private static void require(boolean ok,String message) { if (!ok) throw new AssertionError(message); }
    private static final long WALL=1_800_000_000_000L;
    public static void main(String[] args) {
        require(StaffPresence.NAMES.equals(List.of("Circowl","WG_Jason","PsyKoZonTop","rnagol","Yxo_0")),"Roster changed");
        require(StaffPresence.minerite("MINERITE.FR:25565") && StaffPresence.minerite("play.minerite.fr."),"Host or port");
        for (String host:new String[]{"notminerite.fr","minerite.fr.example","localhost",null})
            require(!StaffPresence.minerite(host),"Wrong server "+host);
        var p=new StaffPresence();
        require(p.index("YXO_0")==4 && p.index("Yxo_00")==-1,"Name match");
        p.reset();
        require(p.poll(0,30,false)==null,"Request while typing or disabled");
        var first=p.poll(0,30,true);
        require(first.input().equals("/msg Cir") && first.matches(5,3,"CIRCOWL"),"Prefix/completion");
        require(!first.matches(5,3,"Circowl2") && !first.matches(5,3,"Cir") && !first.matches(5,3,"PsyKoZonTop"),"Lookalike");
        require(first.matches(8,0,"cowl") && !first.matches(100,0,"cowl"),"Suffix range");
        p.reply(0,true,50,WALL);
        require(p.pending(first.id(),100)!=null && p.get(0).source()==UNKNOWN,"User suggestion stolen");
        p.reply(first.id(),true,200,WALL+200);
        require(p.get(0).source()==SUGGESTED && !p.get(0).spectator(),"Completion misclassified");
        require(p.poll(5999,30,true)==null,"Request burst");
        for (int i=1;i<5;i++) {
            var next=p.poll(6000L*i,30,true);
            require(next!=null && next.index()==i && next.id()!=first.id(),"Round robin");
            require(next.input().equals(List.of("","/msg WG_","/msg Psy","/msg rna","/msg Yxo").get(i)),"Incorrect input");
            p.reply(next.id(),false,6000L*i+90,WALL+6000L*i);
        }
        var again=p.poll(30000,30,true);
        require(again.index()==0,"Refresh");
        p.poll(35000,30,false);
        p.reply(again.id(),true,35001,WALL+35001);
        require(p.get(0).source()==UNKNOWN && p.get(0).last()==WALL+200,"Timeout, stale reply or missed expiry");
        require(p.history(WALL+40000).size()==1,"Suggestion history");
        p.reset();
        var pending=p.poll(41000,30,true);
        p.roster(0,true,true,WALL+42000);
        p.reply(pending.id(),true,43000,WALL+43000);
        require(p.get(0).source()==ROSTER && p.get(0).spectator(),"Spectator overwritten by completion");
        p.roster(0,true,true,WALL+44000);
        require(p.get(0).first()==WALL+42000 && p.get(0).last()==WALL+44000,"First/last observation");
        p.roster(0,true,false,WALL+45000);
        require(!p.get(0).spectator() && p.history(WALL+46000).getFirst().spectator(),"Mode change");
        for(int i=1;i<5;i++)p.roster(i,true,false,WALL+46000);
        require(p.poll(49000,30,true)==null,"Visible names queried");
        p.roster(4,false,false,WALL+49000);
        var yxo=p.poll(49001,30,true);
        require(yxo.index()==4,"Missing name overlooked");
        p.reset();
        var fresh=p.poll(50000,30,true);
        p.reply(yxo.id(),true,50001,WALL+50001);
        require(fresh.id()!=yxo.id() && p.get(4).source()==UNKNOWN,"Leaked result after reconnect");
        p.reply(fresh.id(),true,50003,WALL+50003);
        p.stopSuggestions();
        require(p.get(0).source()==UNKNOWN,"Stale result after disabling");
        var restored=new StaffPresence();
        var gson=new Gson();
        restored.restore(Arrays.asList(gson.fromJson(gson.toJson(p.history(WALL+60000)),StaffPresence.Observation[].class)),WALL+60000);
        require(restored.get(0).source()==UNKNOWN && restored.get(0).last()==WALL+50003,"Restored as online");
        require(restored.history(WALL+60000).equals(p.history(WALL+60000)),"Log round trip");
        for(int i=0;i<130;i++){
            restored.roster(2,true,true,WALL+60000+i);
            restored.roster(2,false,false,WALL+60000+i);
        }
        require(restored.history(WALL+70000).size()==100 && restored.history(WALL+700_000_000L).isEmpty(),"Log retention");
        restored.clearHistory(WALL+70000);
        require(restored.history(WALL+70000).isEmpty() && restored.get(2).last()==0,"Clear history");
        customPlayers();
        System.out.println("STAFF_PRESENCE_CHECKS_PASSED defaults, custom players, timing, suggestions, roster priority, spectator, history and reconnect");
    }

    private static void customPlayers() {
        var gson=new Gson();
        var old=gson.fromJson("{}",ModuleSettings.Data.class);
        require(old.extraStaff.isEmpty() && StaffPresence.cleanExtras(null).isEmpty(),"Older config changed");
        var p=new StaffPresence(Arrays.asList(null," abc ","ABC","rnagol","x","<tag>","Name_01234567890"));
        require(p.extras().equals(List.of("abc","Name_01234567890")),"Custom name normalization");
        var initial=p.names();
        for (String invalid:new String[]{null,"","  ","X2","12345678901234567","/op","line\nbreak","köral","<br>","a b","a.b","-test-"}) {
            require(p.add(invalid)==StaffPresence.Addition.INVALID,"Invalid name accepted");
        }
        require(p.add(" AbC ")==StaffPresence.Addition.DUPLICATE && p.add("YXO_0")==StaffPresence.Addition.DUPLICATE,"Duplicate");
        require(!p.remove("Circowl") && !p.remove("nobody") && p.names()==initial,"Invalid edit changed list");
        require(p.add(" Mine_Test ")==StaffPresence.Addition.ADDED && p.index("mine_test")==7,"New player");
        require(initial.size()==7 && p.names().size()==8,"Roster snapshot changed in place");
        for (int i=0;i<5;i++) p.roster(i,true,false,WALL);
        p.roster(6,true,true,WALL+1);
        p.roster(7,true,false,WALL+2);
        var request=p.poll(0,30,true);
        require(request.index()==5 && request.input().equals("/msg abc") && request.matches(5,3,"ABC"),"Custom request");
        require(p.remove("aBc") && p.index("Mine_Test")==6,"Remove by name");
        p.reply(request.id(),true,1,WALL+10);
        require(p.pending(request.id(),1)==null && p.get(5).spectator() && p.get(5).first()==WALL+1
                && !p.get(6).spectator() && p.get(6).first()==WALL+2,"Stale reply or wrong observation after removal");
        require(p.remove("Name_01234567890") && p.get(5).name().equals("Mine_Test") && p.get(5).first()==WALL+2,"Moved session lost");
        p.roster(5,false,false,WALL+11);
        require(p.poll(5999,30,true)==null,"Edit bypassed rate limit");
        var next=p.poll(6000,30,true);
        require(next.index()==5 && next.input().equals("/msg Min") && next.matches(8,0,"e_Test"),"Reindexed request");
        p.reply(request.id(),true,6001,WALL+6001);
        require(p.get(5).source()==UNKNOWN && p.pending(next.id(),6002)!=null,"Delayed response reused position");
        p.reply(next.id(),true,6003,WALL+6003);
        require(p.get(5).source()==SUGGESTED && !p.get(5).spectator(),"Custom suggestion");
        p.reset();
        old.extraStaff=p.extras();
        var reloaded=new StaffPresence(gson.fromJson(gson.toJson(old),ModuleSettings.Data.class).extraStaff);
        reloaded.restore(p.history(WALL+7000),WALL+7000);
        require(reloaded.names().equals(p.names()) && reloaded.get(5).source()==UNKNOWN && reloaded.get(5).last()==WALL+6003,"Reload changed roster or last seen");
        require(reloaded.history(WALL+7000).equals(p.history(WALL+7000)) && reloaded.index("Name_01234567890")==-1,"Retained history changed roster");
        require(reloaded.remove("Mine_Test") && reloaded.names().equals(StaffPresence.NAMES),"Last removal");
        var many=new StaffPresence();
        for (int i=0;i<30;i++) many.add("extra_"+i);
        for (int i=0;i<70;i++) {
            long tick=i*6000L;
            var item=many.poll(tick,30,true);
            require(item!=null && item.index()==i%35,"Player starved at "+i);
            many.reply(item.id(),true,tick+10,WALL+tick);
            require(many.poll(tick+5999,30,true)==null,"Larger list increased rate");
        }
        for(int i=0;i<35;i++) require(many.get(i).first()==WALL+i*6000L,"Suggestion expired before next check");
    }
}
