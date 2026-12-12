package kiru.swing.menus;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import kiru.swing.i18n.FrenchItemNames;
import kiru.swing.modules.RarityOutlines;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

/** Result indices always refer to the open container, even while the server changes its contents. */
final class StorageFinder {
    private final ItemStack[] snapshots;
    private final String[] descriptions;
    private final boolean[] matching;
    private final List<Integer> results=new ArrayList<>();
    private String rawQuery="",query="";
    private String[] tokens={};
    private int selected=-1, beforeSearch=-1, occupied;
    private long quantity;
    private Language language;
    private Map<String,String> glyphs=Map.of();

    StorageFinder(int capacity){
        snapshots=new ItemStack[capacity];descriptions=new String[capacity];matching=new boolean[capacity];
        Arrays.fill(snapshots,ItemStack.EMPTY);
    }
    void update(AbstractContainerMenu menu,String value){
        var currentGlyphs=RarityOutlines.glyphNames();
        boolean resources=language!=Language.getInstance()||!glyphs.equals(currentGlyphs);
        if(resources){language=Language.getInstance();glyphs=Map.copyOf(currentGlyphs);}
        boolean queryChanged=false;
        if(!value.equals(rawQuery)){
            rawQuery=value;
            String next=MenuRules.normalize(value).replace('_',' ');
            queryChanged=!query.equals(next);
            if(queryChanged){
                if(query.isEmpty())beforeSearch=selected;
                if(next.isEmpty())selected=beforeSearch;
                query=next;tokens=AuctionRules.searchTokens(query);
            }
        }
        boolean changed=queryChanged;
        for(int i=0;i<snapshots.length;i++){
            var live=menu.getSlot(i).getItem();
            if(!resources&&ItemStack.matches(live,snapshots[i]))continue;
            if(resources||!ItemStack.isSameItemSameComponents(live,snapshots[i])){
                descriptions[i]=live.isEmpty()?"":description(live);
            }
            snapshots[i]=live.copy();changed=true;
        }
        if(!changed)return;
        results.clear();quantity=0;occupied=0;
        for(int i=0;i<snapshots.length;i++){
            matching[i]=false;
            if(snapshots[i].isEmpty())continue;
            occupied++;
            if(!AuctionRules.matchesSearch(descriptions[i],tokens))continue;
            matching[i]=true;results.add(i);quantity+=snapshots[i].getCount();
        }
        if(results.isEmpty())selected=-1;
        else if(!matches(selected)){
            int previous=selected;
            selected=queryChanged?results.getFirst():results.stream().filter(slot->slot>=previous).findFirst().orElse(results.getLast());
        }
    }
    private String description(ItemStack item){
        var name=item.getHoverName();
        var text=new StringBuilder(name.getString()).append(' ').append(FrenchItemNames.localize(name).getString())
            .append(' ').append(BuiltInRegistries.ITEM.getKey(item.getItem()));
        for(var line:item.getOrDefault(DataComponents.LORE,ItemLore.EMPTY).lines())text.append(' ').append(line.getString());
        return AuctionRules.searchText(text.toString(),glyphs);
    }
    boolean searching(){return !query.isEmpty();}
    String query(){return query;}
    boolean matchingLine(String line){
        if(!searching())return false;
        var text=AuctionRules.searchText(line,glyphs);
        for(var word:tokens)if(text.contains(word))return true;
        return false;
    }
    int occupied(){return occupied;}
    long quantity(){return quantity;}
    int size(){return results.size();}
    int selected(){return selected;}
    int position(){return results.indexOf(selected)+1;}
    boolean matches(int index){return index>=0&&index<matching.length&&matching[index];}
    void select(int slot){if(matches(slot))selected=slot;}
    void move(int delta){if(!results.isEmpty())selected=results.get(Math.floorMod(results.indexOf(selected)+delta,results.size()));}
}
