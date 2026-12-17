package kiru.swing.modules;

import kiru.swing.hud.SettingsScreen;

public final class PerspectiveScreen extends SettingsScreen {
    public PerspectiveScreen() {
        super("Perspective libre", "Maintenez le raccourci et déplacez la souris pour regarder autour de vous sans tourner votre personnage.");
    }

    @Override protected void describe() {
        var settings = Perspective.settings();
        group("Caméra");
        toggle("Activer la perspective libre", "Relâchez la touche pour retrouver votre vue précédente.",
            () -> settings.enabled, () -> Perspective.enabled(!settings.enabled));
        action("Raccourci", "Clavier ou bouton de souris. Alt gauche par défaut.", Perspective::binding,
            () -> minecraft.gui.setScreen(new KeybindScreen(this, Perspective.NAME)));
        sliderDefault("Distance", 100);
        slider("Distance", "À 100 %, la caméra utilise la distance habituelle de la vue F5.",
            () -> settings.distance, 40, 150, " %", v -> { settings.distance = (int) v; ModuleSettings.save(); });
        toggle("Traverser les blocs", "La caméra conserve sa distance même devant un mur. Ce réglage s’applique uniquement pendant le maintien du raccourci.",
            () -> settings.passThroughBlocks, () -> { settings.passThroughBlocks = !settings.passThroughBlocks; ModuleSettings.save(); });
        sliderDefault("Sensibilité", 100);
        slider("Sensibilité", "Vitesse de rotation par rapport à votre sensibilité habituelle.",
            () -> settings.sensitivity, 10, 200, " %", v -> { settings.sensitivity = (int) v; ModuleSettings.save(); });
        toggle("Inverser l’axe vertical", "Inverse les mouvements verticaux pendant le maintien.",
            () -> settings.invertY, () -> { settings.invertY = !settings.invertY; ModuleSettings.save(); });
    }
}
