package kiru.swing.appearance;

import com.mojang.blaze3d.font.GlyphProvider;
import com.mojang.blaze3d.font.UnbakedGlyph;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import java.util.List;
import net.minecraft.client.gui.font.providers.BitmapProvider;

/**
 * Minerite adds hundreds of single-icon providers before the Unicode fonts.
 * During the two font-loading passes, index the first bitmap for each codepoint.
 * Other providers can synthesize glyphs they don't advertise, so still probe
 * those providers in priority order, up to the first bitmap match.
 */
public final class BitmapGlyphIndex {
    private final GlyphProvider[] providers;
    private final int[] other;
    private int count;
    private final Int2IntOpenHashMap first = new Int2IntOpenHashMap();

    public static boolean useful(List<?> providers) { return providers.size() >= 32; }

    public BitmapGlyphIndex(List<GlyphProvider> ordered) {
        providers = ordered.toArray(GlyphProvider[]::new);
        other = new int[providers.length];
        first.defaultReturnValue(providers.length);
        for (int i = 0; i < providers.length; i++) {
            var provider = providers[i];
            if (provider.getClass() == BitmapProvider.class) {
                for (var it = provider.getSupportedGlyphs().iterator(); it.hasNext();) {
                    first.putIfAbsent(it.nextInt(), i);
                }
            } else other[count++] = i;
        }
    }

    @FunctionalInterface public interface Match {
        void accept(GlyphProvider provider, UnbakedGlyph glyph, int codepoint);
    }

    public void find(int codepoint, Match match) {
        int bitmap = first.get(codepoint);
        for (int i = 0; i < count && other[i] < bitmap; i++) {
            var provider = providers[other[i]];
            var glyph = provider.getGlyph(codepoint);
            if (glyph != null) {
                if (match != null) match.accept(provider, glyph, codepoint);
                return;
            }
        }
        if (bitmap < providers.length) {
            var provider = providers[bitmap];
            var glyph = provider.getGlyph(codepoint);
            if (match != null && glyph != null) match.accept(provider, glyph, codepoint);
        }
    }
}
