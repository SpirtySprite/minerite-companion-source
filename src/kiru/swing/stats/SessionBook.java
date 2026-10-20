package kiru.swing.stats;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class SessionBook {
    public Session active;
    public List<Session> history = new ArrayList<>();
    public void sanitize(){
        if(history==null)history=new ArrayList<>();history.removeIf(java.util.Objects::isNull);while(history.size()>200)history.removeLast();
        if(active!=null)active.sanitize();history.forEach(Session::sanitize);
    }
    public void removeNonDrops(){
        if(active!=null)removeNonDrops(active);
        if(history!=null)for(var session:history)if(session!=null)removeNonDrops(session);
    }
    private static void removeNonDrops(Session session){
        if(session.drops!=null)session.drops.values().removeIf(drop->drop!=null&&MiningDropRules.excluded(drop.item,drop.model));
    }

    public static final class Session {
        public long started;
        public long ended;
        public long elapsedMillis;
        public String server;
        public String endReason = "";
        public boolean paused;
        public boolean cumulativePayouts;
        public BigDecimal earnings = BigDecimal.ZERO;
        public long payoutCount;
        public boolean ratesTracked;
        public long observedBlocks;
        public Map<String,DropRates.Rate> rarityDrops = new LinkedHashMap<>();
        public Map<String, Drop> drops = new LinkedHashMap<>();
        public void sanitize(){
            if(server==null)server="";if(endReason==null)endReason="";
            if(earnings==null||earnings.signum()<0)earnings=BigDecimal.ZERO;
            started=Math.max(0,started);ended=Math.max(0,ended);elapsedMillis=Math.max(0,elapsedMillis);payoutCount=Math.max(0,payoutCount);observedBlocks=Math.max(0,observedBlocks);
            if(drops==null)drops=new LinkedHashMap<>();drops.entrySet().removeIf(entry->entry.getKey()==null||entry.getValue()==null||entry.getValue().item==null||entry.getValue().item.isBlank());
            drops.values().forEach(drop->{if(drop.model==null)drop.model="";if(drop.name==null)drop.name=drop.item;drop.count=Math.clamp(drop.count,0,1_000_000_000_000L);drop.lastSeen=Math.max(0,drop.lastSeen);});
            if(rarityDrops==null)rarityDrops=new LinkedHashMap<>();rarityDrops.entrySet().removeIf(entry->entry.getKey()==null||entry.getValue()==null);
            rarityDrops.values().forEach(rate->{rate.units=Math.clamp(rate.units,0,1_000_000_000_000L);rate.lastBlock=Math.clamp(rate.lastBlock,0,observedBlocks);});
        }
        public long totalDrops() { return drops.values().stream().mapToLong(drop -> drop.count).sum(); }
    }

    public static final class Drop {
        public String item;
        public String model;
        public String name;
        public String titleJson;
        public long count;
        public long lastSeen;
        public Drop(String item, String model, String name) { this.item = item; this.model = model; this.name = name; }
    }

    public Session start(String server, long now) {
        active = new Session();
        active.cumulativePayouts = true;
        active.ratesTracked = true;
        active.server = server;
        active.started = now;
        return active;
    }

    public void finish(long now, String reason) {
        if (active == null) { return; }
        active.ended = now;
        active.endReason = reason;
        history.addFirst(active);
        while (history.size() > 200) { history.removeLast(); }
        active = null;
    }

    public static Map<String, Long> gains(Map<String, Long> before, Map<String, Long> after) {
        var result = new LinkedHashMap<String, Long>();
        after.forEach((key, value) -> {
            long delta = value - before.getOrDefault(key, 0L);
            if (delta > 0) { result.put(key, delta); }
        });
        return result;
    }
}
