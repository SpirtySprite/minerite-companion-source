package kiru.swing.clicker;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;

public final class ClickerAdventure {
    public record Artifact(String id,String name,String effect,String icon,String kind,double power){}
    public record Talent(String id,String name,String effect,String currency,int cost,String requires,String kind,double power){}
    public static final List<Artifact> ARTIFACTS=List.of(
        new Artifact("hammer","Marteau des failles","Dégâts au clic +8 % par rang","pickaxe","click",.08),
        new Artifact("clock","Horloge mécanique","Production +8 % par rang","drill","passive",.08),
        new Artifact("compass","Boussole dorée","Crédits +6 % par rang","coins","reward",.06),
        new Artifact("lens","Lentille de prospection","Gemmes +8 % par rang","gems","gems",.08),
        new Artifact("sigil","Sceau de précision","Chance critique +1 point par rang","portal","crit",.01),
        new Artifact("heart","Cœur des galeries","Tous les dégâts +4 % par rang","essence","all",.04));
    public static final List<Talent> TALENTS=List.of(
        new Talent("core_edge","Mémoire de la pioche","Dégâts au clic +20 %","cores",1,"","click",.2),
        new Talent("core_rhythm","Rythme retrouvé","Dégâts au clic +35 %","cores",2,"core_edge","click",.35),
        new Talent("core_crew","Savoir industriel","Production +20 %","cores",1,"","passive",.2),
        new Talent("core_haul","Routes de transport","Crédits +25 %","cores",2,"core_crew","reward",.25),
        new Talent("core_scout","Éclaireur","Risque des expéditions réduit de 5 points","cores",1,"","risk",.05),
        new Talent("core_study","Plans conservés","Fabrication des artefacts 15 % moins chère","cores",2,"core_scout","craft",.15),
        new Talent("cosmic_horizon","Au-delà du camp","Deux étapes supplémentaires en expédition","darkStars",1,"","depth",2),
        new Talent("cosmic_memory","Missions stellaires","Fragments des contrats +50 %","darkStars",1,"","contract",.5),
        new Talent("cosmic_socket","Troisième attache","Un troisième artefact peut être équipé","darkStars",2,"cosmic_horizon","socket",1),
        new Talent("cosmic_prism","Prisme cosmique","Gemmes gagnées +30 %","darkStars",1,"","gems",.3),
        new Talent("cosmic_cycle","Cycle prospère","Crédits gagnés +30 %","darkStars",2,"cosmic_prism","reward",.3),
        new Talent("cosmic_forge","Forge sans limites","Les artefacts peuvent atteindre le rang 8","darkStars",2,"cosmic_memory","forge",3));
    public static final List<String> CONTRACTS=List.of("clicks","blocks","recruits");
    public static final List<String> CHALLENGES=List.of("manual","muted","dense");
    public static final int LIMIT=1000000;
    private static ClickerAdventureState a(ClickerState state){return state.adventure;}
    public static boolean owned(ClickerState state,String id){return a(state).talents!=null&&a(state).talents.getOrDefault(id,0)>0;}
    public static int slots(ClickerState state){return owned(state,"cosmic_socket")?3:2;}
    public static int artifactLimit(ClickerState state){return owned(state,"cosmic_forge")?8:5;}
    public static double healthFactor(ClickerState state){return state.adventure!=null&&"dense".equals(a(state).challenge)?2:1;}
    public static boolean manualTrial(ClickerState state){return "manual".equals(a(state).challenge);}
    public static boolean mutedTrial(ClickerState state){return "muted".equals(a(state).challenge);}
    public static double additive(ClickerState state,String kind){
        double value=0;
        for(var artifact:ARTIFACTS)if(artifact.kind().equals(kind)&&a(state).equipped.contains(artifact.id()))value+=artifact.power()*a(state).artifacts.getOrDefault(artifact.id(),0);
        for(var talent:TALENTS)if(talent.kind().equals(kind)&&owned(state,talent.id()))value+=talent.power();
        return value;
    }
    public static double factor(ClickerState state,String kind){
        double bonus=additive(state,kind);
        if(kind.equals("click")){if(a(state).profession.equals("miner"))bonus+=.3;if(a(state).boostHits>0&&!mutedTrial(state))bonus+=.75;if(manualTrial(state))bonus+=2;}
        if(kind.equals("passive")&&a(state).profession.equals("engineer"))bonus+=.3;
        if(kind.equals("reward")&&a(state).profession.equals("scout"))bonus+=.2;
        return 1+bonus;
    }
    public static int artifactCost(ClickerState state,String id){
        if(ARTIFACTS.stream().noneMatch(v->v.id().equals(id)))return LIMIT;
        int next=a(state).artifacts.getOrDefault(id,0)+1;
        return (int)Math.ceil(25.0*next*next*(owned(state,"core_study")?.85:1));
    }
    public static String contractName(String id){return switch(id){case "clicks"->"Un travail de précision";case "blocks"->"Remplir les wagonnets";case "recruits"->"Renforcer l’équipe";default->"Choisir un contrat";};}
    public static double metric(ClickerState state,String id){return switch(id){case "clicks","manual"->state.totalClicks;case "blocks","dense"->state.blocks;case "recruits"->a(state).recruits;case "muted"->state.runCoins;default->0;};}
    public static double contractProgress(ClickerState state){return Math.max(0,metric(state,a(state).contract)-a(state).contractStart);}
    public static double manualProgress(ClickerState state){return Math.max(0,state.totalClicks-a(state).contractClicks);}
    public static boolean contractReady(ClickerState state){return !a(state).contract.isEmpty()&&contractProgress(state)>=a(state).contractGoal&&manualProgress(state)>=20;}
    public static int contractReward(ClickerState state){return (int)Math.floor(Math.min(100,10+a(state).contracts*2)*(owned(state,"cosmic_memory")?1.5:1));}
    public static double contractGoal(ClickerState state,String id){return switch(id){case "clicks"->Math.min(200,60+a(state).contracts*5);case "blocks"->Math.min(100000,150.0*(1+a(state).contracts));case "recruits"->Math.min(30,3+a(state).contracts/5);default->0;};}
    public static int maxDepth(ClickerState state){return 6+Math.min(2,a(state).rebirths)+(owned(state,"cosmic_horizon")?2:0);}
    public static int risk(ClickerState state,String id){int base=switch(id){case "safe"->0;case "vein"->20;case "ruin"->40;default->100;};return Math.max(0,base-(a(state).profession.equals("scout")?10:0)-(owned(state,"core_scout")?5:0));}
    public static int loot(ClickerState state,String id){int depth=a(state).routeDepth+1;return switch(id){case "safe"->4+depth;case "vein"->16+4*depth;case "ruin"->36+9*depth;default->0;};}
    public static double challengeGoal(ClickerState state,String id){int tier=a(state).challenges.getOrDefault(id,0);return switch(id){case "manual"->Math.min(600,60.0*(tier+1));case "dense"->Math.min(50000,300.0*(tier+1));default->Math.min(1e9,5000*Math.pow(3,tier));};}
    public static double challengeProgress(ClickerState state){return Math.max(0,metric(state,a(state).challenge)-a(state).challengeStart);}
    public static boolean challengeReady(ClickerState state){return !a(state).challenge.isEmpty()&&challengeProgress(state)>=a(state).challengeGoal&&state.totalClicks-a(state).challengeClicks>=20;}
    public static String challengeName(String id){return switch(id){case "manual"->"La pioche seule";case "muted"->"Sans pouvoirs";case "dense"->"Sous pression";default->"Aucun défi";};}
    public static String challengeRule(String id){return switch(id){case "manual"->"Aucune production automatique ni recrutement. Clics ×3.";case "muted"->"Bonus des éclats et pouvoirs temporaires désactivés.";case "dense"->"Les minerais résistent deux fois plus.";default->"";};}
    public static boolean rebirthReady(ClickerState state){return a(state).challenge.isEmpty()&&ClickerLegacy.resets(state)-a(state).lastHeritage>=3&&a(state).seals>=6&&a(state).challenges.values().stream().anyMatch(v->v>0);}
    public static boolean singularityReady(ClickerState state){return a(state).challenge.isEmpty()&&a(state).rebirths-a(state).lastRebirth>=3&&a(state).seals>=20&&CHALLENGES.stream().allMatch(id->a(state).challenges.getOrDefault(id,0)>0);}
    public static int rebirthReward(ClickerState state){return rebirthReady(state)?1+(int)Math.floor(Math.log1p(ClickerLegacy.resets(state)-a(state).lastHeritage)):0;}
    public static int singularityReward(ClickerState state){return singularityReady(state)?Math.max(1,(a(state).rebirths-a(state).lastRebirth)/3):0;}
    public static boolean action(ClickerState state,String action,String value){
        if(action==null||value==null)return false;var a=a(state);
        switch(action){
            case "profession":
                if(!List.of("miner","engineer","scout").contains(value)||a.routeActive||value.equals(a.profession))return false;
                a.profession=value;return true;
            case "contractStart":
                if(!CONTRACTS.contains(value)||!a.contract.isEmpty())return false;
                a.contract=value;a.contractStart=metric(state,value);a.contractClicks=state.totalClicks;a.contractGoal=contractGoal(state,value);return true;
            case "contractClaim":
                if(!contractReady(state))return false;
                a.shards=add(a.shards,contractReward(state));a.rations=add(a.rations,1);a.contracts=add(a.contracts,1);if(a.contracts%3==0)a.seals=add(a.seals,1);a.contract="";return true;
            case "contractCancel":
                if(a.contract.isEmpty())return false;a.contract="";return true;
            case "routeStart":
                if(a.routeActive||a.rations<1||a.contracts<1)return false;
                a.rations--;a.routeActive=true;a.routeIncident=false;a.routeDepth=0;a.routeLoot=0;return true;
            case "routeChoice":
                if(!a.routeActive||!List.of("safe","vein","ruin").contains(value))return false;
                int found=loot(state,value),risk=risk(state,value);a.routeDepth++;a.routeLoot=add(a.routeLoot,found);a.deepest=Math.max(a.deepest,a.routeDepth);
                if(random(a)<risk){a.routeIncident=true;a.routeLoot=Math.max(1,a.routeLoot/2);bank(state,false);}
                else if(a.routeDepth>=maxDepth(state))bank(state,true);
                return true;
            case "routeBank":
                if(!a.routeActive||a.routeDepth<1)return false;bank(state,false);return true;
            case "artifactCraft":
                var artifact=ARTIFACTS.stream().filter(v->v.id().equals(value)).findFirst().orElse(null);
                if(artifact==null||a.artifacts.getOrDefault(value,0)>=artifactLimit(state)||a.shards<artifactCost(state,value))return false;
                a.shards-=artifactCost(state,value);a.artifacts.put(value,a.artifacts.getOrDefault(value,0)+1);return true;
            case "artifactEquip":
                if(a.artifacts.getOrDefault(value,0)<1)return false;
                if(a.equipped.contains(value)){a.equipped.remove(value);return true;}
                if(a.equipped.size()>=slots(state))return false;a.equipped.add(value);return true;
            case "ritual":
                if(a.shards<20||a.boostHits>0||mutedTrial(state))return false;a.shards-=20;a.boostHits=50;return true;
            case "challengeStart":
                if(!CHALLENGES.contains(value)||!a.challenge.isEmpty()||state.prestigeCount<1)return false;
                a.challenge=value;ClickerRunReset.reset(state,ClickerRunReset.Layer.ASCENSION);a.challengeStart=metric(state,value);a.challengeClicks=state.totalClicks;
                int tier=a.challenges.getOrDefault(value,0);
                a.challengeGoal=challengeGoal(state,value);return true;
            case "challengeClaim":
                if(!challengeReady(state))return false;
                int previous=a.challenges.getOrDefault(a.challenge,0);a.challenges.put(a.challenge,Math.min(1000,previous+1));a.seals=add(a.seals,previous==0?2:1);a.shards=add(a.shards,25+Math.min(100,previous*10));a.rations=add(a.rations,2);a.challenge="";ClickerRunReset.reset(state,ClickerRunReset.Layer.ASCENSION);return true;
            case "challengeCancel":
                if(a.challenge.isEmpty())return false;a.challenge="";ClickerRunReset.reset(state,ClickerRunReset.Layer.ASCENSION);return true;
            case "talentBuy":
                var talent=TALENTS.stream().filter(v->v.id().equals(value)).findFirst().orElse(null);
                if(talent==null||owned(state,value)||!talent.requires().isEmpty()&&!owned(state,talent.requires())||talent.currency().equals("cores")&&a.rebirths<1||talent.currency().equals("darkStars")&&a.singularities<1)return false;
                int balance=talent.currency().equals("cores")?a.cores:a.darkStars;if(balance<talent.cost())return false;
                if(talent.currency().equals("cores"))a.cores-=talent.cost();else a.darkStars-=talent.cost();a.talents.put(value,1);return true;
            case "rebirth":
                if(!value.equals("confirm")||!rebirthReady(state))return false;
                a.cores=add(a.cores,rebirthReward(state));a.rebirths=add(a.rebirths,1);a.seals-=6;a.lastHeritage=ClickerLegacy.resets(state);a.challenge="";ClickerRunReset.reset(state,ClickerRunReset.Layer.RENAISSANCE);return true;
            case "singularity":
                if(!value.equals("confirm")||!singularityReady(state))return false;
                a.darkStars=add(a.darkStars,singularityReward(state));a.singularities=add(a.singularities,1);a.seals-=20;a.lastRebirth=a.rebirths;a.cores=0;a.talents.keySet().removeIf(id->id.startsWith("core_"));a.challenge="";ClickerRunReset.reset(state,ClickerRunReset.Layer.RENAISSANCE);return true;
            default:return false;
        }
    }
    private static void bank(ClickerState state,boolean completed){var a=a(state);a.shards=add(a.shards,a.routeLoot);a.expeditions=add(a.expeditions,1);if(completed)a.seals=add(a.seals,1);a.routeActive=false;}
    private static int random(ClickerAdventureState a){long seed=a.seed;seed^=seed<<13;seed^=seed>>>7;seed^=seed<<17;a.seed=seed;return (int)Long.remainderUnsigned(seed,100);}
    private static int add(int value,int amount){return (int)Math.clamp((long)value+amount,0,LIMIT);}
    public static void sanitize(ClickerState state){
        if(state.adventure==null)state.adventure=new ClickerAdventureState();var a=a(state);
        a.shards=add(a.shards,0);a.seals=add(a.seals,0);a.cores=add(a.cores,0);a.darkStars=add(a.darkStars,0);a.rations=add(a.rations,0);a.contracts=add(a.contracts,0);a.expeditions=add(a.expeditions,0);a.deepest=Math.clamp(a.deepest,0,10);a.rebirths=add(a.rebirths,0);a.singularities=add(a.singularities,0);a.lastHeritage=Math.clamp(a.lastHeritage,0,ClickerLegacy.resets(state));a.lastRebirth=Math.clamp(a.lastRebirth,0,a.rebirths);a.routeDepth=Math.clamp(a.routeDepth,0,maxDepth(state));a.routeLoot=add(a.routeLoot,0);a.boostHits=Math.clamp(a.boostHits,0,50);a.recruits=Math.clamp(a.recruits,0,9000000000000000L);
        if(a.profession==null||!List.of("miner","engineer","scout").contains(a.profession))a.profession="";
        if(a.contract==null||!CONTRACTS.contains(a.contract))a.contract="";if(a.challenge==null||!CHALLENGES.contains(a.challenge))a.challenge="";
        a.contractStart=ClickerGame.bound(a.contractStart);a.contractClicks=Math.min(state.totalClicks,ClickerGame.bound(a.contractClicks));a.contractGoal=Math.clamp(ClickerGame.bound(a.contractGoal),1,100000);a.challengeStart=ClickerGame.bound(a.challengeStart);a.challengeClicks=Math.min(state.totalClicks,ClickerGame.bound(a.challengeClicks));a.challengeGoal=Math.clamp(ClickerGame.bound(a.challengeGoal),1,1e9);
        a.artifacts=a.artifacts==null?new HashMap<>():new HashMap<>(a.artifacts);a.artifacts.entrySet().removeIf(e->e.getValue()==null||ARTIFACTS.stream().noneMatch(v->v.id().equals(e.getKey())));a.artifacts.replaceAll((id,level)->Math.clamp(level,0,8));
        a.talents=a.talents==null?new HashMap<>():new HashMap<>(a.talents);a.talents.entrySet().removeIf(e->e.getValue()==null||e.getValue()<1||TALENTS.stream().noneMatch(v->v.id().equals(e.getKey())));a.talents.replaceAll((id,level)->1);for(var node:TALENTS)if(!node.requires().isEmpty()&&!owned(state,node.requires()))a.talents.remove(node.id());
        a.challenges=a.challenges==null?new HashMap<>():new HashMap<>(a.challenges);a.challenges.entrySet().removeIf(e->e.getKey()==null||e.getValue()==null||e.getValue()<1||!CHALLENGES.contains(e.getKey()));a.challenges.replaceAll((id,level)->Math.clamp(level,0,1000));
        a.equipped=a.equipped==null?new HashSet<>():new HashSet<>(a.equipped);a.equipped.removeIf(id->a.artifacts.getOrDefault(id,0)<1);while(a.equipped.size()>slots(state))a.equipped.remove(a.equipped.stream().sorted().findFirst().orElseThrow());
        if(!a.routeActive){a.routeDepth=0;a.routeLoot=0;}if(a.seed==0)a.seed=0x43616d704d696e65L;
    }
    private ClickerAdventure(){}
}
