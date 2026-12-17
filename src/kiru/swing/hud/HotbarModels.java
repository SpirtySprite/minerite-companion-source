package kiru.swing.hud;

import java.util.Arrays;
import java.util.Objects;
import kiru.swing.mixin.CuboidTintsAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.state.gui.GuiItemRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;

/** Reuse the static, untinted GUI mesh between frames of the same player tick.
 * Stack counts, pop motion, cooldowns and durability still use the live HUD code. */
public final class HotbarModels {
    private record Entry(ItemStack snapshot, GuiItemRenderState draw) {}
    private static final Entry[] slots = new Entry[10];
    private static int tick;
    private static boolean eligible;

    static void begin(int playerTick, boolean newPlayer, boolean overlay) {
        eligible = !overlay;
        if (newPlayer || tick != playerTick || overlay) Arrays.fill(slots, null);
        tick = playerTick;
    }

    public static boolean reuse(GuiGraphicsExtractor graphics, ItemStack stack, int x, int y, int seed) {
        if (!eligible || seed < 1 || seed > slots.length) return false;
        var cached = slots[seed-1];
        if (cached == null || !ItemStack.matches(stack, cached.snapshot())) return false;
        var draw = cached.draw();
        if (x != draw.x() || y != draw.y() || !draw.pose().equals(graphics.pose(), 0f)
                || !Objects.equals(draw.scissorArea(), graphics.scissorStack.peek())) return false;
        graphics.guiRenderState.addItem(draw);
        return true;
    }

    public static void remember(GuiItemRenderState draw, ItemStack stack, int seed) {
        if (!eligible || seed < 1 || seed > slots.length) return;
        slots[seed-1] = null;
        var state = draw.itemStackRenderState();
        if (state.isEmpty() || state.isAnimated() || state.isOversizedInGui() || stack.hasFoil()) return;
        var id = stack.get(DataComponents.ITEM_MODEL);
        if (id == null || !id.getNamespace().equals("minecraft")) return;
        var model = Minecraft.getInstance().getModelManager().getItemModel(id);
        if (model.getClass() != CuboidItemModelWrapper.class || !((CuboidTintsAccessor) model).vector$tints().isEmpty()) return;
        slots[seed-1] = new Entry(stack.copy(), draw);
    }

    private HotbarModels() {}
}
