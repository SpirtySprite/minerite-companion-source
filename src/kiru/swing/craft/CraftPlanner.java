package kiru.swing.craft;
import java.util.*;
public final class CraftPlanner {
    public record Row(String id,long required,long owned,long missing,int depth,boolean raw){}
    public record Plan(List<Row> rows,boolean ready,boolean complete){public List<Row> materials(){return rows.stream().filter(Row::raw).toList();}}
    public static Plan plan(String id,long amount,Map<String,Long> owned){
        if(!CraftRecipes.ITEMS.containsKey(id))throw new IllegalArgumentException("Unknown recipe");
        if(amount<1||amount>1_000_000)throw new IllegalArgumentException("Quantity must be 1 to 1000000");
        var rows=expandTargets(Map.of(id,amount),owned);
        return new Plan(List.copyOf(rows),rows.stream().filter(Row::raw).allMatch(r->r.missing()==0),rows.getFirst().missing()==0);
    }
    /** Share one stock pool across upgrades and the final hand-in. */
    static List<Row> expandTargets(Map<String,Long> targets,Map<String,Long> owned){
        var pool=new HashMap<>(owned);
        var rows=new ArrayList<Row>();
        targets.forEach((id,amount)->expand(id,amount,pool,rows,0));
        return rows;
    }
    private static void expand(String id,long amount,Map<String,Long> pool,List<Row> rows,int depth){
        var item=CraftRecipes.ITEMS.get(id);long available=Math.min(amount,Math.max(0,pool.getOrDefault(id,0L)));pool.put(id,Math.max(0,pool.getOrDefault(id,0L)-available));
        long missing=amount-available;rows.add(new Row(id,amount,available,missing,depth,item.recipe().isEmpty()));
        if(missing>0)for(var part:item.recipe())expand(part.id(),Math.multiplyExact(missing,part.amount()),pool,rows,depth+1);
    }
}
