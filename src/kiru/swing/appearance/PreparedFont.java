package kiru.swing.appearance;

import com.mojang.blaze3d.font.GlyphProvider;
import com.mojang.blaze3d.font.SpaceProvider;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntConsumer;
import it.unimi.dsi.fastutil.ints.IntList;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.gui.font.AllMissingGlyphProvider;
import net.minecraft.client.gui.font.FontOption;
import net.minecraft.client.gui.font.glyphs.SpecialGlyphs;
import net.minecraft.client.gui.font.providers.BitmapProvider;
import net.minecraft.client.gui.font.providers.UnihexProvider;
import net.minecraft.util.Mth;

/** One-shot handoff from FontManager's background preparation to FontSet.reload. */
public record PreparedFont(Set<FontOption> options, List<GlyphProvider> active, Int2ObjectMap<IntList> widths) {
    private static final ConcurrentHashMap<List<GlyphProvider.Conditional>, PreparedFont> pending = new ConcurrentHashMap<>();

    public static void clear() { pending.clear(); }

    public static PreparedFont take(List<GlyphProvider.Conditional> providers, Set<FontOption> options) {
        var font = pending.remove(providers);
        return font != null && font.options.equals(options) ? font : null;
    }

    public static void prepare(List<GlyphProvider.Conditional> providers, Set<FontOption> options) {
        if (options == null) return;
        var filtered = new ArrayList<GlyphProvider>();
        boolean unicode = false;
        for (var entry : providers) {
            if (!entry.filter().apply(options)) continue;
            var type = entry.provider().getClass();
            // Only index immutable vanilla maps. Custom, native and dynamic providers keep normal selection.
            if (type == UnihexProvider.class) unicode = true;
            else if (type != BitmapProvider.class && type != SpaceProvider.class && type != AllMissingGlyphProvider.class) return;
            filtered.add(entry.provider());
        }
        if (!unicode && !BitmapGlyphIndex.useful(filtered)) return;
        var codes = new IntOpenHashSet();
        for (var provider : filtered) codes.addAll(provider.getSupportedGlyphs());
        var used = new HashSet<GlyphProvider>();
        var widths = new Int2ObjectOpenHashMap<IntList>();
        select(filtered, codes, used, widths);
        pending.put(List.copyOf(providers), new PreparedFont(options, filtered.stream().filter(used::contains).toList(), widths));
    }

    public static void select(List<GlyphProvider> filtered, it.unimi.dsi.fastutil.ints.IntSet codes,
                              Set<GlyphProvider> used, Int2ObjectMap<IntList> widths) {
        var index = new BitmapGlyphIndex(filtered);
        BitmapGlyphIndex.Match record = (provider, glyph, code) -> {
            used.add(provider);
            var info = glyph.info();
            if (info != SpecialGlyphs.MISSING) {
                int width = Mth.ceil(info.getAdvance(false));
                widths.computeIfAbsent(width, unused -> new IntArrayList()).add(code);
            }
        };
        codes.forEach((IntConsumer) code -> index.find(code, record));
    }
}
