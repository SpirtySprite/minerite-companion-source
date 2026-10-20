package kiru.swing.menus;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.DataComponentPatch;
 
public record RecipeItemIdentity(String item,String model,DataComponentPatch components) {
    public static RecipeItemIdentity of(ItemStack stack){
        if(stack==null||stack.isEmpty())throw new IllegalArgumentException("Empty catalogue item");
        String item=BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        var model=stack.get(DataComponents.ITEM_MODEL);boolean custom=model!=null&&!model.toString().equals(item);
        return new RecipeItemIdentity(item,custom?model.toString():"",custom?DataComponentPatch.EMPTY:stack.getComponentsPatch());
    }
}
