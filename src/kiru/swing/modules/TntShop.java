package kiru.swing.modules;

import java.util.ArrayList;
import kiru.swing.menus.MenuRules;
import kiru.swing.menus.PurchaseRules;
import kiru.swing.menus.ServerMenus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;

final class TntShop {
    private enum Step { CATALOGUE, CONFIRMATION, DELIVERY }
    final TntSupplies.Product requested;
    private Step step = Step.CATALOGUE;
    private int remaining = 160;
    private ChestMenu owned;
    private final String label;

    TntShop(Minecraft mc, TntSupplies.Product requested) {
        this.requested = requested;
        label = requested == TntSupplies.Product.PLACER ? "Poseur primordial" : "Shulker de TNT";
        mc.player.connection.sendCommand("shop");
    }

    String status() { return "Boutique · " + label; }

    void closeOwned(Minecraft mc) {
        if (owned != null && mc.player != null && mc.player.containerMenu == owned) mc.player.closeContainer();
    }

    // Return an error only when this transaction cannot safely proceed.
    String tick(Minecraft mc) {
        if (--remaining <= 0) return status() + " · achat non vérifié, vérifiez votre inventaire et votre solde.";
        if (step == Step.DELIVERY) return "";
        if (!(mc.player.containerMenu instanceof ChestMenu menu)
                || !(mc.gui.screen() instanceof AbstractContainerScreen<?> screen) || screen.getMenu() != menu
                || ServerMenus.loading(menu.containerId) || !ServerMenus.settled(menu.containerId, System.nanoTime())) return "";
        if (!menu.getCarried().isEmpty()) return ""; // The client predicts a pickup until the server updates the screen.
        String title = screen.getTitle().getString();
        var kind = MenuRules.title(title);
        if (kind == null) kind = ServerMenus.identify(title, menu);
        int size = menu.getRowCount() * 9;
        if (step == Step.CATALOGUE) {
            if (kind != MenuRules.Kind.SHOP) return "";
            int product = -1;
            for (int i = 0; i < size; i++) {
                var stack = menu.getSlot(i).getItem();
                if (stack.isEmpty() || !TntSupplies.matches(requested, stack)) continue;
                if (product >= 0) return "Boutique · plusieurs articles correspondent, achat interrompu.";
                product = i;
            }
            if (product < 0) return "";
            owned = menu;
            mc.gameMode.handleContainerInput(menu.containerId, product, 0, ContainerInput.PICKUP, mc.player);
            step = Step.CONFIRMATION;
            remaining = 160;
            return "";
        }
        var cells = new ArrayList<PurchaseRules.Cell>();
        for (int i = 0; i < size; i++) {
            var stack = menu.getSlot(i).getItem();
            if (!stack.isEmpty()) cells.add(new PurchaseRules.Cell(i, BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(),
                    stack.getHoverName().getString(), TntSupplies.lore(stack)));
        }
        var buttons = PurchaseRules.controls(cells, size);
        if (kind != null && !kind.transaction() && kind != MenuRules.Kind.SHOP) return "";
        if (buttons.product() == null || buttons.confirm() == null || buttons.cancel() == null) return "";
        var product = menu.getSlot(buttons.product().slot()).getItem();
        if (!TntSupplies.matches(requested, product)) return status() + " · article du récapitulatif différent.";
        String amount = PurchaseRules.quantityText(buttons.product());
        if (amount.isEmpty()) amount = PurchaseRules.quantityText(buttons.confirm());
        if (!(amount.isEmpty() ? product.getCount() == 1 : amount.equals("1"))) return status() + " · quantité différente de 1.";
        if (requested == TntSupplies.Product.PLACER) {
            var prices = PurchaseRules.prices(buttons.product(), buttons.confirm());
            String price = !prices.total().isEmpty() ? prices.total() : !prices.quoted().isEmpty() ? prices.quoted() : prices.unit();
            if (!price.strip().matches("(?:900000|900[ ,.\u00a0\u202f]000)\\s*\\$")) return "Boutique · prix attendu du poseur : 900 000 $.";
        }
        owned = menu;
        step = Step.DELIVERY;
        remaining = 160;
        mc.gameMode.handleContainerInput(menu.containerId, buttons.confirm().slot(), 0, ContainerInput.PICKUP, mc.player);
        return "";
    }
}
