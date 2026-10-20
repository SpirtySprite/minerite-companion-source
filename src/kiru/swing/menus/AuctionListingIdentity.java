package kiru.swing.menus;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;


public final class AuctionListingIdentity {
    public static final int MISSING=-1,AMBIGUOUS=-2;

    public static int locate(ItemStack expected,java.util.List<ItemStack> live,int preferred){
        if(preferred>=0&&preferred<live.size()&&matches(expected,live.get(preferred)))return preferred;
        int found=MISSING;
        for(int i=0;i<live.size();i++)if(matches(expected,live.get(i))){if(found!=MISSING)return AMBIGUOUS;found=i;}
        return found;
    }
    public static boolean matches(ItemStack expected,ItemStack live){
        if(expected.isEmpty()||live.isEmpty()||expected.getCount()!=live.getCount())return false;
        if(ItemStack.isSameItemSameComponents(expected,live))return true;
        return ItemStack.isSameItemSameComponents(stable(expected),stable(live));
    }
    private static ItemStack stable(ItemStack source){
        var lore=source.get(DataComponents.LORE);
        boolean countdown=lore!=null&&lore.lines().stream().anyMatch(line->AuctionRules.expiry(line.getString()));
        var data=source.get(DataComponents.CUSTOM_DATA);
        var tag=data==null?null:data.copyTag();
        boolean gui=tag!=null&&tag.getString("mf-gui").filter(AuctionListingIdentity::uuid).isPresent();
        if(!countdown&&!gui)return source;
        var copy=source.copy();
        if(countdown){
            var lines=lore.lines().stream().filter(line->!AuctionRules.expiry(line.getString())).toList();
            if(lines.isEmpty())copy.remove(DataComponents.LORE);
            else copy.set(DataComponents.LORE,new ItemLore(lines));
        }
        if(gui){
            tag.remove("mf-gui");
            if(tag.isEmpty())copy.remove(DataComponents.CUSTOM_DATA);
            else copy.set(DataComponents.CUSTOM_DATA,net.minecraft.world.item.component.CustomData.of(tag));
        }
        return copy;
    }
    private static boolean uuid(String value){
        try{return java.util.UUID.fromString(value).toString().equalsIgnoreCase(value);}catch(IllegalArgumentException ignored){return false;}
    }
}
