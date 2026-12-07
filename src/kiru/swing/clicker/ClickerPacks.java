package kiru.swing.clicker;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class ClickerPacks {
    public record Pack(String id,String name,String description,String icon,String currency,double cost,int cards) {}
    public record Card(String id,String name,String description,String icon,String kind,double power,String family) {}
    public record Draw(String cardId,int copies,int level,boolean upgraded,boolean converted) {}
    public static final int MAX_PACKS=10000;
    public static final int MAX_COPIES=640;
    public static final long MINING_INTERVAL=500;
    public static final double CLICKER_INTERVAL=50;
    private static final long COUNTER_LIMIT=9000000000000000L;
    private static final int[] MILESTONES={1,3,6,10,20,40,80,160,320,640};
    public static final List<Pack> PACKS=List.of(
        new Pack("minerite","Butin de mine","Un paquet tous les 500 blocs minés sur Minerite.","pickaxe","",0,3),
        new Pack("prospection","Sac de prospection","Un sac tous les 100 coups de pioche, des bonus de blocs, ou contre des crédits.","miner","coins",2500,3),
        new Pack("crystal","Géode cristalline","Des fragments consacrés aux cristaux et aux machines.","gems","gems",25,3),
        new Pack("ancestral","Cache ancestrale","Des reliques du Nether et de l'End.","essence","essence",10,3)
    );
    public static final List<Card> CARDS=List.of(
        new Card("copper_pick","Pioche de cuivre","Dégâts par clic","pickaxe","click",.08,"prospection"),
        new Card("miners_glove","Gants du mineur","Production des ouvriers","miner","passive",.08,"prospection"),
        new Card("gold_vein","Filon doré","Pièces par bloc","coins","reward",.06,"prospection"),
        new Card("lucky_quartz","Quartz porte-bonheur","Chance de coup critique","gems","crit",.005,"prospection"),
        new Card("crystal_drill","Foreuse de cristal","Production des ouvriers","drill","passive",.1,"crystal"),
        new Card("amethyst_heart","Cœur d'améthyste","Tous les dégâts","gems","all",.04,"crystal"),
        new Card("emerald_lens","Lentille d'émeraude","Dégâts par clic","pickaxe","click",.1,"crystal"),
        new Card("gem_cart","Wagon de gemmes","Pièces par bloc","coins","reward",.08,"crystal"),
        new Card("ancient_debris","Débris ancestral","Tous les dégâts","essence","all",.06,"ancestral"),
        new Card("nether_forge","Forge du Nether","Production des ouvriers","foundry","passive",.12,"ancestral"),
        new Card("ender_eye","Œil de l'End","Chance de coup critique","portal","crit",.008,"ancestral"),
        new Card("netherite_ingot","Lingot de Netherite","Dégâts par clic","golem","click",.12,"ancestral"),
        new Card("miners_lamp","Lampe des galeries","Chance de coup critique","miner","crit",.003,"prospection"),
        new Card("bronze_compass","Boussole de bronze","Crédits par bloc","coins","reward",.04,"prospection"),
        new Card("steel_grip","Poignée d’acier","Dégâts par clic","pickaxe","click",.05,"prospection"),
        new Card("workshop_bell","Cloche d’atelier","Production des ouvriers","foundry","passive",.05,"prospection"),
        new Card("sapphire_lens","Lentille de saphir","Chance de coup critique","gems","crit",.004,"crystal"),
        new Card("quartz_rotor","Rotor de quartz","Production des ouvriers","drill","passive",.06,"crystal"),
        new Card("crystal_chisel","Burin de cristal","Dégâts par clic","pickaxe","click",.07,"crystal"),
        new Card("geode_pouch","Bourse de géodes","Gains de gemmes","gems","gems",.06,"crystal"),
        new Card("basalt_tongs","Pinces de basalte","Production des ouvriers","foundry","passive",.08,"ancestral"),
        new Card("void_dust","Poussière du vide","Gains d’essence","essence","essence",.05,"ancestral"),
        new Card("star_fossil","Fossile stellaire","Tous les dégâts","stars","all",.025,"ancestral"),
        new Card("ember_seal","Sceau des braises","Crédits par bloc","portal","reward",.06,"ancestral")
    );
    private ClickerPacks() {}
    public static Pack pack(String id){return PACKS.stream().filter(value->value.id().equals(id)).findFirst().orElse(null);}
    public static Card card(String id){return CARDS.stream().filter(value->value.id().equals(id)).findFirst().orElse(null);}
    public static int count(ClickerState state,String id){return Math.clamp(state.cards.getOrDefault(id,0),0,MAX_COPIES);}
    public static int level(ClickerState state,String id){return level(count(state,id));}
    private static int level(int count){int result=0;for(int threshold:MILESTONES)if(count>=threshold)result++;return result;}
    public static int nextMilestone(ClickerState state,String id){int count=count(state,id);for(int threshold:MILESTONES)if(count<threshold)return threshold;return MAX_COPIES;}
    public static int packCount(ClickerState state,String id){return Math.clamp(state.packs.getOrDefault(id,0),0,MAX_PACKS);}
    public static double bonus(ClickerState state,String kind){double result=0;for(Card card:CARDS)if(card.kind().equals(kind))result+=level(state,card.id())*card.power();return result;}
    public static void awardMining(ClickerState state,long blocks){
        if(blocks<=0)return;
        blocks=Math.min(blocks,COUNTER_LIMIT-state.miningBlocks);
        state.miningBlocks+=blocks;
        long total=state.miningPackRemainder+blocks;
        addPacks(state,"minerite",total/MINING_INTERVAL);
        state.miningPackRemainder=total%MINING_INTERVAL;
    }
    public static double clickerProgress(ClickerState state){return Math.max(0,ClickerGame.bound(state.totalClicks)%100);}
    public static double clickerTarget(ClickerState state){return 100;}
    public static double nextClickerMilestone(ClickerState state){return ClickerGame.bound(CLICKER_INTERVAL*Math.expm1((blockRank(state.blocks)+1)*Math.log(2.4))/1.4);}
    private static long blockRank(double blocks){return (long)Math.floor(Math.log1p(ClickerGame.bound(blocks)*1.4/CLICKER_INTERVAL)/Math.log(2.4)+1e-12);}
    public static void awardClicker(ClickerState state){
        long eligible=(long)Math.min(COUNTER_LIMIT,Math.floor(ClickerGame.bound(state.totalClicks)/100)+blockRank(state.blocks));
        long earned=Math.max(0,eligible-state.clickerPackClaims);
        if(earned>0)addPacks(state,"prospection",earned);
        state.clickerPackClaims=Math.max(state.clickerPackClaims,eligible);
        state.clickerPackBlocks=Math.max(state.clickerPackBlocks,ClickerGame.bound(state.blocks));
    }
    private static void addPacks(ClickerState state,String id,long amount){if(amount>0)state.packs.put(id,(int)Math.min(MAX_PACKS,packCount(state,id)+Math.min(MAX_PACKS,amount)));}
    public static double cost(ClickerState state,String id){return ClickerGame.bound(purchaseCost(state,id));}
    private static double purchaseCost(ClickerState state,String id){Pack pack=pack(id);return pack==null?Double.POSITIVE_INFINITY:Math.ceil(pack.cost()*Math.pow(1.055,Math.clamp(state.packPurchases.getOrDefault(id,0),0,10000)));}
    public static boolean unlocked(ClickerState state,String id){return unlockReason(state,id).isEmpty();}
    public static String unlockReason(ClickerState state,String id){
        if(pack(id)==null)return "Paquet inconnu";
        if(packCount(state,id)>0)return "";
        if(id.equals("crystal")&&!state.unlockedZones.contains("crystal"))return "Explorer les cavernes de cristal";
        if(id.equals("ancestral")&&!state.unlockedZones.contains("nether"))return "Explorer la forge du Nether";
        return "";
    }
    public static boolean affordable(ClickerState state,String id){Pack pack=pack(id);return pack!=null&&unlocked(state,id)&&(packCount(state,id)>0||!pack.currency().isEmpty()&&balance(state,pack.currency())>=purchaseCost(state,id));}
    public static List<Draw> open(ClickerState state,String id){
        Pack pack=pack(id);if(pack==null||!affordable(state,id))return List.of();
        int inventory=packCount(state,id);
        if(inventory>0)state.packs.put(id,inventory-1);else{spend(state,pack.currency(),purchaseCost(state,id));state.packPurchases.put(id,Math.min(10000,state.packPurchases.getOrDefault(id,0)+1));}
        List<Card> pool=CARDS.stream().filter(value->id.equals("minerite")||value.family().equals(id)).toList();
        var result=new java.util.ArrayList<Draw>();
        int pity=state.packPity.getOrDefault(id,0);
        for(int draw=0;draw<pack.cards();draw++){
            Card selected;
            if(pity>=4){
                int lowest=pool.stream().mapToInt(value->count(state,value.id())).min().orElse(0);
                List<Card> candidates=pool.stream().filter(value->count(state,value.id())==lowest).toList();
                selected=candidates.get(random(state,candidates.size()));pity=0;
            }else selected=pool.get(random(state,pool.size()));
            int before=count(state,selected.id()),after=Math.min(MAX_COPIES,before+1);
            boolean upgraded=level(after)>level(before),converted=before==MAX_COPIES;
            if(converted){state.essence=ClickerGame.bound(state.essence+1);state.totalEssence=ClickerGame.bound(state.totalEssence+1);}else state.cards.put(selected.id(),after);
            pity=upgraded?0:Math.min(4,pity+1);
            result.add(new Draw(selected.id(),after,level(after),upgraded,converted));
        }
        state.packPity.put(id,pity);state.packsOpened=Math.min(COUNTER_LIMIT,state.packsOpened+1);
        return List.copyOf(result);
    }
    private static int random(ClickerState state,int bound){long seed=state.packSeed;if(seed==0)seed=0x5061636b4d696e65L;seed^=seed<<13;seed^=seed>>>7;seed^=seed<<17;state.packSeed=seed;return (int)Long.remainderUnsigned(seed,bound);}
    private static double balance(ClickerState state,String currency){double value=switch(currency){case "coins"->state.coins;case "gems"->state.gems;case "essence"->state.essence;default->0;};return Double.isFinite(value)?Math.max(0,value):0;}
    private static void spend(ClickerState state,String currency,double cost){switch(currency){case "coins"->state.coins-=cost;case "gems"->state.gems-=cost;case "essence"->state.essence-=cost;default->{}}}
    public static void sanitize(ClickerState state){
        state.cards=clean(state.cards,true);state.packs=clean(state.packs,false);
        state.packPurchases=clean(state.packPurchases,false);
        state.clickerPackClaims=Math.clamp(state.clickerPackClaims,0,COUNTER_LIMIT);
        state.packPity=state.packPity==null?new HashMap<>():new HashMap<>(state.packPity);
        state.packPity.entrySet().removeIf(entry->pack(entry.getKey())==null||entry.getValue()==null);
        state.packPity.replaceAll((id,value)->Math.clamp(value,0,4));
        state.miningBlocks=Math.clamp(state.miningBlocks,0,COUNTER_LIMIT);state.miningPackRemainder=Math.clamp(state.miningPackRemainder,0,MINING_INTERVAL-1);
        state.packsOpened=Math.clamp(state.packsOpened,0,COUNTER_LIMIT);
        state.clickerPackBlocks=Double.isFinite(state.clickerPackBlocks)?Math.clamp(state.clickerPackBlocks,0,ClickerGame.bound(state.blocks)):0;
        if(state.packSeed==0)state.packSeed=0x5061636b4d696e65L;
    }
    private static Map<String,Integer> clean(Map<String,Integer> source,boolean cards){
        var result=source==null?new HashMap<String,Integer>():new HashMap<>(source);
        result.entrySet().removeIf(entry->entry.getValue()==null||(cards?card(entry.getKey())==null:pack(entry.getKey())==null));
        result.replaceAll((id,value)->Math.clamp(value,0,cards?MAX_COPIES:MAX_PACKS));return result;
    }
}
