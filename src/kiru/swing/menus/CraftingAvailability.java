package kiru.swing.menus;

import java.util.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;

public final class CraftingAvailability {
    public static boolean canFill(List<List<ItemStack>> ingredients,List<ItemStack> inventory){
        if(ingredients.isEmpty()||ingredients.size()>9)return false;
        int source=inventory.size()+ingredients.size(),sink=source+1,n=sink+1,total=0;
        int[][] capacity=new int[n][n];
        for(int i=0;i<inventory.size();i++){
            var stack=inventory.get(i);if(stack.isEmpty())continue;
            capacity[source][i]=stack.getCount();
            for(int j=0;j<ingredients.size();j++)if(ingredients.get(j).stream().anyMatch(expected->matches(expected,stack)))capacity[i][inventory.size()+j]=stack.getCount();
        }
        for(int j=0;j<ingredients.size();j++){
            int count=ingredients.get(j).stream().filter(s->!s.isEmpty()).mapToInt(ItemStack::getCount).max().orElse(0);
            if(count==0)return false;capacity[inventory.size()+j][sink]=count;total+=count;
        }
        int flow=0;
        while(flow<total){
            int[] parent=new int[n];Arrays.fill(parent,-1);parent[source]=source;
            var queue=new ArrayDeque<Integer>();queue.add(source);
            while(!queue.isEmpty()&&parent[sink]<0){int at=queue.remove();for(int next=0;next<n;next++)if(parent[next]<0&&capacity[at][next]>0){parent[next]=at;queue.add(next);}}
            if(parent[sink]<0)return false;
            int amount=total-flow;for(int at=sink;at!=source;at=parent[at])amount=Math.min(amount,capacity[parent[at]][at]);
            for(int at=sink;at!=source;at=parent[at]){capacity[parent[at]][at]-=amount;capacity[at][parent[at]]+=amount;}flow+=amount;
        }
        return true;
    }
    private static String nexo(ItemStack stack){
        var data=stack.get(DataComponents.CUSTOM_DATA);
        return data==null?"":data.copyTag().getCompound("PublicBukkitValues").flatMap(values->values.getString("nexo:id")).orElse("");
    }
    private static boolean customModel(ItemStack stack){
        var model=stack.get(DataComponents.ITEM_MODEL);
        return model!=null&&!model.equals(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()))||stack.has(DataComponents.CUSTOM_MODEL_DATA);
    }
    static boolean matches(ItemStack expected,ItemStack actual){
        if(expected.isEmpty()||actual.isEmpty()||!ItemStack.isSameItem(expected,actual))return false;
        String id=nexo(expected),other=nexo(actual);
        if(!id.isEmpty()||!other.isEmpty())return !id.isEmpty()&&id.equals(other)&&Objects.equals(expected.get(DataComponents.ITEM_MODEL),actual.get(DataComponents.ITEM_MODEL))&&Objects.equals(expected.get(DataComponents.CUSTOM_MODEL_DATA),actual.get(DataComponents.CUSTOM_MODEL_DATA));
        if(customModel(expected)||customModel(actual)||expected.has(DataComponents.CUSTOM_DATA)||actual.has(DataComponents.CUSTOM_DATA)||expected.has(DataComponents.CUSTOM_NAME))return ItemStack.isSameItemSameComponents(expected,actual);
        return true;
    }
}
