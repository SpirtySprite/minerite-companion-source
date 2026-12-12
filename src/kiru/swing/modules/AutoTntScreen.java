package kiru.swing.modules;

import kiru.swing.hud.SettingsScreen;

public final class AutoTntScreen extends SettingsScreen {
    public AutoTntScreen() {
        super("Pose automatique de TNT", "Visez le sol ou le bout d’une ligne existante. Le poseur primordial dépose trois TNT de front pendant le vol en marche arrière.");
    }
    @Override protected void describe() {
        group("Trajet", "La visée et le centrage sont automatiques. Le vol doit être autorisé sur le serveur.");
        action("Pose automatique", "Démarrer ou arrêter la ligne", () -> AutoTnt.active() ? "Arrêter" : "Démarrer", AutoTnt::toggle);
        info("État", "Activité de la session", AutoTnt::status);
        info("Poubelle", "Avant le rachat de TNT", () -> "Uniquement les Shulkers de TNT identifiées et entièrement vides");
        info("Réapprovisionnement", "Un article à la fois dans /shop", () -> "Poseur : 900 000 $ · shulker de TNT au tarif du serveur");
        action("Raccourci", "Appuyez à nouveau pour arrêter", AutoTnt::binding, () -> minecraft.gui.setScreen(new KeybindScreen(this, "key.kiru.auto_tnt")));
    }
    @Override protected String defaultStatus() { return AutoTnt.status(); }
}
