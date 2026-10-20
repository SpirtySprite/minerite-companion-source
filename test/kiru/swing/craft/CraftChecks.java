package kiru.swing.craft;
import java.util.*;
import com.google.gson.Gson;
public final class CraftChecks {
    public static void main(String[] args){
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
        System.out.println("KIRU_CRAFT_CHECKS_PASSED real item identities, recursive chain, intermediate credit, large quantities, readiness, replacement snapshots, shulker deduplication and account/server persistence");
    }
    private static long need(CraftPlanner.Plan p,String id){return p.rows().stream().filter(r->r.id().equals(id)).mapToLong(CraftPlanner.Row::missing).sum();}
    private static void require(boolean b,String text){if(!b)throw new IllegalStateException(text);}
}
