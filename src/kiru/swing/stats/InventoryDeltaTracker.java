package kiru.swing.stats;

import java.util.Map;

public final class InventoryDeltaTracker {
    private Map<String,Long> previous;
    private boolean eligible;
    public boolean ready(){return eligible&&previous!=null;}
    public void baseline(Map<String,Long> counts){previous=Map.copyOf(counts);eligible=true;}
    public void reset(){previous=null;eligible=false;}
    public Map<String,Long> sample(Map<String,Long> counts,boolean gameplay){
        var gains=gameplay&&eligible&&previous!=null?SessionBook.gains(previous,counts):Map.<String,Long>of();
        previous=Map.copyOf(counts);eligible=gameplay;return gains;
    }
}
