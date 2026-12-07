package kiru.swing.mixin;

import kiru.swing.ui.RpgSurfaces;
import kiru.swing.ui.UiOptions;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTextTooltip;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value=ClientTextTooltip.class,remap=false)
public abstract class TooltipTypographyMixin {
    @ModifyVariable(method="<init>",at=@At("HEAD"),argsOnly=true)
    private static FormattedCharSequence companion$typography(FormattedCharSequence text){
        return UiOptions.current.styledTooltips?RpgSurfaces.typography(text):text;
    }
}
