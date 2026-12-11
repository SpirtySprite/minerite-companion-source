package kiru.swing.clicker;

import java.util.List;
import java.util.Set;

public final class ClickerLegacy {
    public record Node(String id,String name,String description,String icon,int cost,String requires,String kind,double power) {}

    public static final List<Node> NODES=List.of(
        new Node("legacy_force","Force ancestrale","Les clics infligent 35 % de dégâts supplémentaires.","pickaxe",1,"","click",.35),
        new Node("legacy_impact","Impact profond","Double les dégâts des clics.","prestige",3,"legacy_force","click",1),
        new Node("legacy_industry","Héritage industriel","Les équipes produisent 35 % de dégâts supplémentaires.","drill",1,"","passive",.35),
        new Node("legacy_automation","Cœur mécanique","Double les dégâts des équipes.","golem",3,"legacy_industry","passive",1),
        new Node("legacy_fortune","Veine prospère","Les blocs rapportent 35 % de pièces supplémentaires.","coins",1,"","reward",.35),
        new Node("legacy_abundance","Abondance","Double les pièces rapportées par les blocs.","gems",3,"legacy_fortune","reward",1)
    );
    private static final String CROWNS="legacy_crowns",TOTAL="legacy_total",RESETS="legacy_resets",PRESTIGES="legacy_prestiges";
    private static final Set<String> COUNTERS=Set.of(CROWNS,TOTAL,RESETS,PRESTIGES);
    private static final int LIMIT=1000000;

    private ClickerLegacy() {}

    public static int crowns(ClickerState state){return value(state,CROWNS);}
    public static int resets(ClickerState state){return value(state,RESETS);}
    public static double requiredStars(ClickerState state){return 25.0+15.0*resets(state);}
    public static int ascensionsRemaining(ClickerState state){return (int)Math.max(0,3L+value(state,PRESTIGES)-Math.max(0,state.prestigeCount));}
    public static boolean ready(ClickerState state){return state!=null&&state.research!=null&&(state.adventure==null||state.adventure.challenge.isEmpty())&&resets(state)<LIMIT&&ascensionsRemaining(state)==0&&Double.isFinite(state.stars)&&state.stars>=requiredStars(state)&&value(state,TOTAL)<LIMIT;}
    public static int reward(ClickerState state){
        if(!ready(state))return 0;
        return Math.min(LIMIT-value(state,TOTAL),(int)Math.min(LIMIT,Math.floor(Math.sqrt(state.stars/requiredStars(state)))));
    }
    public static double multiplier(ClickerState state){return 1+value(state,TOTAL)*.2;}
    public static double factor(ClickerState state,String kind){
        double result=1;
        for(var node:NODES)if(node.kind().equals(kind)&&owned(state,node.id()))result*=1+node.power();
        return result;
    }
    public static boolean owned(ClickerState state,String id){return NODES.stream().anyMatch(node->node.id().equals(id))&&value(state,id)>0;}
    public static boolean buy(ClickerState state,String id){
        var node=NODES.stream().filter(entry->entry.id().equals(id)).findFirst().orElse(null);
        if(node==null||state==null||state.research==null||owned(state,id)||crowns(state)<node.cost()||!node.requires().isEmpty()&&!owned(state,node.requires()))return false;
        state.research.put(CROWNS,crowns(state)-node.cost());
        state.research.put(id,1);
        return true;
    }
    public static boolean reset(ClickerState state){
        int reward=reward(state);
        if(reward<1||state.machines==null||state.upgrades==null||state.unlockedZones==null)return false;
        int crowns=(int)Math.min(LIMIT,(long)crowns(state)+reward);
        int total=value(state,TOTAL)+reward;
        int resets=resets(state)+1;
        int prestiges=Math.clamp(state.prestigeCount,0,LIMIT);
        state.research.entrySet().removeIf(entry->!validKey(entry.getKey()));
        state.research.put(CROWNS,crowns);
        state.research.put(TOTAL,total);
        state.research.put(RESETS,resets);
        state.research.put(PRESTIGES,prestiges);
        ClickerRunReset.reset(state,ClickerRunReset.Layer.HERITAGE);
        return true;
    }
    public static boolean validKey(String id){return id!=null&&(COUNTERS.contains(id)||NODES.stream().anyMatch(node->node.id().equals(id)));}
    public static void sanitize(ClickerState state){
        if(state==null||state.research==null)return;
        for(String key:COUNTERS)if(state.research.containsKey(key))state.research.put(key,value(state,key));
        for(var node:NODES)if(state.research.containsKey(node.id()))state.research.put(node.id(),value(state,node.id())>0?1:0);
        for(var node:NODES)if(!node.requires().isEmpty()&&!owned(state,node.requires()))state.research.remove(node.id());
        if(crowns(state)>value(state,TOTAL))state.research.put(CROWNS,value(state,TOTAL));
        if(value(state,PRESTIGES)>Math.max(0,state.prestigeCount))state.research.put(PRESTIGES,Math.clamp(state.prestigeCount,0,LIMIT));
    }
    private static int value(ClickerState state,String key){
        if(state==null||state.research==null)return 0;
        Integer count=state.research.get(key);
        return count==null?0:Math.clamp(count,0,LIMIT);
    }
}
