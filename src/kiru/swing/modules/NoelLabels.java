package kiru.swing.modules;

import it.unimi.dsi.fastutil.ints.Int2ObjectLinkedOpenHashMap;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;

/** Only text displays and named entities can supply calendar lines. Confined to the client thread. */
public final class NoelLabels {
    private static final Int2ObjectLinkedOpenHashMap<Entity> labels = new Int2ObjectLinkedOpenHashMap<>();
    private static ClientLevel tracked;

    static void initialize() {
        ClientEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (level == tracked) track(entity);
        });
        ClientEntityEvents.ENTITY_UNLOAD.register((entity, level) -> {
            if (level == tracked && labels.get(entity.getId()) == entity) labels.remove(entity.getId());
        });
    }

    private static void track(Entity entity) {
        if (entity instanceof Display.TextDisplay || entity.hasCustomName()) labels.put(entity.getId(), entity);
        else labels.remove(entity.getId());
    }

    // Custom names often arrive in a later packet than the entity spawn.
    public static void nameChanged(Entity entity) {
        var level = tracked;
        if (level != null && entity.level() == level && level.getEntity(entity.getId()) == entity) track(entity);
    }

    static Iterable<Entity> in(ClientLevel level) {
        if (level != tracked) {
            labels.clear();
            tracked = level;
            if (level != null) for (Entity entity : level.entitiesForRendering()) track(entity);
        }
        return labels.values();
    }

    private NoelLabels() {}
}
