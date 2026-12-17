package kiru.swing.modules.mining;

import java.util.List;

public final class MiningAim {
    private net.minecraft.world.item.component.ItemLore cachedLore;
    private MiningFootprint cachedFootprint=new MiningFootprint(1,1,1);
    public MiningFootprint footprint(net.minecraft.world.item.ItemStack tool){
        var lore=tool.get(net.minecraft.core.component.DataComponents.LORE);
        if(lore!=cachedLore){cachedLore=lore;cachedFootprint=MiningFootprint.fromLore(lore==null?List.of():lore.lines().stream().map(line->line.getString()).toList());}
        return cachedFootprint;
    }
    public static float wrap(float angle){return (float)(angle-360*Math.floor((angle+180)/360));}
}
