package kiru.swing.craft;

import java.util.*;
import java.util.regex.Pattern;
import kiru.swing.hud.ServerCounterRules;
import kiru.swing.wiki.WikiCatalog;

/** Compile the bundled wiki once. Mining objectives are not ingredients. */
public final class PrestigePlan {
    public record Step(String title,long coins,int level,Map<String,Long> items,List<String> tasks){}
    public record Plan(String target,long coins,int xp,List<Step> steps,List<CraftPlanner.Row> rows){}
    private record Gate(int target,Step step){}
    private final List<Step> upgrades=new ArrayList<>();
    private final List<Gate> gates=new ArrayList<>();
    private final List<String> tiers=new ArrayList<>();
    private static final Pattern TEXT=Pattern.compile("^(?:mon )?prestige(?: actuel)?\\s*[:»#|\\-]?\\s*(\\d{1,2})(?:\\s*/\\s*10)?$");
    private static final Pattern HAVE=Pattern.compile("posseder (\\d+) (.+)");

    public PrestigePlan(WikiCatalog wiki){
        for(var e:wiki.entries)if(e.category().equals("pioches")){
            String name=e.title().substring("Pioche ".length());
            if(!upgrades.isEmpty()&&!tiers.getLast().equals(name))throw new IllegalArgumentException(e.title());
            if(tiers.isEmpty())tiers.add(name);
            tiers.add(e.target());
            upgrades.add(step(name+" → "+e.target(),e.sections().getFirst().lines(),0,0));
        }
        for(int rank=1;rank<=10;rank++){
            var entry=wiki.entry("prestige_"+rank);
            var prices=entry.sections().getFirst().lines();
            var conditions=entry.sections().get(1).lines();
            int target=tiers.indexOf(conditions.getFirst().substring("Atteindre la Pioche ".length()));
            if(target<0)throw new IllegalArgumentException(entry.title());
            String price=prices.getFirst();
            long coins=Long.parseLong(price.substring(0,price.length()-1))*(price.endsWith("B")?1_000_000_000L:1_000_000L);
            gates.add(new Gate(target,step(entry.title(),conditions,coins,Integer.parseInt(prices.get(1).split(" ")[0]))));
        }
    }
    private static Step step(String title,List<String> lines,long coins,int level){
        var items=new LinkedHashMap<String,Long>();
        var tasks=new ArrayList<String>();
        for(String line:lines){
            String text=WikiCatalog.normalize(line);
            var have=HAVE.matcher(text);
            if(have.matches()){
                String resource=have.group(2);
                String suffix=resource.startsWith("lingot")?"_ingot":resource.startsWith("fragment")?"_fragment":"_ore";
                String id=resource.replaceFirst("^[^ ]+ (?:d'|de )?","").replace(' ','_')+suffix;
                if(!CraftRecipes.ITEMS.containsKey(id))throw new IllegalArgumentException(line);
                items.merge(id,Long.parseLong(have.group(1)),Long::sum);
            }else if(text.endsWith(" coins"))coins=Long.parseLong(text.replaceAll("\\D",""));
            else if(text.startsWith("atteindre le niveau"))level=Integer.parseInt(text.replaceAll("\\D",""));
            else if(!text.startsWith("atteindre la pioche")&&!text.startsWith("etre prestige"))tasks.add(line);
        }
        return new Step(title,coins,level,Collections.unmodifiableMap(items),List.copyOf(tasks));
    }
    public List<String> tiers(){return Collections.unmodifiableList(tiers);}
    public static int rank(String line){
        var value=ServerCounterRules.parse(line).get(ServerCounterRules.Counter.PRESTIGE);
        if(value==null){
            var matcher=TEXT.matcher(WikiCatalog.normalize(line.replaceAll("§.","")));
            if(!matcher.matches())return -1;
            value=matcher.group(1);
        }
        return value.matches("0?[0-9]|10")?Integer.parseInt(value):-1;
    }
    /** Ignore abbreviated balances. A rounded 1.2M is not an exact stock count. */
    static long coins(String line){
        String value=ServerCounterRules.parse(line).get(ServerCounterRules.Counter.MONEY);
        if(value==null||!value.matches("[0-9]+(?:[,.\\h][0-9]{3})*"))return -1;
        try{return Long.parseLong(value.replaceAll("\\D",""));}
        catch(NumberFormatException outOfRange){return -1;}
    }
    static String progress(String line){
        String clean=line.replaceAll("§.","");
        var match=Pattern.compile("([0-9][0-9,.\\h]*)/\\h*([0-9][0-9,.\\h]*)").matcher(clean);
        if(!match.find())return clean;
        try{
            long current=Long.parseLong(match.group(1).replaceAll("\\D",""));
            long total=Long.parseLong(match.group(2).replaceAll("\\D",""));
            return clean+" (reste "+Math.max(0,total-current)+")";
        }catch(NumberFormatException outOfRange){return clean;}
    }
    public int pickaxe(String model,String name){
        String label=WikiCatalog.normalize(name.replaceAll("§.","")).replaceAll("[^a-z ]"," ").replaceAll(" +"," ").strip();
        for(int i=tiers.size()-1;i>=0;i--){
            String tier=WikiCatalog.normalize(tiers.get(i));
            if(model.equals("nexo:"+tier.replace(' ','_')+"_pickaxe"))return i;
        }
        for(int i=tiers.size()-1;i>=0;i--){
            String tier=WikiCatalog.normalize(tiers.get(i));
            if(label.equals("pioche "+tier)||label.equals(tier+" pickaxe")||label.equals("pioche "+tier+" niveau"))return i;
        }
        return -1;
    }
    public Plan next(int rank,int tier,Map<String,Long> stock){
        if(rank<0||rank>=gates.size()||tier<0||tier>=tiers.size())throw new IllegalArgumentException("Invalid prestige or tier");
        Gate gate=gates.get(rank);
        var steps=new ArrayList<Step>();
        for(int i=tier;i<gate.target;i++)steps.add(upgrades.get(i));
        steps.add(gate.step);
        var targets=new LinkedHashMap<String,Long>();
        for(var step:steps)step.items.forEach((id,n)->targets.merge(id,n,Long::sum));
        var totals=new LinkedHashMap<String,CraftPlanner.Row>();
        for(var r:CraftPlanner.expandTargets(targets,stock)){
            totals.merge(r.id(),r,(a,b)->new CraftPlanner.Row(a.id(),a.required()+b.required(),a.owned()+b.owned(),
                    a.missing()+b.missing(),Math.min(a.depth(),b.depth()),a.raw()));
        }
        return new Plan(tiers.get(gate.target),steps.stream().mapToLong(Step::coins).sum(),gate.step.level,
                List.copyOf(steps),List.copyOf(totals.values()));
    }
}
