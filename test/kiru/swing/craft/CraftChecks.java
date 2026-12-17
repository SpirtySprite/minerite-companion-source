package kiru.swing.craft;
import java.util.*;
import com.google.gson.Gson;
public final class CraftChecks {
    public static void main(String[] args)throws Exception{
        var positions=new WorldStorageIndex();
        var saved=List.of("world:server:a:-42","world:server:b:-42","world:server:a:0","ender","world:server:a:invalid");
        positions.rebuild(saved,"server:a");
        require(positions.remove(42)==null&&saved.get(0).equals(positions.remove(-42))&&positions.remove(-42)==null,
            "Shulker lookup must be exact and evict a mined box once");
        require(saved.get(2).equals(positions.remove(0)),"Origin shulker was not indexed");
        positions.rebuild(saved,"server:b");
        require(saved.get(1).equals(positions.remove(-42))&&positions.remove(0)==null,"Dimension swap left stale shulker data");
        positions.rebuild(saved,null);
        require(positions.remove(-42)==null,"Disconnected world still indexed");
        try(var reader=java.nio.file.Files.newBufferedReader(java.nio.file.Path.of("assets/kiru/wiki.json"))){
            require(CraftRecipes.namedResource("Lingot de Netherite \ua593",Map.of("\ua593","mythique")).equals("mythique_ingot"),"Glyph ingot");
            require(CraftRecipes.namedResource("Fragment d’Astrallyth",Map.of()).equals("astrallyth_fragment"),"Astrallyth fragment");
            require(PrestigePlan.coins("\ua447 2,500,000")==2500000&&PrestigePlan.coins("\ua447 2.5M")==-1,"Exact money only");
            require(PrestigePlan.progress("Miner 250 / 1 000").endsWith("(reste 750)"),"Lore counter");
            var planner=new PrestigePlan(kiru.swing.wiki.WikiCatalog.read(reader));
            require(PrestigePlan.rank("\ua437 4")==4&&PrestigePlan.rank("Prestige : 10")==10&&PrestigePlan.rank("Être prestige 2")==-1,"Prestige detection");
            require(planner.pickaxe("nexo:mythique_pickaxe","")==11&&planner.pickaxe("","Pioche Peu Commun")==3&&planner.pickaxe("","Pioche")==-1,"Pickaxe detection");
            for(int rank=0;rank<10;rank++)for(int tier=0;tier<20;tier++){
                var plan=planner.next(rank,tier,Map.of());
                require(plan.xp()==100*(rank+1)&&plan.steps().size()==1+Math.max(0,Math.min(13+rank,19)-tier),"Wrong route or level");
            }
            var plan=planner.next(0,13,Map.of("astrallyth_ingot",31L,"astrallyth_fragment",4L,"primordial_ingot",1L));
            require(plan.coins()==10000000&&plan.rows().stream().mapToLong(CraftPlanner.Row::missing).sum()==6,"Final hand-in after stock");
            var fromLegend=planner.next(0,8,Map.of("mythique_ingot",1L));
            require(fromLegend.rows().stream().anyMatch(r->r.id().equals("mythique_ingot")&&r.required()==10&&r.missing()==9),"Mythic cost or shared stock");
            var late=planner.next(6,19,Map.of("spectral_ingot",1L,"nebullyth_fragment",740L));
            require(late.rows().stream().anyMatch(r->r.id().equals("nebullyth_fragment")&&r.missing()==10),"Spectral credit");
            require(planner.next(9,19,Map.of()).rows().size()==1,"Prestige ten must not request another Void ingot");
        }
        require(CraftRecipes.identify("minecraft:paper","nexo:legendaire_ingot").equals("legendaire_ingot"),"Real Nexo ingot not matched");
        require(CraftRecipes.identify("minecraft:paper","nexo:legendaire_fragment").equals("legendaire_fragment"),"Real Nexo fragment not matched");
        require(CraftRecipes.identify("minecraft:paper","other:legendaire_ingot").isEmpty(),"Unrelated custom item falsely matched");
        var normal=CraftPlanner.plan("netherite",1,Map.of());require(need(normal,"gold")==4&&need(normal,"scrap")==4,"Vanilla netherite costs wrong");
        var ultimate=CraftPlanner.plan("ultime_ingot",1,Map.of());require(need(ultimate,"gold")==64&&need(ultimate,"scrap")==64&&need(ultimate,"legendaire_fragment")==16&&need(ultimate,"ultime_fragment")==4,"Ultimate recursive cost wrong");
        var ancestral=CraftPlanner.plan("ancestral_ingot",1,Map.of());require(need(ancestral,"gold")==4096&&need(ancestral,"legendaire_fragment")==1024&&need(ancestral,"ancestral_fragment")==4,"Ancestral chain wrong");
        var partial=CraftPlanner.plan("ultime_ingot",1,Map.of("legendaire_ingot",3L,"netherite",4L));require(need(partial,"gold")==0&&need(partial,"legendaire_fragment")==4,"Existing intermediate ingots were not credited");
        require(CraftPlanner.plan("ultime_ingot",1,Map.of("legendaire_ingot",4L,"ultime_fragment",4L)).ready(),"Ready materials not recognized");
        var done=CraftPlanner.plan("ancestral_ingot",1,Map.of("ancestral_ingot",1L));require(done.complete()&&done.rows().size()==1,"Already-owned output still expands recipe");
        require(need(CraftPlanner.plan("ancestral_ingot",1_000_000,Map.of()),"gold")==4_096_000_000L,"Large target overflowed");
        var profile=new CraftData.Profile();var ec=new CraftData.Storage();ec.kind="ender";ec.counts.put("gold",20L);profile.storage.put("ender",ec);profile.extra.put("gold",2L);
        var box=new CraftData.Storage();box.kind="carried";box.heldIdentity="box";box.counts.put("scrap",27L);profile.storage.put("box",box);
        var totals=StorageTotals.combine(profile,Map.of("gold",3L),Map.of("box",1L));require(totals.owned().get("gold")==25&&totals.owned().get("scrap")==27&&totals.unknown()==0,"Storage/inventory/manual totals wrong");
        totals=StorageTotals.combine(profile,Map.of("scrap",27L),Map.of());require(totals.owned().get("scrap")==27,"Payload and saved shulker counted twice");
        totals=StorageTotals.combine(profile,Map.of(),Map.of("box",2L));require(!totals.owned().containsKey("scrap")&&totals.unknown()==2,"Ambiguous identical shulkers guessed or doubled");
        ec.included=false;require(!StorageTotals.combine(profile,Map.of(),Map.of()).storage().containsKey("gold"),"Excluded storage still counted");
        var fresh=new CraftData.Storage();fresh.kind="ender";fresh.counts.put("gold",1L);profile.storage.put("ender",fresh);require(StorageTotals.combine(profile,Map.of(),Map.of()).storage().get("gold")==1,"New storage snapshot added instead of replacing old");
        profile.pinned="mythique_ingot";profile.target=2;var data=new CraftData();data.profiles.put("server-a|uuid",profile);var copy=new Gson().fromJson(new Gson().toJson(data),CraftData.class);require(copy.profiles.get("server-a|uuid").pinned.equals("mythique_ingot")&&!copy.profiles.containsKey("server-b|uuid"),"Storage/pin persistence or server isolation failed");
        var intent=new StorageIntent();long now=1_000_000_000L;
        intent.command("ec",false,now);require(intent.matches(StorageIntent.Kind.ENDER,now+1),"Ender chest request not tracked");
        intent.command("ah",false,now+2);require(!intent.matches(StorageIntent.Kind.ENDER,now+3),"Failed /ec leaked into an unrelated menu");
        intent.command(" /SHULKER  ",true,now);require(intent.matches(StorageIntent.Kind.HELD_SHULKER,now+1),"Held shulker command not tracked");
        intent.command("spawn",true,now+2);require(!intent.matches(StorageIntent.Kind.HELD_SHULKER,now+3),"Held shulker request survived a different command");
        intent.command("sb",false,now);require(!intent.matches(StorageIntent.Kind.HELD_SHULKER,now+1),"Non-shulker item linked to storage");
        intent.request(StorageIntent.Kind.ENDER,now);require(!intent.matches(StorageIntent.Kind.ENDER,now+10_000_000_000L),"Storage intent did not expire");intent.clear();require(!intent.matches(StorageIntent.Kind.ENDER,now),"Cleared storage intent survived reconnect");
        var malformed=new Gson().fromJson("{\"profiles\":{\"null\":null,\"account\":{\"pinned\":null,\"target\":-5,\"extra\":{\"gold\":null,\"scrap\":-1},\"storage\":{\"broken\":null,\"ender\":{\"kind\":\"ender\",\"counts\":null,\"unknownBoxes\":null,\"direct\":null},\"unknown\":{\"kind\":null}},\"items\":{\"netherite\":{\"item\":\"invalid ID\",\"model\":null,\"name\":null}}}}}",CraftData.class);
        malformed.sanitize();var repaired=malformed.profiles.get("account");require(malformed.profiles.size()==1&&repaired.pinned.isEmpty()&&repaired.target==1&&repaired.extra.isEmpty(),"Old crafting preferences not repaired");
        require(repaired.items.get("netherite").item.equals("minecraft:netherite_ingot")&&!repaired.storage.get("unknown").included&&StorageTotals.combine(repaired,Map.of(),Map.of()).unknown()==0,"Incomplete storage or icon data can still crash totals");
        require(StorageTotals.combine(new CraftData.Profile(),Map.of(),Map.of("many boxes",Long.MAX_VALUE,"more boxes",Long.MAX_VALUE)).unknown()==Integer.MAX_VALUE,"Unknown box count overflowed");
        System.out.println("KIRU_CRAFT_CHECKS_PASSED recursive costs, storage intent cancellation, repaired history, bounded totals and account isolation");
    }
    private static long need(CraftPlanner.Plan p,String id){return p.rows().stream().filter(r->r.id().equals(id)).mapToLong(CraftPlanner.Row::missing).sum();}
    private static void require(boolean b,String text){if(!b)throw new IllegalStateException(text);}
}
