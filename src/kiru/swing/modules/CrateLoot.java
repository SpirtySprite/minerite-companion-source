package kiru.swing.modules;

import java.util.*;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

public final class CrateLoot {
    public record Row(String name,long count) {}
    private final Map<String,Row> previous=new HashMap<>();
    private static List<Row> cached;
    private ItemStack[] seen;

    static boolean compare(Map<String,Row> before,Map<String,Row> after,Map<String,Row> totals){
        boolean changed=false;
        for(var entry:after.entrySet()){
            String id=entry.getKey();
            Row current=entry.getValue(),old=before.get(id);
            long gain=current.count-(old==null?0:old.count);
            if(gain<=0)continue;
            Row prior=totals.get(id);
            totals.put(id,new Row(current.name,(prior==null?0:prior.count)+gain));
            changed=true;
        }
        return changed;
    }

    void begin(LocalPlayer player){
        seen=new ItemStack[player.getInventory().getContainerSize()];
        Arrays.fill(seen,ItemStack.EMPTY);
        snapshot(player,previous);
    }
    private void snapshot(LocalPlayer player,Map<String,Row> target){
        var inv=player.getInventory();
        for(int i=0;i<seen.length;i++){
            var stack=inv.getItem(i);
            if(!ItemStack.matches(stack,seen[i]))seen[i]=stack.copy();
            if(stack.isEmpty())continue;
            String name=stack.getHoverName().getString();
            String id=BuiltInRegistries.ITEM.getKey(stack.getItem())+"|"+stack.get(DataComponents.ITEM_MODEL)
                    +"|"+stack.get(DataComponents.CUSTOM_MODEL_DATA)+"|"+stack.get(DataComponents.ENCHANTMENTS)+"|"+name;
            var old=target.get(id);
            target.put(id,new Row(name,stack.getCount()+(old==null?0:old.count)));
        }
    }
    void observe(LocalPlayer player){
        for(int i=0;i<seen.length;i++)if(!ItemStack.matches(seen[i],player.getInventory().getItem(i))){
            var current=new HashMap<String,Row>();
            snapshot(player,current);
            if(compare(previous,current,ModuleSettings.data.crateLoot))persist();
            previous.clear();
            previous.putAll(current);
            return;
        }
    }
    public static List<Row> rows(){
        if(cached==null)cached=List.copyOf(ModuleSettings.data.crateLoot.values());
        return cached;
    }
    static void clear(){ModuleSettings.data.crateLoot.clear();persist();}
    private static void persist(){
        cached=null;
        kiru.swing.web.WebHud.invalidate();
        ModuleSettings.save();
    }
}
