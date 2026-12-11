package kiru.swing.menus;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

final class AuctionInspection {
    final ItemStack stack;
    final AuctionRules.Terms terms;
    final List<Component> tooltip;
    boolean expanded;

    AuctionInspection(ItemStack source,AuctionRules.Terms terms){
        this.stack=source.copy();
        this.terms=terms;
        this.tooltip=Screen.getTooltipFromItem(Minecraft.getInstance(),stack);
        expanded=tooltip.stream().skip(1).map(Component::getString).filter(line->!line.isBlank()).anyMatch(line->{
            var field=AuctionRules.terms(List.of(line));
            if(!field.price().isEmpty())return !field.price().equals(terms.price());
            if(!field.seller().isEmpty())return !field.seller().equals(terms.seller());
            if(!field.remaining().isEmpty())return !field.remaining().equals(terms.remaining());
            return true;
        });
    }
}
