package kiru.swing.clicker;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public final class ClickerAdventureState {
    public int shards,seals,cores,darkStars,rations=3,contracts,expeditions,deepest,rebirths,singularities,lastHeritage,lastRebirth,routeDepth,routeLoot,boostHits;
    public long recruits,seed=0x43616d704d696e65L;
    public String profession="",contract="",challenge="";
    public double contractStart,contractClicks,contractGoal,challengeStart,challengeClicks,challengeGoal;
    public boolean routeActive,routeIncident;
    public Map<String,Integer> artifacts=new HashMap<>(),talents=new HashMap<>(),challenges=new HashMap<>();
    public Set<String> equipped=new HashSet<>();
}
