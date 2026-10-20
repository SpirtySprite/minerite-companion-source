package kiru.swing.menus;

import java.util.List;
import net.minecraft.core.component.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemLore;

public final class AuctionListingChecks {
    public static void main(String[] args){
        net.minecraft.SharedConstants.tryDetectVersion();net.minecraft.server.Bootstrap.bootStrap();
        Items.PAPER.builtInRegistryHolder().bindComponents(DataComponentMap.builder().set(DataComponents.MAX_STACK_SIZE,64).build());
        var cached=listing("499,000","Gzaleks","1j 18h 15m 59s");
        var live=listing("499,000","Gzaleks","1j 18h 15m 57s");
        require(!ItemStack.isSameItemSameComponents(cached,live),"Fixture must reproduce the ticking server lore");
        require(AuctionListingIdentity.matches(cached,live),"Countdown rejected the same cached listing");
        var cachedGui=cached.copy();var liveGui=live.copy();
        net.minecraft.world.item.component.CustomData.update(DataComponents.CUSTOM_DATA,cachedGui,tag->{tag.putString("mf-gui","c4d34c0b-8ad7-4b0a-a67f-136dbce9fc97");var values=new net.minecraft.nbt.CompoundTag();values.putString("nexo:id","primordial_ingot");tag.put("PublicBukkitValues",values);});
        net.minecraft.world.item.component.CustomData.update(DataComponents.CUSTOM_DATA,liveGui,tag->{tag.putString("mf-gui","10d5392a-e628-43a6-a6d0-da1ed8d40cc8");var values=new net.minecraft.nbt.CompoundTag();values.putString("nexo:id","primordial_ingot");tag.put("PublicBukkitValues",values);});
        require(AuctionListingIdentity.matches(cachedGui,liveGui),"Live Minerite GUI instance UUID rejected the same listing");
        var otherCustom=liveGui.copy();net.minecraft.world.item.component.CustomData.update(DataComponents.CUSTOM_DATA,otherCustom,tag->{var values=new net.minecraft.nbt.CompoundTag();values.putString("nexo:id","other_ingot");tag.put("PublicBukkitValues",values);});
        require(!AuctionListingIdentity.matches(cachedGui,otherCustom),"Changed custom item ID accepted");
        otherCustom=liveGui.copy();net.minecraft.world.item.component.CustomData.update(DataComponents.CUSTOM_DATA,otherCustom,tag->tag.putString("listing-id","different-listing"));
        require(!AuctionListingIdentity.matches(cachedGui,otherCustom),"Other listing metadata ignored");
        var noLoreCached=cachedGui.copy();var noLoreLive=liveGui.copy();noLoreCached.remove(DataComponents.LORE);noLoreLive.remove(DataComponents.LORE);
        require(AuctionListingIdentity.matches(noLoreCached,noLoreLive),"GUI marker normalization depends on countdown lore");
        net.minecraft.world.item.component.CustomData.update(DataComponents.CUSTOM_DATA,noLoreLive,tag->tag.putString("mf-gui","not-a-gui-uuid"));
        require(!AuctionListingIdentity.matches(noLoreCached,noLoreLive),"Unexpected custom metadata stripped as a GUI UUID");
        require(cachedGui.get(DataComponents.CUSTOM_DATA).copyTag().getString("mf-gui").orElseThrow().equals("c4d34c0b-8ad7-4b0a-a67f-136dbce9fc97"),"Comparison mutated cached custom data");
        var reordered=java.util.Arrays.asList(ItemStack.EMPTY,listing("599,000","Gzaleks","1j 18h 15m 57s"),live);
        require(AuctionListingIdentity.locate(cached,reordered,1)==2,"Moved listing was rejected or old slot clicked");
        require(AuctionListingIdentity.locate(cached,List.of(live,live.copy()),1)==1,"Unchanged valid source slot was lost");
        require(AuctionListingIdentity.locate(cached,List.of(live,live.copy(),ItemStack.EMPTY),2)==AuctionListingIdentity.AMBIGUOUS,"Ambiguous moved listings selected arbitrarily");
        require(AuctionListingIdentity.locate(cached,List.of(listing("599,000","Gzaleks","1j 18h 15m 57s")),0)==AuctionListingIdentity.MISSING,"Changed price accepted during relocated lookup");
        var pages=new AuctionPages<ItemStack>();pages.accept(1,3,List.of(),0);
        require(pages.direction(3,200_000_000L)==1,"Source page navigation did not start");
        pages.requested(1,200_000_000L);
        pages.accept(1,3,List.of(),220_000_000L);
        require(pages.waiting()&&!pages.stopped()&&pages.current()==1,"Old-page slot correction cancelled navigation");
        pages.accept(2,3,List.of(),250_000_000L);
        require(pages.direction(3,450_000_000L)==1,"Source page navigation did not continue");
        pages.requested(1,450_000_000L);pages.accept(3,3,List.of(live),500_000_000L);
        require(pages.current()==3&&!pages.waiting()&&AuctionListingIdentity.matches(cached,pages.entries().getFirst()),"Cross-page selection rejected refreshed countdown");
        require(!AuctionListingIdentity.matches(cached,listing("599,000","Gzaleks","1j 18h 15m 57s")),"Changed price accepted");
        require(!AuctionListingIdentity.matches(cached,listing("499,000","Other","1j 18h 15m 57s")),"Changed seller accepted");
        var changed=live.copy();changed.setCount(32);require(!AuctionListingIdentity.matches(cached,changed),"Changed quantity accepted");
        changed=live.copy();changed.set(DataComponents.ITEM_MODEL,Identifier.parse("nexo:ultime_fragment"));require(!AuctionListingIdentity.matches(cached,changed),"Changed model/rarity accepted");
        changed=live.copy();changed.set(DataComponents.CUSTOM_NAME,Component.literal("Other fragment"));require(!AuctionListingIdentity.matches(cached,changed),"Changed name accepted");
        require(!AuctionListingIdentity.matches(cached,ItemStack.EMPTY),"Sold listing accepted");
        var unexpected=new AuctionPages<String>();require(unexpected.accept(1,4,List.of("first"),0),"Initial page rejected");unexpected.requested(1,1);
        require(!unexpected.accept(1,4,List.of("old correction"),2)&&unexpected.waiting(),"Old page accepted as a fresh response");
        require(!unexpected.accept(4,4,List.of("wrong page"),3)&&unexpected.stopped()&&unexpected.entries().equals(List.of("first")),"Unexpected page eligible for pending purchase validation");
        var glyphs=java.util.Map.of("\ua595","primordial");String searchable=AuctionRules.searchText("Éclat de Netherite \ua595",glyphs);
        for(String query:List.of("ECLAT primordial","netherite","  primordial   eclat  ","antique","other"))require(AuctionRules.matchesSearch(searchable,AuctionRules.searchTokens(query))==AuctionRules.matches("Éclat de Netherite \ua595",query,glyphs),"Indexed search changed glyph or accent matching");
        require(cached.get(DataComponents.LORE).lines().getLast().getString().endsWith("59s")&&live.get(DataComponents.LORE).lines().getLast().getString().endsWith("57s"),"Comparison mutated server stacks");
        System.out.println("AUCTION_LISTING_CHECKS_PASSED reordered slots, old-page corrections, ambiguous matches, countdown, price/seller/quantity/model/name validation and unchanged native stacks");
    }
    private static ItemStack listing(String price,String seller,String remaining){
        var stack=new ItemStack(Items.PAPER,64);
        stack.set(DataComponents.ITEM_MODEL,Identifier.parse("nexo:legendaire_fragment"));
        stack.set(DataComponents.CUSTOM_NAME,Component.literal("Fragment de Netherite \ua590"));
        stack.set(DataComponents.LORE,new ItemLore(List.of(Component.literal("\u00bb Prix : "+price),Component.literal("\u00bb Vendeur : "+seller),Component.literal("\u00bb Expire dans : "+remaining))));
        return stack;
    }
    private static void require(boolean condition,String message){if(!condition)throw new AssertionError(message);}
}
