package kiru.swing.clicker;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public final class ClickerState {
    public static final int SCHEMA=2;
    public int schema=SCHEMA;
    public ClickerAdventureState adventure=new ClickerAdventureState();
    public double coins,gems,essence,stars,totalCoins,totalGems,totalEssence,totalStars,runCoins,blocks,totalClicks,totalDamage,gameSeconds,offlineSeconds;
    public String zone="quarry";
    public double nodeHealth=20;
    public Map<String,Integer> machines=new HashMap<>(),upgrades=new HashMap<>(),research=new HashMap<>();
    public Set<String> unlockedZones=new HashSet<>(Set.of("quarry")),claimedMissions=new HashSet<>(),claimedAchievements=new HashSet<>(),relics=new HashSet<>();
    public int prestigeCount,combo,rewardCycle;
    public double comboUntil,buffUntil,buffCooldown,laserUntil,laserCooldown;
    public long seed=0x4d696e6572697465L,nodeSerial,lastSavedMillis;
    public Map<String,Integer> cards=new HashMap<>(),packs=new HashMap<>(),packPity=new HashMap<>();
    public long miningBlocks,miningPackRemainder,packsOpened,packSeed=0x5061636b4d696e65L;
    public double clickerPackBlocks;
    public Map<String,Integer> packPurchases=new HashMap<>();
    public long clickerPackClaims;
}
