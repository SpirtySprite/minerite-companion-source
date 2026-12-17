package kiru.swing.modules;

import java.util.List;
import java.util.regex.Pattern;
import kiru.swing.menus.MenuRules;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;

final class TntSupplies {
    enum Product { PLACER, SHULKER }
    private static final Pattern WEAR = Pattern.compile("durabilit[ey]\\s*:\\s*([\\d ,.\\u00a0\\u202f]+)\\s*/\\s*([\\d ,.\\u00a0\\u202f]+)");

    static List<String> lore(ItemStack stack) {
        return stack.getOrDefault(DataComponents.LORE, ItemLore.EMPTY).lines().stream().map(Component::getString).toList();
    }

    static int durability(String text) {
        var match = WEAR.matcher(MenuRules.normalize(text));
        if (!match.find()) return -1;
        try { return Integer.parseInt(match.group(1).replaceAll("\\D", "")); }
        catch (NumberFormatException ignored) { return -1; }
    }

    static boolean placer(ItemStack stack) {
        if (stack.isEmpty()) return false;
        String name = MenuRules.normalize(stack.getHoverName().getString());
        if (!name.contains("poseur de tnt")) return false;
        String description = String.join(" ", lore(stack));
        var model = stack.get(DataComponents.ITEM_MODEL);
        if (primordial(name + " " + description + " " + model)) return true;
        // The server also identifies this tier by its unique capacity and three-wide cut.
        String details = MenuRules.normalize(description).replaceAll("[ ,.\u00a0\u202f]", "");
        return details.contains("/17280") && details.contains("lignede3tnt");
    }

    private static boolean primordial(String text) {
        if (MenuRules.normalize(text).contains("primordial")) return true;
        return RarityOutlines.glyphNames().entrySet().stream()
            .anyMatch(entry -> entry.getValue().equals("primordial") && text.contains(entry.getKey()));
    }

    static boolean usable(ItemStack stack) {
        return placer(stack) && durability(String.join(" ", lore(stack))) != 0
            && (!stack.isDamageableItem() || stack.getDamageValue() < stack.getMaxDamage());
    }

    static boolean shulker(ItemStack stack) {
        String name = MenuRules.normalize(stack.getHoverName().getString());
        return name.matches("shulker (?:de |box (?:of )?)?tnt(?:\\s.*)?")
            || (BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().endsWith("shulker_box") && contents(stack) > 0);
    }

    // Disposal uses stricter evidence than shop product recognition.
    static boolean emptyTntBox(ItemStack stack) {
        if (!kiru.swing.ui.ShulkerPreview.shulker(stack)) return false;
        String name = net.minecraft.ChatFormatting.stripFormatting(stack.getHoverName().getString());
        if (!"Shulker de TNT".equals(name)) return false;
        if (stack.has(DataComponents.CONTAINER_LOOT) || stack.has(DataComponents.BLOCK_ENTITY_DATA)
                || stack.has(DataComponents.CUSTOM_DATA) || stack.has(DataComponents.BUNDLE_CONTENTS)) return false;
        var box = stack.get(DataComponents.CONTAINER);
        return box != null && !box.nonEmptyItems().iterator().hasNext()
            && lore(stack).stream().map(MenuRules::normalize).allMatch(s -> s.isBlank() || s.equals("vide") || s.equals("empty"));
    }

    private static int contents(ItemStack stack) {
        var box = stack.get(DataComponents.CONTAINER);
        if (box == null) return 0;
        int count = 0;
        for (var entry : box.nonEmptyItems()) if (entry.item().value() == Items.TNT) count += entry.count();
        return count;
    }

    static int ammunition(ItemStack stack) {
        if (stack.isEmpty()) return 0;
        if (stack.is(Items.TNT) && (!stack.has(DataComponents.CUSTOM_NAME) || MenuRules.normalize(stack.getHoverName().getString()).equals("tnt"))) return stack.getCount();
        if (stack.has(DataComponents.CONTAINER)) return contents(stack);
        // Some server products encode a filled shulker by name instead of exposing its contents.
        return shulker(stack) && !MenuRules.normalize(String.join(" ", lore(stack))).contains("vide") ? 3 : 0;
    }

    static boolean matches(Product product, ItemStack stack) {
        return product == Product.PLACER ? usable(stack) : shulker(stack);
    }
    private TntSupplies() {}
}
