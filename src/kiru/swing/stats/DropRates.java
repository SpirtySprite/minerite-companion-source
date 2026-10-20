package kiru.swing.stats;
import java.util.*;
import kiru.swing.hud.DropDisplayName;
public final class DropRates {
    public static final class Rate {public long units,lastBlock;}
    public static void record(SessionBook.Session session,SessionBook.Drop drop,long amount,Map<String,String> glyphs){
        if(amount<=0||!(drop.model+" "+drop.name).toLowerCase(Locale.ROOT).contains("fragment"))return;
        String rarity=DropDisplayName.of(drop.name,drop.model,glyphs).rarity();if(rarity.isEmpty())return;
        var rate=session.rarityDrops.computeIfAbsent(rarity,k->new Rate());rate.units+=amount;rate.lastBlock=session.observedBlocks;
    }
    public static double percentage(SessionBook.Session s,Rate r){long total=s.rarityDrops.values().stream().mapToLong(v->v.units).sum();return total==0?0:r.units*100.0/total;}
    public static long since(SessionBook.Session s,Rate r){return Math.max(0,s.observedBlocks-(r==null?0:r.lastBlock));}
}
