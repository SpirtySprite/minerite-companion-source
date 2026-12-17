package kiru.swing.appearance;

import net.minecraft.client.gui.screens.Overlay;

/** Leave the overlay visible to reload scheduling, recovery and other mods. */
public interface LiveReload {
    boolean vector$isLiveReload();

    static Overlay blocking(Overlay overlay) {
        return overlay instanceof LiveReload live && live.vector$isLiveReload() ? null : overlay;
    }
}
