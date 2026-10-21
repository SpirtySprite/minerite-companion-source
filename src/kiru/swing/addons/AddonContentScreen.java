package kiru.swing.addons;

import java.util.List;
import kiru.swing.hud.SettingsScreen;
import net.minecraft.client.gui.screens.Screen;

public final class AddonContentScreen extends SettingsScreen {
    private final Screen parent;
    private final AddonRuntime.Module module;
    private final List<AddonRuntime.Row> rows;
    public AddonContentScreen(Screen parent, AddonRuntime.Module module, String title, List<AddonRuntime.Row> rows) {
        super(title, module.owner().manifest.name() + " · " + module.name); this.parent = parent; this.module = module; this.rows = rows;
    }
    public AddonRuntime owner() { return module.owner(); }
    @Override protected void describe() {
        group(module.name);
        for (var row : rows) if (row.action() == null) info(row.label(), row.help(), () -> ""); else action(row.label(), row.help(), () -> "Ouvrir", row.action());
        if (rows.isEmpty()) info("Aucun contenu", "L’extension n’a ajouté aucune ligne", () -> "");
    }
    @Override public void tick() { if (!module.active()) onClose(); }
    @Override protected String backLabel() { return "Retour"; }
    @Override public void onClose() { minecraft.gui.setScreen(parent instanceof AddonContentScreen ? null : parent); }
}
