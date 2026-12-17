package kiru.swing.modules;

import java.util.List;
import kiru.swing.hud.SettingsScreen;

public final class MotionBlurScreen extends SettingsScreen {
    public MotionBlurScreen() {
        super("Motion Blur", "Flou de mouvement du monde. Les mains, le viseur et les menus restent nets.");
    }

    @Override protected void describe() {
        var s = ModuleSettings.data.motionBlur;
        group("Mouvement");
        toggle("Activer le flou", "Le filtre s’applique au monde avant les mains et le HUD. Il s’arrête dans les menus.",
            () -> s.enabled, () -> ModuleControls.toggle("motionblur"));
        if (MotionBlurPass.unavailable()) {
            info("Effet indisponible", "Le moteur graphique n’a pas pu appliquer le filtre. Désactivez-le puis réessayez après le rechargement des ressources.", () -> "Suspendu");
        }
        choice("Style", "Classique mélange les images du monde entier. Directionnel suit le mouvement de la caméra en tenant compte de la profondeur.",
            List.of("Classique", "Directionnel"), () -> s.style.ordinal(),
            v -> { s.style = MotionBlurSettings.Style.values()[v]; ModuleSettings.save(); });
        sliderDefault("Intensité", 45);
        slider("Intensité", "Augmente la durée du flou. L’effet s’adapte à la fréquence d’images.",
            () -> s.strength, 0, 100, " %", v -> { s.strength = (int) v; ModuleSettings.save(); });
        toggle("Déplacements", "Désactivez pour appliquer l’effet uniquement en tournant la caméra.",
            () -> s.movement, () -> { s.movement = !s.movement; ModuleSettings.save(); });
        if (s.style == MotionBlurSettings.Style.CLASSIC) return;
        sliderDefault("Rayon maximal", 18);
        slider("Rayon maximal", "Limite la traînée dans les virages rapides. Valeur de référence en 1080p.",
            () -> s.radius, 4, 48, " px", v -> { s.radius = (int) v; ModuleSettings.save(); });
        choice("Qualité", "Un nombre élevé d’échantillons adoucit les contours et sollicite davantage le GPU.",
            List.of("Rapide · 5", "Équilibrée · 9", "Cinéma · 13"), () -> s.quality,
            v -> { s.quality = v; ModuleSettings.save(); });
    }
}
