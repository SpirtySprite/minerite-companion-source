package kiru.swing.clicker;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;

public final class ClickerGame {
    public static final double LIMIT=1e120;
    public static final double OFFLINE_LIMIT=8*60*60;
    public static final double OFFLINE_EFFICIENCY=.5;
    public static final double PRESTIGE_THRESHOLD=25000000000d;
    private final ClickerState state;
    private final ArrayDeque<Long> clicks=new ArrayDeque<>();
    private long inputClock=Long.MIN_VALUE;
    public ClickerGame(ClickerState state){this.state=state==null?new ClickerState():state;sanitize();}
    public ClickerState state(){return state;}
    public double nodeMaxHealth(){return ClickerCatalog.zone(state.zone).health()*ClickerAdventure.healthFactor(state);}
    public double nodeHealth(){return state.nodeHealth;}
    public double multiplier(){
        double relicBonus=ClickerCatalog.RELICS.stream().filter(value->state.relics.contains(value.id())).mapToDouble(ClickerCatalog.Relic::bonus).sum();
        return bound(starMultiplier()*(1+relicBonus)*factor("all")*ClickerLegacy.multiplier(state));
    }
    public double clickDamage(){
        double combo=state.gameSeconds<state.comboUntil?state.combo*.02*(1+level("combo")*.1):0;
        return bound(2*multiplier()*factor("click")*(1+combo)*(active(state.buffUntil)?3:1)*(active(state.laserUntil)?4:1));
    }
    public double passiveDamage(){return passive(false);}
    public double starMultiplier(){return 1+.18*Math.log1p(ClickerAdventure.mutedTrial(state)?0:bound(state.totalStars));}
    public double machineDamage(String id){var machine=ClickerCatalog.machine(id);return machine==null||ClickerAdventure.manualTrial(state)?0:bound(machine.damage()*multiplier()*factor("passive")*(active(state.buffUntil)?3:1));}
    private double passive(boolean ignoreBurst){
        if(ClickerAdventure.manualTrial(state))return 0;
        double base=0;for(var machine:ClickerCatalog.MACHINES)base=bound(base+machine.damage()*state.machines.getOrDefault(machine.id(),0));
        return bound(base*multiplier()*factor("passive")*(!ignoreBurst&&active(state.buffUntil)?3:1));
    }
    public double rewardPerBlock(){return bound(ClickerCatalog.zone(state.zone).reward()*factor("reward")*(1+.04*Math.log1p(ClickerAdventure.mutedTrial(state)?0:bound(state.totalStars))));}
    public double criticalChance(){return Math.clamp(.05+additive("crit"),0,.75);}
    public boolean click(long nowMillis){
        if(nowMillis<0)return false;
        if(inputClock!=Long.MIN_VALUE&&nowMillis<inputClock)return false;
        inputClock=nowMillis;
        while(!clicks.isEmpty()&&nowMillis-clicks.getFirst()>=1000)clicks.removeFirst();
        if(clicks.size()>=12)return false;
        clicks.addLast(nowMillis);
        state.totalClicks=bound(state.totalClicks+1);state.combo=Math.min(25,state.gameSeconds<state.comboUntil?state.combo+1:1);state.comboUntil=state.gameSeconds+1.5;
        damage(clickDamage()*(random()<criticalChance()?4:1));ClickerPacks.awardClicker(state);if(state.adventure.boostHits>0)state.adventure.boostHits--;return true;
    }
    public void advance(double seconds){
        if(!Double.isFinite(seconds)||seconds<=0)return;
        seconds=Math.min(OFFLINE_LIMIT,seconds);
        double boosted=Math.clamp(state.buffUntil-state.gameSeconds,0,seconds);
        double base=passive(true);
        damage(bound(base*(seconds+boosted*2)));
        state.gameSeconds=bound(state.gameSeconds+seconds);
        if(state.gameSeconds>=state.comboUntil)state.combo=0;
    }
    public double advanceOffline(double seconds){
        if(!Double.isFinite(seconds)||seconds<=0)return 0;
        double elapsed=Math.min(OFFLINE_LIMIT,seconds);
        damage(bound(passive(true)*elapsed*OFFLINE_EFFICIENCY));
        state.gameSeconds=bound(state.gameSeconds+elapsed);state.offlineSeconds=bound(state.offlineSeconds+elapsed);
        state.combo=0;state.comboUntil=0;state.buffUntil=0;state.laserUntil=0;
        return elapsed;
    }
    public boolean buy(String id,int amount){
        if(amount<0)return false;
        var machine=ClickerCatalog.machine(id);var upgrade=ClickerCatalog.upgrade(id);
        if(machine==null&&upgrade==null)return false;
        if(machine!=null&&ClickerAdventure.manualTrial(state))return false;
        if(machine!=null&&!machineUnlocked(id)||upgrade!=null&&!upgradeUnlocked(id))return false;
        int owned=machine!=null?state.machines.getOrDefault(id,0):level(id),limit=machine!=null?10000:upgrade.maxLevel();
        if(owned>=limit)return false;
        String currency=machine!=null?"coins":upgrade.currency();
        int count=amount==0?maximumAffordable(id,limit-owned):Math.min(Math.clamp(amount,1,1000),limit-owned);
        if(count<=0)return false;
        double cost=purchaseCost(id,count);if(!spend(currency,cost))return false;
        (machine!=null?state.machines:state.upgrades).put(id,owned+count);if(machine!=null)state.adventure.recruits=Math.min(9000000000000000L,state.adventure.recruits+count);return true;
    }
    public int maximumAffordable(String id,int maximum){
        var machine=ClickerCatalog.machine(id);var upgrade=ClickerCatalog.upgrade(id);if(machine==null&&upgrade==null||machine!=null&&!machineUnlocked(id)||upgrade!=null&&!upgradeUnlocked(id))return 0;
        String currency=machine!=null?"coins":upgrade.currency();int owned=machine!=null?state.machines.getOrDefault(id,0):level(id);
        int available=(machine!=null?10000:upgrade.maxLevel())-owned,low=0,high=Math.min(Math.clamp(maximum,0,1000),Math.max(0,available));
        while(low<high){int middle=low+(high-low+1)/2;if(purchaseCost(id,middle)<=balance(currency))low=middle;else high=middle-1;}
        return low;
    }
    public double cost(String id,int amount){
        var machine=ClickerCatalog.machine(id);var upgrade=ClickerCatalog.upgrade(id);if(machine==null&&upgrade==null)return LIMIT;
        if(amount==0){int affordable=maximumAffordable(id,1000);return affordable==0?0:cost(id,affordable);}
        return bound(purchaseCost(id,amount));
    }
    private double purchaseCost(String id,int amount){
        var machine=ClickerCatalog.machine(id);var upgrade=ClickerCatalog.upgrade(id);
        int owned=machine!=null?state.machines.getOrDefault(id,0):level(id),limit=machine!=null?10000:upgrade.maxLevel();
        int count=Math.min(Math.clamp(amount,1,1000),Math.max(0,limit-owned));if(count==0)return 0;
        double base=machine!=null?machine.baseCost():upgrade.baseCost(),growth=machine!=null?machine.growth():upgrade.growth();
        return base*Math.pow(growth,owned)*Math.expm1(Math.log(growth)*count)/(growth-1);
    }
    public boolean machineUnlocked(String id){return ClickerCatalog.machine(id)!=null&&unlockReason(id).isEmpty();}
    public boolean upgradeUnlocked(String id){return ClickerCatalog.upgrade(id)!=null&&unlockReason(id).isEmpty();}
    public boolean researchUnlocked(String id){return ClickerCatalog.research(id)!=null&&unlockReason(id).isEmpty();}
    public String unlockReason(String id){
        var machine=ClickerCatalog.machine(id);
        if(machine!=null){
            if(ClickerAdventure.manualTrial(state))return "Le défi actuel interdit le recrutement";
            if(!zoneUnlocked(machine.zone()))return "Région requise : "+ClickerCatalog.zone(machine.zone()).name();
            int index=ClickerCatalog.MACHINES.indexOf(machine);
            if(index>0){var previous=ClickerCatalog.MACHINES.get(index-1);if(state.machines.getOrDefault(previous.id(),0)<5)return "Recruter 5 "+previous.name()+" : "+state.machines.getOrDefault(previous.id(),0)+" / 5";}
            return "";
        }
        var upgrade=ClickerCatalog.upgrade(id);
        if(upgrade!=null){
            String zone=switch(id){
                case "luck","focus","training","efficient_carts","reinforced_drills"->"copper";
                case "alloy","condenser","prism","resonant_tips","gem_sorters"->"crystal";
                case "heat_shields","magma_pistons"->"nether";
                case "void_edges","ender_logistics"->"end";
                case "astral_cores","stellar_pulse"->"astral";
                default->"quarry";
            };
            if(!zoneUnlocked(zone))return "Région requise : "+ClickerCatalog.zone(zone).name();
            int ascensions=id.equals("heirloom")?2:id.equals("constellation")?1:0;
            if(state.prestigeCount<ascensions)return "Accomplir "+ascensions+" ascension(s) : "+state.prestigeCount+" / "+ascensions;
            String required=switch(id){case "efficient_carts"->"cart";case "reinforced_drills"->"drill";case "resonant_tips"->"resonator";case "heat_shields"->"furnace";case "magma_pistons"->"laser";case "void_edges"->"portal";case "ender_logistics"->"sentinel";case "astral_cores"->"observatory";case "stellar_pulse"->"core";default->"";};
            if(!required.isEmpty()&&state.machines.getOrDefault(required,0)<5)return "Recruter 5 "+ClickerCatalog.machine(required).name()+" : "+state.machines.getOrDefault(required,0)+" / 5";
            if(id.equals("survey_tools")&&state.blocks<100)return "Extraire 100 blocs : "+(long)state.blocks+" / 100";
            return "";
        }
        var research=ClickerCatalog.research(id);
        if(research!=null){
            String zone=switch(id){case "hydraulics","fracture","drilling_math","salvage_lines"->"copper";case "polish","crystal_memory","deep_samples"->"crystal";case "thermal","echo","heat_exchange"->"nether";case "autonomy","precision","void_motors"->"end";case "horizon","astral_survey","eternal_archive"->"astral";default->"quarry";};
            if(!zoneUnlocked(zone))return "Région requise : "+ClickerCatalog.zone(zone).name();
            if(!research.requires().isEmpty()&&!state.research.containsKey(research.requires()))return "Recherche requise : "+ClickerCatalog.research(research.requires()).name();
            if(id.equals("memory")&&state.prestigeCount<1)return "Accomplir une première ascension";
            return "";
        }
        return "Amélioration inconnue";
    }
    public double researchCost(String id){var research=ClickerCatalog.research(id);return research==null?LIMIT:research.cost();}
    public boolean research(String id){
        var research=ClickerCatalog.research(id);if(research==null||state.research.containsKey(id)||!researchUnlocked(id))return false;
        if(!spend(research.currency(),research.cost()))return false;state.research.put(id,1);return true;
    }
    public boolean unlockZone(String id){
        var zone=ClickerCatalog.ZONES.stream().filter(value->value.id().equals(id)).findFirst().orElse(null);
        if(zone==null||zoneUnlocked(id)||!zoneAvailable(id))return false;
        int index=ClickerCatalog.ZONES.indexOf(zone);if(index>0&&!zoneUnlocked(ClickerCatalog.ZONES.get(index-1).id()))return false;
        if(!spend("coins",zone.unlockCost()))return false;state.unlockedZones.add(id);return true;
    }
    public boolean zoneAvailable(String id){return ClickerCatalog.ZONES.stream().anyMatch(zone->zone.id().equals(id))&&zoneUnlockReason(id).isEmpty();}
    public String zoneUnlockReason(String id){
        var zone=ClickerCatalog.ZONES.stream().filter(value->value.id().equals(id)).findFirst().orElse(null);
        if(zone==null)return "Région inconnue";
        if(zoneUnlocked(id))return "";
        int index=ClickerCatalog.ZONES.indexOf(zone);
        if(index>0&&!zoneUnlocked(ClickerCatalog.ZONES.get(index-1).id()))return "Explorer d’abord "+ClickerCatalog.ZONES.get(index-1).name();
        if(state.blocks<zone.requiredBlocks())return "Extraire "+(long)zone.requiredBlocks()+" blocs : "+(long)state.blocks+" / "+(long)zone.requiredBlocks();
        if(index>0){var previous=ClickerCatalog.MACHINES.get(index*2-1);int owned=state.machines.getOrDefault(previous.id(),0);if(owned<5)return "Recruter 5 "+previous.name()+" : "+owned+" / 5";}
        return "";
    }
    public boolean selectZone(String id){if(!zoneUnlocked(id)||state.zone.equals(id))return false;state.zone=id;state.nodeHealth=nodeMaxHealth();state.combo=0;return true;}
    public boolean zoneUnlocked(String id){return state.unlockedZones.contains(id)&&ClickerCatalog.ZONES.stream().anyMatch(value->value.id().equals(id));}
    public boolean claimable(String id){var objective=ClickerCatalog.objective(id);return objective!=null&&!claimed(id)&&progress(id)>=objective.target();}
    public boolean claim(String id){
        var objective=ClickerCatalog.objective(id);if(!claimable(id))return false;
        (id.startsWith("mission_")?state.claimedMissions:state.claimedAchievements).add(id);
        earn("coins",objective.coins());earn("gems",objective.gems());earn("essence",objective.essence());earn("stars",objective.stars());return true;
    }
    public boolean claimed(String id){return state.claimedMissions.contains(id)||state.claimedAchievements.contains(id);}
    public double progress(String id){var objective=ClickerCatalog.objective(id);return objective==null?0:metric(objective.metric());}
    public double goal(String id){var objective=ClickerCatalog.objective(id);return objective==null?0:objective.target();}
    public double metric(String name){return switch(name){case "coins"->state.totalCoins;case "clicks"->state.totalClicks;case "blocks"->state.blocks;case "machines"->state.machines.values().stream().mapToInt(Integer::intValue).sum();case "research"->ClickerCatalog.RESEARCH.stream().filter(r->state.research.containsKey(r.id())).count();case "zones"->state.unlockedZones.size();case "prestige"->state.prestigeCount;case "packs"->state.packsOpened;case "upgrades"->state.upgrades.values().stream().mapToInt(Integer::intValue).sum();default->0;};}
    public double prestigeReward(){return state.runCoins<PRESTIGE_THRESHOLD?0:Math.floor(Math.min(1000,5+3*Math.log10(state.runCoins/PRESTIGE_THRESHOLD)));}
    public boolean prestige(){
        double reward=prestigeReward();if(reward<1||!state.adventure.challenge.isEmpty())return false;
        earn("stars",reward);state.prestigeCount=Math.min(1000000,state.prestigeCount+1);
        ClickerRunReset.reset(state,ClickerRunReset.Layer.ASCENSION);return true;
    }
    public boolean activate(String id,long nowMillis){
        if(nowMillis<0||ClickerAdventure.mutedTrial(state))return false;
        if("overdrive".equals(id)){if(state.gameSeconds<state.buffCooldown)return false;state.buffUntil=state.gameSeconds+15;state.buffCooldown=state.gameSeconds+90;return true;}
        if("laser".equals(id)){if(state.gameSeconds<state.laserCooldown||!spend("essence",5))return false;state.laserUntil=state.gameSeconds+20;state.laserCooldown=state.gameSeconds+120;return true;}
        return false;
    }
    public double balance(String currency){return switch(currency){case "coins"->state.coins;case "gems"->state.gems;case "essence"->state.essence;case "stars"->state.stars;default->0;};}
    private void damage(double amount){
        amount=bound(amount);if(amount<=0)return;
        state.totalDamage=bound(state.totalDamage+amount);
        double health=nodeMaxHealth(),used=health-state.nodeHealth,broken=Math.floor((amount+used)/health);
        if(broken<1){state.nodeHealth=Math.max(Math.ulp(health),state.nodeHealth-amount);return;}
        double remainder=(amount+used)%health;state.nodeHealth=remainder==0?health:Math.max(Math.ulp(health),health-remainder);
        double previousCoins=state.runCoins;earn("coins",bound(broken*rewardPerBlock()));
        int zoneIndex=ClickerCatalog.ZONES.indexOf(ClickerCatalog.zone(state.zone));
        double gemEvents=Math.max(0,Math.floor(Math.sqrt(state.runCoins/5))-Math.floor(Math.sqrt(previousCoins/5))),essenceEvents=Math.max(0,Math.floor(Math.sqrt(state.runCoins/1000))-Math.floor(Math.sqrt(previousCoins/1000)));
        earn("gems",bound(gemEvents*(zoneIndex+1)*factor("gems")));
        earn("essence",bound(essenceEvents*Math.max(1,zoneIndex)*factor("essence")));
        state.rewardCycle=(int)((state.rewardCycle+broken%25)%25);state.blocks=bound(state.blocks+broken);state.nodeSerial=(state.nodeSerial+(long)(broken%1000000))%1000000;
        for(var relic:ClickerCatalog.RELICS)if(state.blocks>=relic.blocks())state.relics.add(relic.id());
        ClickerPacks.awardClicker(state);
    }
    private double factor(String kind){
        double result=1;for(var upgrade:ClickerCatalog.UPGRADES)if(upgrade.kind().equals(kind))result=bound(result+upgrade.power()*level(upgrade.id()));
        for(var research:ClickerCatalog.RESEARCH)if(research.kind().equals(kind)&&state.research.containsKey(research.id()))result=bound(result*(1+research.power()));
        return bound(result*(1+ClickerPacks.bonus(state,kind))*ClickerLegacy.factor(state,kind)*ClickerAdventure.factor(state,kind));
    }
    private double additive(String kind){double result=ClickerPacks.bonus(state,kind)+ClickerAdventure.additive(state,kind);for(var upgrade:ClickerCatalog.UPGRADES)if(upgrade.kind().equals(kind))result+=upgrade.power()*level(upgrade.id());for(var research:ClickerCatalog.RESEARCH)if(research.kind().equals(kind)&&state.research.containsKey(research.id()))result+=research.power();return result;}
    private int level(String id){return state.upgrades.getOrDefault(id,0);}
    private boolean active(double until){return state.gameSeconds<until;}
    private boolean spend(String currency,double amount){if(!Double.isFinite(amount)||amount<0||balance(currency)<amount)return false;switch(currency){case "coins"->state.coins=Math.max(0,state.coins-amount);case "gems"->state.gems=Math.max(0,state.gems-amount);case "essence"->state.essence=Math.max(0,state.essence-amount);case "stars"->state.stars=Math.max(0,state.stars-amount);default->{return false;}}return true;}
    private void earn(String currency,double amount){amount=bound(amount);switch(currency){case "coins"->{state.coins=bound(state.coins+amount);state.totalCoins=bound(state.totalCoins+amount);state.runCoins=bound(state.runCoins+amount);}case "gems"->{state.gems=bound(state.gems+amount);state.totalGems=bound(state.totalGems+amount);}case "essence"->{state.essence=bound(state.essence+amount);state.totalEssence=bound(state.totalEssence+amount);}case "stars"->{state.stars=bound(state.stars+amount);state.totalStars=bound(state.totalStars+amount);}default->{}}}
    private double random(){long seed=state.seed;seed^=seed<<13;seed^=seed>>>7;seed^=seed<<17;state.seed=seed;return (seed>>>11)*0x1.0p-53;}
    public void sanitize(){
        state.schema=ClickerState.SCHEMA;state.coins=bound(state.coins);state.gems=bound(state.gems);state.essence=bound(state.essence);state.stars=bound(state.stars);state.totalCoins=Math.max(state.coins,bound(state.totalCoins));state.totalGems=Math.max(state.gems,bound(state.totalGems));state.totalEssence=Math.max(state.essence,bound(state.totalEssence));state.totalStars=Math.max(state.stars,bound(state.totalStars));state.runCoins=bound(state.runCoins);state.blocks=bound(state.blocks);state.totalClicks=bound(state.totalClicks);state.totalDamage=bound(state.totalDamage);state.gameSeconds=bound(state.gameSeconds);state.offlineSeconds=bound(state.offlineSeconds);
        state.machines=state.machines==null?new HashMap<>():new HashMap<>(state.machines);state.upgrades=state.upgrades==null?new HashMap<>():new HashMap<>(state.upgrades);state.research=state.research==null?new HashMap<>():new HashMap<>(state.research);
        state.machines.entrySet().removeIf(entry->ClickerCatalog.machine(entry.getKey())==null||entry.getValue()==null);state.machines.replaceAll((id,count)->Math.clamp(count,0,10000));
        state.upgrades.entrySet().removeIf(entry->ClickerCatalog.upgrade(entry.getKey())==null||entry.getValue()==null);state.upgrades.replaceAll((id,count)->Math.clamp(count,0,ClickerCatalog.upgrade(id).maxLevel()));
        state.research.entrySet().removeIf(entry->(ClickerCatalog.research(entry.getKey())==null&&!ClickerLegacy.validKey(entry.getKey()))||entry.getValue()==null||entry.getValue()<1);state.research.replaceAll((id,count)->ClickerLegacy.validKey(id)?count:1);
        ClickerLegacy.sanitize(state);ClickerPacks.sanitize(state);ClickerAdventure.sanitize(state);
        state.unlockedZones=state.unlockedZones==null?new HashSet<>():new HashSet<>(state.unlockedZones);state.unlockedZones.retainAll(ClickerCatalog.ZONES.stream().map(ClickerCatalog.Zone::id).toList());state.unlockedZones.add("quarry");
        if(!zoneUnlocked(state.zone))state.zone="quarry";
        state.claimedMissions=state.claimedMissions==null?new HashSet<>():new HashSet<>(state.claimedMissions);state.claimedAchievements=state.claimedAchievements==null?new HashSet<>():new HashSet<>(state.claimedAchievements);state.relics=state.relics==null?new HashSet<>():new HashSet<>(state.relics);
        state.claimedMissions.retainAll(ClickerCatalog.MISSIONS.stream().map(ClickerCatalog.Objective::id).toList());state.claimedAchievements.retainAll(ClickerCatalog.ACHIEVEMENTS.stream().map(ClickerCatalog.Objective::id).toList());state.relics.retainAll(ClickerCatalog.RELICS.stream().map(ClickerCatalog.Relic::id).toList());
        state.prestigeCount=Math.clamp(state.prestigeCount,0,1000000);state.combo=Math.clamp(state.combo,0,25);state.rewardCycle=Math.floorMod(state.rewardCycle,25);state.nodeSerial=Math.floorMod(state.nodeSerial,1000000);if(state.seed==0)state.seed=0x4d696e6572697465L;
        state.nodeHealth=Double.isFinite(state.nodeHealth)&&state.nodeHealth>0?Math.min(nodeMaxHealth(),state.nodeHealth):nodeMaxHealth();
        state.comboUntil=timer(state.comboUntil,2);state.buffUntil=timer(state.buffUntil,15);state.buffCooldown=timer(state.buffCooldown,90);state.laserUntil=timer(state.laserUntil,20);state.laserCooldown=timer(state.laserCooldown,120);
    }
    private double timer(double value,double maximum){return Double.isFinite(value)?Math.clamp(value,0,Math.min(LIMIT,state.gameSeconds+maximum)):0;}
    public static double bound(double number){return Double.isNaN(number)||number<=0?0:Math.min(LIMIT,number);}
}
