package kiru.swing.stats;

import java.util.LinkedHashMap;

public final class MiningRateTracker {
    private record Attempt(int x,int y,int z,long time){}
    private final LinkedHashMap<Long,Attempt> attempts=new LinkedHashMap<>();
    private final LinkedHashMap<Long,Boolean> confirmed=new LinkedHashMap<>();
    private final BlockRateWindow window=new BlockRateWindow();
    public void clear(){attempts.clear();confirmed.clear();window.clear();}
    private void prune(long now){attempts.values().removeIf(a->now-a.time()>2000||now<a.time());}
    public void attempt(long key,int x,int y,int z,long now){
        prune(now);attempts.put(key,new Attempt(x,y,z,now));
        while(attempts.size()>128)attempts.remove(attempts.keySet().iterator().next());
    }
    public boolean changed(long key,int x,int y,int z,boolean previousSolid,boolean air,long now){
        if(!air){confirmed.remove(key);attempts.remove(key);return false;}
        prune(now);var direct=attempts.get(key);
        if(!previousSolid&&direct==null)return false;
        if(confirmed.containsKey(key)&&(!previousSolid||!confirmed.get(key)))return false;
        boolean nearby=direct!=null||attempts.values().stream().anyMatch(a->Math.abs((long)x-a.x())<=5&&Math.abs((long)y-a.y())<=5&&Math.abs((long)z-a.z())<=5);
        if(!nearby)return false;
        confirmed.put(key,false);window.add(now,1);
        while(confirmed.size()>131072)confirmed.pollFirstEntry();
        return true;
    }
    public void applied(long key,boolean air){if(air&&confirmed.containsKey(key))confirmed.put(key,true);}
    public long blocks(long now){return window.total(now);}
    public double average(long now){return window.average(now);}
}
