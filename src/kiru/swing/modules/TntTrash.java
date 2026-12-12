package kiru.swing.modules;

import java.util.ArrayDeque;
import java.util.Set;
import kiru.swing.menus.MenuRules;
import kiru.swing.menus.ServerMenus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;

/** A single /trash visit, limited to verified boxes present when restocking began. */
final class TntTrash {
    private static final Set<String> TITLES = Set.of("poubelle", "trash", "trash can", "corbeille", "disposal", "trash bin");
    private record Box(int index, ItemStack snapshot) {}
    private final ArrayDeque<Box> candidates = new ArrayDeque<>();
    private ChestMenu owned;
    private Box pending;
    private int waitTicks = 160;
    private int settleTicks;
    private int moved;
    boolean finished;

    static TntTrash openIfNeeded(Minecraft mc) {
        var visit = new TntTrash();
        var inventory = mc.player.getInventory();
        for (int i = 0; i < 36; i++) {
            var stack = inventory.getItem(i);
            if (TntSupplies.emptyTntBox(stack)) visit.candidates.add(new Box(i, stack.copy()));
        }
        if (visit.candidates.isEmpty()) return null;
        mc.player.connection.sendCommand("trash");
        return visit;
    }

    String tick(Minecraft mc) {
        if (--waitTicks <= 0) return "Poubelle non vérifiée · réapprovisionnement interrompu.";
        if (!(mc.player.containerMenu instanceof ChestMenu menu)
                || !(mc.gui.screen() instanceof AbstractContainerScreen<?> screen) || screen.getMenu() != menu)
            return owned == null ? "" : "Poubelle fermée · pose arrêtée.";
        if (!TITLES.contains(MenuRules.normalize(screen.getTitle().getString())) || (owned != null && menu != owned))
            return "Menu différent de la poubelle · pose arrêtée.";
        if (ServerMenus.contentRevision(menu.containerId) == 0 || ServerMenus.loading(menu.containerId)
                || !ServerMenus.settled(menu.containerId, System.nanoTime())) return "";
        if (!menu.getCarried().isEmpty()) return "Curseur occupé · vérifiez la poubelle.";
        owned = menu;
        var bin = menu.getContainer();
        int deposited = 0;
        for (int i = 0; i < bin.getContainerSize(); i++) {
            var stack = bin.getItem(i);
            if (stack.isEmpty()) continue;
            if (!TntSupplies.emptyTntBox(stack)) return "La poubelle contient un autre objet · vérifiez son contenu.";
            deposited += stack.getCount();
        }
        // Never close a bin which contained items before our visit.
        if (deposited > moved) return "Contenu de la poubelle inattendu · vérifiez son contenu.";
        var inventory = mc.player.getInventory();
        if (pending != null) {
            if (settleTicks-- > 0) return "";
            if (!inventory.getItem(pending.index()).isEmpty()) return "Transfert non confirmé · vérifiez la poubelle.";
            pending = null;
        }
        while (!candidates.isEmpty()) {
            var box = candidates.removeFirst();
            var index = menu.findSlot(inventory, box.index());
            if (index.isEmpty()) continue;
            var slot = menu.getSlot(index.getAsInt());
            var stack = slot.getItem();
            if (slot.container != inventory || !slot.mayPickup(mc.player)
                    || !ItemStack.matches(stack, box.snapshot()) || !TntSupplies.emptyTntBox(stack)) continue;
            boolean space = false;
            for (int i = 0; i < bin.getContainerSize(); i++) {
                var target = menu.getSlot(i);
                if (target.container == bin && !target.hasItem() && target.mayPlace(stack)) { space = true; break; }
            }
            if (!space) {
                if (moved == 0) return "Aucune place dans la poubelle.";
                break; // The following restock tick can open another empty bin.
            }
            moved += stack.getCount();
            pending = box;
            settleTicks = 4;
            waitTicks = 160;
            mc.gameMode.handleContainerInput(menu.containerId, slot.index, 0, ContainerInput.QUICK_MOVE, mc.player);
            return "";
        }
        mc.player.closeContainer();
        finished = true;
        return "";
    }
}
