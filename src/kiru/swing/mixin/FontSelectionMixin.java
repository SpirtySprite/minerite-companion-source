package kiru.swing.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.font.GlyphProvider;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.IntConsumer;
import it.unimi.dsi.fastutil.ints.IntList;
import it.unimi.dsi.fastutil.ints.IntSet;
import java.util.List;
import java.util.Set;
import kiru.swing.appearance.BitmapGlyphIndex;
import kiru.swing.appearance.PreparedFont;
import net.minecraft.client.gui.font.FontOption;
import net.minecraft.client.gui.font.FontSet;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value=FontSet.class,remap=false)
public abstract class FontSelectionMixin {
    @Shadow @Final private Int2ObjectMap<IntList> glyphsByWidth;

    @Inject(method="selectProviders",at=@At("HEAD"),cancellable=true)
    private void vector$usePrepared(List<GlyphProvider.Conditional> providers, Set<FontOption> options,
                                    CallbackInfoReturnable<List<GlyphProvider>> cir) {
        kiru.swing.hud.ChatFeedRenderer.invalidateWidths();
        var prepared = PreparedFont.take(providers, options);
        if (prepared == null) return;
        glyphsByWidth.putAll(prepared.widths());
        cir.setReturnValue(prepared.active());
    }

    // Option changes and nonstandard providers can still use the sparse bitmap index on the client thread.
    @WrapOperation(method="selectProviders",require=0,
        at=@At(value="INVOKE",target="Lit/unimi/dsi/fastutil/ints/IntSet;forEach(Lit/unimi/dsi/fastutil/ints/IntConsumer;)V"))
    private void vector$selectGlyphs(IntSet codes, IntConsumer originalProbe, Operation<Void> original,
                                    @Local(ordinal=1) List<GlyphProvider> filtered,
                                    @Local(ordinal=1) Set<GlyphProvider> used) {
        if (BitmapGlyphIndex.useful(filtered)) PreparedFont.select(filtered, codes, used, glyphsByWidth);
        else original.call(codes, originalProbe);
    }
}
