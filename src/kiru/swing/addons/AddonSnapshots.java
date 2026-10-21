package kiru.swing.addons;

import com.google.gson.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

public final class AddonSnapshots {
    private static final java.util.Map<String, JsonElement> cache = new java.util.HashMap<>();
    public static void clear() { cache.clear(); }
    public static JsonElement read(String kind) {
        return cache.computeIfAbsent(kind, AddonSnapshots::collect);
    }
    private static JsonElement collect(String kind) {
        var mc = Minecraft.getInstance(); var p = mc.player;
        var result = new JsonObject(); result.addProperty("available", p != null);
        if (p == null) return result;
        switch (kind) {
            case "player" -> {
                result.addProperty("name", p.getName().getString()); result.addProperty("health", p.getHealth()); result.addProperty("max_health", p.getMaxHealth());
                result.addProperty("hunger", p.getFoodData().getFoodLevel()); result.addProperty("armour", p.getArmorValue()); result.addProperty("level", p.experienceLevel); result.addProperty("xp_progress", p.experienceProgress);
                result.addProperty("x", p.getX()); result.addProperty("y", p.getY()); result.addProperty("z", p.getZ()); result.addProperty("yaw", p.getYRot()); result.addProperty("pitch", p.getXRot()); result.addProperty("fps", mc.getFps());
                result.add("held_item", item(p.getMainHandItem()));
            }
            case "held" -> { result.add("held_item", item(p.getMainHandItem())); }
            case "target" -> {
                var hit=mc.hitResult;
                result.addProperty("type",hit==null?"miss":hit.getType().name().toLowerCase(java.util.Locale.ROOT));
                if(hit instanceof net.minecraft.world.phys.BlockHitResult block && mc.level!=null){var pos=block.getBlockPos();result.addProperty("x",pos.getX());result.addProperty("y",pos.getY());result.addProperty("z",pos.getZ());result.addProperty("id",BuiltInRegistries.BLOCK.getKey(mc.level.getBlockState(pos).getBlock()).toString());}
                if(hit instanceof net.minecraft.world.phys.EntityHitResult entity){result.addProperty("name",entity.getEntity().getName().getString());result.addProperty("id",BuiltInRegistries.ENTITY_TYPE.getKey(entity.getEntity().getType()).toString());}
            }
            case "world" -> {
                result.addProperty("server", mc.getCurrentServer() == null ? "" : mc.getCurrentServer().ip);
                result.addProperty("singleplayer", mc.hasSingleplayerServer());
            }
            case "inventory" -> {
                var slots = new JsonArray(); var inventory = p.getInventory();
                for (int slot = 0; slot < inventory.getContainerSize(); slot++) { var row = item(inventory.getItem(slot)); row.addProperty("slot", slot); slots.add(row); }
                result.add("slots", slots);
            }
            case "session" -> {
                var session = kiru.swing.stats.MiningStats.book.active;
                result.addProperty("active", session != null);
                if (session != null) {
                    result.addProperty("started", session.started); result.addProperty("elapsed_ms", session.elapsedMillis); result.addProperty("paused", session.paused);
                    result.addProperty("blocks", session.observedBlocks); result.addProperty("earnings", session.earnings.toPlainString());
                    var drops = new JsonArray();
                    for (var drop : session.drops.values()) { var row = new JsonObject(); row.addProperty("name", drop.name); row.addProperty("count", drop.count); drops.add(row); if (drops.size() >= 128) break; }
                    result.add("drops", drops);
                }
            }
            case "counters" -> {
                if (mc.gui.hud.getBossOverlay() instanceof kiru.swing.hud.ServerBossAccess access) for (var event : access.companion$events()) for (var value : kiru.swing.hud.ServerCounterRules.parse(event.getName().getString()).entrySet()) result.addProperty(value.getKey().name().toLowerCase(java.util.Locale.ROOT), value.getValue());
            }
        }
        return result;
    }
    private static JsonObject item(ItemStack stack) {
        var result = new JsonObject(); result.addProperty("empty", stack.isEmpty());
        if (!stack.isEmpty()) {
            result.addProperty("id", BuiltInRegistries.ITEM.getKey(stack.getItem()).toString()); result.addProperty("name", stack.getHoverName().getString()); result.addProperty("count", stack.getCount());
            result.addProperty("damage", stack.getDamageValue()); result.addProperty("max_damage", stack.getMaxDamage());
            var model = stack.get(DataComponents.ITEM_MODEL); if (model != null) result.addProperty("model", model.toString());
            var lore = new JsonArray(); var lines = stack.get(DataComponents.LORE); if (lines != null) lines.lines().stream().limit(32).forEach(line -> lore.add(line.getString())); result.add("lore", lore);
        }
        return result;
    }
    private AddonSnapshots() {}
}
