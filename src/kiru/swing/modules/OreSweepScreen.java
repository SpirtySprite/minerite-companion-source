package kiru.swing.modules;

import java.util.List;
import kiru.swing.alerts.BlockCatalog;
import kiru.swing.alerts.OreAlertsScreen;
import kiru.swing.hud.SettingsScreen;

public final class OreSweepScreen extends SettingsScreen implements OreAlertsScreen.Targets {
    public OreSweepScreen() {
        super(ModuleCatalog.name("oresweep"), "En vol avec /fly, tenez votre pioche et regardez dans l’axe de la galerie. Une touche de déplacement arrête la collecte.");
    }

    private static OreSweepSettings settings() { return ModuleSettings.data.oreSweep; }
    @Override public String module() { return "oresweep"; }
    @Override public boolean selected(BlockCatalog.Entry ore) { return settings().selected.contains(ore.key()); }
    @Override public void select(List<BlockCatalog.Entry> ores, boolean value) {
        if (OreSweep.active()) OreSweep.stop("Sélection modifiée");
        for (var ore : ores) {
            if (value) settings().selected.add(ore.key());
            else settings().selected.remove(ore.key());
        }
        ModuleSettings.save();
    }

    @Override protected void describe() {
        group("Trajet", "La collecte suit l’axe principal du tunnel et s’arrête devant une paroi.");
        action("Minerais ciblés", "Choix indépendant des alertes de minerais", () -> "Choisir · " + settings().selected.size(), () -> {
            BlockCatalog.ensureCurrent();
            minecraft.gui.setScreen(new OreAlertsScreen(this, this));
        });
        action("Collecte en tunnel", "Continue dans les menus et en arrière-plan. Utilisez Arrêter pour reprendre la main.",
                () -> OreSweep.active() ? "Arrêter" : "Démarrer", OreSweep::toggle);
        toggle("Grappin", "Clic droit toutes les 0,5 s maximum. À moins d’un bloc, clic gauche.", () -> settings().grapple, () -> {
            if (OreSweep.active()) OreSweep.stop("Mode modifié");
            settings().grapple = !settings().grapple;
            ModuleSettings.save();
        });
        slider("Portée du grappin", "Portée de la capacité du serveur, sans modifier la portée de minage",
                () -> settings().grappleRange, 3, 32, " blocs", n -> {
                    int range = (int)Math.round(n);
                    if (range == settings().grappleRange) return;
                    if (OreSweep.active()) OreSweep.stop("Portée modifiée");
                    settings().grappleRange = range;
                    ModuleSettings.save();
                });
        sliderDefault("Portée du grappin", 15);
        info("État", "Seules les cibles confirmées par le serveur sont comptées", OreSweep::status);
        action("Raccourci", "Appuyez à nouveau pour arrêter", OreSweep::binding,
                () -> minecraft.gui.setScreen(new KeybindScreen(this, "key.vector.ore_sweep")));
        slider("Rayon du tunnel", "Distance de recherche de chaque côté, au-dessus et en dessous de l’axe",
                () -> settings().radius, OreSweepSettings.MIN_RADIUS, OreSweepSettings.MAX_RADIUS, " blocs", n -> {
                    int radius = (int)Math.round(n);
                    if (radius == settings().radius) return;
                    if (OreSweep.active()) OreSweep.stop("Rayon modifié");
                    settings().radius = radius;
                    ModuleSettings.save();
                });
        sliderDefault("Rayon du tunnel", OreSweepSettings.DEFAULT_RADIUS);
        info("Portée de la pioche", "La collecte se rapproche des minerais hors de portée",
                () -> minecraft.player == null ? "En jeu uniquement" :
                        String.format(java.util.Locale.FRANCE, "%.1f blocs", minecraft.player.blockInteractionRange()));
    }
    @Override protected String defaultStatus() { return OreSweep.status(); }
}
