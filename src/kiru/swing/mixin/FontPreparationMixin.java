package kiru.swing.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.font.GlyphProvider;
import it.unimi.dsi.fastutil.ints.IntConsumer;
import it.unimi.dsi.fastutil.ints.IntSet;
import java.util.List;
import java.util.Set;
import kiru.swing.appearance.BitmapGlyphIndex;
import kiru.swing.appearance.PreparedFont;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.font.FontManager;
import net.minecraft.client.gui.font.FontOption;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value=FontManager.class,remap=false)
public abstract class FontPreparationMixin {
    @Shadow private static Set<FontOption> getFontOptions(Options options) { throw new AssertionError(); }
    @Unique private volatile Set<FontOption> vector$fontOptions;

    @Inject(method="reload",at=@At("HEAD"))
    private void vector$captureOptions(CallbackInfoReturnable<?> cir) {
        PreparedFont.clear();
        vector$fontOptions = Set.copyOf(getFontOptions(Minecraft.getInstance().options));
    }

    @Inject(method="finalizeProviderLoading",at=@At("RETURN"))
    private void vector$prepareSelection(List<GlyphProvider.Conditional> providers, GlyphProvider.Conditional fallback, CallbackInfo ci) {
        PreparedFont.prepare(providers.reversed(), vector$fontOptions);
    }

    @Inject(method="apply",at=@At("RETURN"))
    private void vector$releaseSelections(CallbackInfo ci) {
        PreparedFont.clear();
    }

    @WrapOperation(method="finalizeProviderLoading",require=0,
        at=@At(value="INVOKE",target="Lit/unimi/dsi/fastutil/ints/IntSet;forEach(Lit/unimi/dsi/fastutil/ints/IntConsumer;)V"))
    private void vector$warmGlyphs(IntSet codes, IntConsumer originalProbe, Operation<Void> original,
                                   @Local(argsOnly=true) List<GlyphProvider.Conditional> providers) {
        if (!BitmapGlyphIndex.useful(providers)) {
            original.call(codes, originalProbe);
            return;
        }
        // During preparation Minecraft has not yet reversed the provider list.
        var index = new BitmapGlyphIndex(providers.reversed().stream().map(GlyphProvider.Conditional::provider).toList());
        original.call(codes, (IntConsumer) code -> { if (code != 32) index.find(code, null); });
    }
}
