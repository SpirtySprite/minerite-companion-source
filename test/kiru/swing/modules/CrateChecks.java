package kiru.swing.modules;

import static kiru.swing.modules.CrateKeys.Kind.*;

final class CrateChecks {
    static void run(){
        for(var widget:kiru.swing.hud.HudLayout.Widget.values()){
            fr.minerite.companion.api.CompanionApi.HudWidget.valueOf(widget.name());
        }
        var shortcut=new CrateKeys.Shortcut();
        if(!shortcut.press(true,true) || shortcut.press(true,true) || shortcut.press(false,true)
                || shortcut.press(true,false) || !shortcut.press(true,false))throw new AssertionError("Shortcut repeat");
        var startup=new CrateKeys.Startup();
        if(startup.ready(true)||startup.ready(false)||startup.ready(true)||startup.ready(false)
                ||startup.ready(false)||!startup.ready(false))throw new AssertionError("Wait for input release");
        var saved=new java.util.LinkedHashMap<String,CrateLoot.Row>();
        var baseline=java.util.Map.of("a",new CrateLoot.Row("Éclat",7),"key",new CrateLoot.Row("Clé",4));
        if(CrateLoot.compare(baseline,baseline,saved))throw new AssertionError("Slot swaps counted as loot");
        var after=java.util.Map.of("a",new CrateLoot.Row("Éclat",11),"key",new CrateLoot.Row("Clé",3),"b",new CrateLoot.Row("Éclat",8));
        CrateLoot.compare(baseline,after,saved);
        if(saved.size()!=2||saved.get("a").count()!=4||saved.get("b").count()!=8)throw new AssertionError("Merged stacks or distinct variants");
        var gson=new com.google.gson.Gson();
        var settings=gson.fromJson("{\"crateLoot\":"+gson.toJson(saved)+"}",ModuleSettings.Data.class);
        if(!saved.equals(settings.crateLoot)||settings.crateSeconds!=5)throw new AssertionError("Loot persistence");
        var reward=java.util.Map.of("last",new CrateLoot.Row("Récompense finale",3));
        if(!CrateLoot.compare(java.util.Map.of(),reward,settings.crateLoot) ||
                CrateLoot.compare(reward,reward,settings.crateLoot) || settings.crateLoot.get("last").count()!=3)
            throw new AssertionError("Delayed reward counted incorrectly");
        if(!ModuleCatalog.widgets("crates").contains(kiru.swing.hud.HudLayout.Widget.CRATE_LOOT))throw new AssertionError("Missing HUD");
        var glyphs=PackGlyphs.entries();
        for(var kind:values()) {
            if(CrateKeys.parse("§6Clé "+kind.label,true,glyphs)!=kind)throw new AssertionError(kind.label);
        }
        String[] labels={"\ua614","\ue03b","\ua448","\ua88b","\ue042","COFFRE EVENTS"};
        String[] keys={"Clé Noël","Clé de vote","Clé Pets","CLÉ PETS+","Clé Skins","Clé Events"};
        for(int i=0;i<keys.length;i++){
            if(CrateKeys.parse(keys[i],true,glyphs)!=values()[i] || CrateKeys.parse(labels[i],false,glyphs)!=values()[i])
                throw new AssertionError("Mismatch "+keys[i]);
        }
        for(String bad:new String[]{"Noël","Clé","Clé du donjon","Obtenir une Clé Pets","Pioche Noël","Clé Pets Plus Extra"})
            if(CrateKeys.parse(bad,true,glyphs)!=null)throw new AssertionError("Not a key "+bad);
        int[] counts={69,34,35,93,68};
        var batch=new CrateKeys.Batch(counts);
        var timers=new CrateKeys.Timers();
        int tick=0;
        int[] previous=new int[counts.length];
        while(batch.left()>0 && tick++<10000){
            int mask=0;
            long now=tick*50_000_000L;
            for(int i=0;i<counts.length;i++){
                if(batch.deadline[i]==tick+148)counts[i]--;
                if(timers.ready(i,now))mask|=1<<i;
            }
            batch.observe(counts,tick);
            int id=batch.next(mask);
            if(id>=0){
                if(batch.deadline[id]!=0)throw new AssertionError("Duplicate use before confirmation");
                if(previous[id]!=0 && tick-previous[id]!=100)throw new AssertionError("Animation timing");
                previous[id]=tick;
                timers.start(id,now,5);
                batch.sent(id,counts[id],tick,5);
            }
            if(tick==5 && java.util.Arrays.stream(batch.deadline).anyMatch(d->d<=0))throw new AssertionError("Serialized independent crates");
        }
        if(batch.left()!=0||batch.used!=299||batch.failed!=0)throw new AssertionError("Incomplete batch");
        var stalled=new CrateKeys.Batch(new int[]{3,1,7});
        stalled.sent(0,3,1,5);
        if(stalled.next(3)!=1)throw new AssertionError("Blocked crate prevented rotation");
        stalled.sent(1,1,2,5);
        stalled.observe(new int[]{3,0,7},162);
        if(stalled.next(3)!=-1||stalled.used!=1||stalled.failed!=1||stalled.left()!=10)throw new AssertionError("Unconfirmed spend");
        System.out.println("CRATE_CHECKS_PASSED 299 simulated keys, independent crates, glyph matching, missing responses");
    }
}
