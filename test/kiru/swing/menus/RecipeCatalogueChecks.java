package kiru.swing.menus;
import net.minecraft.world.item.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
public final class RecipeCatalogueChecks {
    public static void main(String[] args){
        net.minecraft.SharedConstants.tryDetectVersion();net.minecraft.server.Bootstrap.bootStrap();


        for(var item:java.util.List.of(Items.NETHERITE_INGOT,Items.PAPER,Items.SHULKER_BOX)){
            String id=net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).toString();
            item.builtInRegistryHolder().bindComponents(net.minecraft.core.component.DataComponentMap.builder().set(DataComponents.MAX_STACK_SIZE,64).set(DataComponents.ITEM_MODEL,Identifier.parse(id)).build());
        }
        var ingot=new ItemStack(Items.NETHERITE_INGOT);var recipeOutput=new ItemStack(Items.NETHERITE_INGOT,4);
        require(RecipeItemIdentity.of(ingot).equals(RecipeItemIdentity.of(recipeOutput)),"One ingot and four-ingot recipe output duplicated catalogue entries");
        var server=new ItemStack(Items.PAPER);server.set(DataComponents.ITEM_MODEL,Identifier.parse("nexo:legendaire_ingot"));server.set(DataComponents.CUSTOM_NAME,Component.literal("Lingot \ua590"));
        var fallback=new ItemStack(Items.PAPER);fallback.set(DataComponents.ITEM_MODEL,Identifier.parse("nexo:legendaire_ingot"));
        require(RecipeItemIdentity.of(server).equals(RecipeItemIdentity.of(fallback)),"Server and calculator titles duplicated the same model");
        var other=fallback.copy();other.set(DataComponents.ITEM_MODEL,Identifier.parse("nexo:ultime_ingot"));
        var options=java.util.List.of(java.util.List.of(server.copyWithCount(2)),java.util.List.of(other.copyWithCount(2)));
        require(!CraftingAvailability.canFill(options,java.util.List.of(server.copyWithCount(64))),"One custom rarity filled another rarity ingredient");
        require(CraftingAvailability.canFill(options,java.util.List.of(server.copyWithCount(1),server.copyWithCount(1),other.copyWithCount(2))),"Split stacks did not satisfy exact custom ingredients");
        require(!CraftingAvailability.canFill(options,java.util.List.of(server.copyWithCount(2),other.copyWithCount(1))),"Display ingredient count ignored");
        var flexible=java.util.List.of(java.util.List.of(server,other),java.util.List.of(server));
        require(CraftingAvailability.canFill(flexible,java.util.List.of(server,other)),"Overlapping ingredient choices consumed the only valid stack");
        require(!CraftingAvailability.canFill(java.util.List.of(java.util.List.of(server),java.util.List.of(server)),java.util.List.of(server)),"Inventory stack counted twice");
        require(!RecipeItemIdentity.of(other).equals(RecipeItemIdentity.of(server)),"Different server rarities merged");
        var nameOnlyA=new ItemStack(Items.PAPER);nameOnlyA.set(DataComponents.CUSTOM_NAME,Component.literal("Antique"));
        var nameOnlyB=new ItemStack(Items.PAPER);nameOnlyB.set(DataComponents.CUSTOM_NAME,Component.literal("Primordial"));
        require(!CraftingAvailability.canFill(java.util.List.of(java.util.List.of(nameOnlyA)),java.util.List.of(nameOnlyB)),"Name-only custom ingredients merged");
        var identified=server.copy();net.minecraft.world.item.component.CustomData.update(DataComponents.CUSTOM_DATA,identified,tag->{var values=new net.minecraft.nbt.CompoundTag();values.putString("nexo:id","legendaire_ingot");tag.put("PublicBukkitValues",values);});
        var renamed=identified.copy();renamed.set(DataComponents.CUSTOM_NAME,Component.literal("Mon lingot"));
        require(CraftingAvailability.canFill(java.util.List.of(java.util.List.of(identified)),java.util.List.of(renamed)),"Stable Nexo ingredient rejected because of display name");
        net.minecraft.world.item.component.CustomData.update(DataComponents.CUSTOM_DATA,renamed,tag->{var values=new net.minecraft.nbt.CompoundTag();values.putString("nexo:id","other_ingot");tag.put("PublicBukkitValues",values);});
        require(!CraftingAvailability.canFill(java.util.List.of(java.util.List.of(identified)),java.util.List.of(renamed)),"Different Nexo ingredient ID accepted");
        require(!RecipeItemIdentity.of(nameOnlyA).equals(RecipeItemIdentity.of(nameOnlyB)),"Custom titles with no model collapsed");
        var unique=new java.util.LinkedHashMap<RecipeItemIdentity,ItemStack>();
        for(var stack:java.util.List.of(ingot,recipeOutput,server,fallback,other))unique.putIfAbsent(RecipeItemIdentity.of(stack),stack);
        require(unique.size()==3,"Combined registry/native/server catalogue contains duplicates");
        var button=new InventoryButtonSettings.Shortcut();
        var modelData=new net.minecraft.world.item.component.CustomModelData(java.util.List.of(42f),java.util.List.of(true),java.util.List.of("primordial"),java.util.List.of(0xAABBCC));
        server.set(DataComponents.CUSTOM_MODEL_DATA,modelData);InventoryButtons.capture(button,server);
        require(button.icon.equals("minecraft:paper")&&button.model.equals("nexo:legendaire_ingot"),"Shortcut lost server item model");
        var decoded=net.minecraft.world.item.component.CustomModelData.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE,com.google.gson.JsonParser.parseString(button.modelData)).getOrThrow();
        require(decoded.equals(modelData),"Shortcut custom model data did not round-trip");
        InventoryButtons.capture(button,ingot);require(button.modelData.isEmpty()&&button.model.equals("minecraft:netherite_ingot"),"Choosing vanilla icon retained previous server model data");
        System.out.println("INVENTORY_BUTTON_ICON_CHECKS_PASSED actual server model and all four custom-model-data channels");
        var slots=net.minecraft.core.NonNullList.withSize(27,ItemStack.EMPTY);slots.set(0,server.copyWithCount(17));slots.set(13,ingot.copyWithCount(32));slots.set(26,other.copyWithCount(4));
        var shulker=new ItemStack(Items.SHULKER_BOX);shulker.set(DataComponents.CONTAINER,net.minecraft.world.item.component.ItemContainerContents.fromItems(slots));
        require(kiru.swing.ui.ShulkerPreview.shulker(shulker)&&!kiru.swing.ui.ShulkerPreview.shulker(server)&&!kiru.swing.ui.ShulkerPreview.shulker(ItemStack.EMPTY),"Preview accepted a non-shulker");
        var preview=kiru.swing.ui.ShulkerPreview.contents(shulker);
        require(preview.size()==27&&preview.get(0).getCount()==17&&preview.get(13).getCount()==32&&preview.get(26).getCount()==4&&preview.get(1).isEmpty(),"Shulker preview compacted sparse slots or lost item counts");
        require(ItemStack.isSameItemSameComponents(preview.getFirst(),slots.getFirst()),"Shulker preview lost custom models, glyph titles or lore");
        preview.getFirst().setCount(1);require(kiru.swing.ui.ShulkerPreview.contents(shulker).getFirst().getCount()==17,"Read-only preview mutated real contents");
        shulker.set(DataComponents.CONTAINER,net.minecraft.world.item.component.ItemContainerContents.EMPTY);require(kiru.swing.ui.ShulkerPreview.contents(shulker).stream().allMatch(ItemStack::isEmpty),"Empty shulker displayed stale contents");
        System.out.println("SHULKER_CONTENT_CHECKS_PASSED actual native container templates, sparse slots, counts, custom item components and independent copies");
        System.out.println("RECIPE_CATALOGUE_CHECKS_PASSED real ingot counts, server glyph titles, model variants and stable deduplication");
    }
    private static void require(boolean condition,String message){if(!condition)throw new AssertionError(message);}
}
