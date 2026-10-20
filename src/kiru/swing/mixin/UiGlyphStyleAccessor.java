package kiru.swing.mixin;

import net.minecraft.network.chat.Style;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets="net.minecraft.client.gui.font.glyphs.BakedSheetGlyph$GlyphInstance",remap=false)
public interface UiGlyphStyleAccessor {
    @Accessor("style") Style companion$style();
}
