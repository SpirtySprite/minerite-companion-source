package kiru.swing.modules;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import kiru.swing.compat.NativeInput;

/** Physical positions use Minecraft key names. Each cap's printable label comes from the active keyboard layout. */
final class ShortcutLayout {
    static final List<String> ROWS = List.of(
        "escape f1 f2 f3 f4 f5 f6 f7 f8 f9 f10 f11 f12",
        "grave.accent 1 2 3 4 5 6 7 8 9 0 minus equal backspace",
        "tab q w e r t y u i o p left.bracket right.bracket backslash",
        "caps.lock a s d f g h j k l semicolon apostrophe enter",
        "left.shift z x c v b n m comma period slash right.shift",
        "left.control left.win left.alt space right.alt right.win menu right.control"
    );
    static final List<String> MOUSE = List.of("left","right","middle","4","5");
    static final List<String> PAD = List.of(
        "f13 f14 f15 f16 f17 f18 f19 f20 f21 f22 f23 f24",
        "print.screen scroll.lock pause _ num.lock keypad.divide keypad.multiply keypad.subtract",
        "insert home page.up _ keypad.7 keypad.8 keypad.9 keypad.add",
        "delete end page.down _ keypad.4 keypad.5 keypad.6 keypad.equal",
        "_ up _ _ keypad.1 keypad.2 keypad.3 keypad.enter",
        "left down right _ keypad.0 " + NativeInput.NUMPAD_DECIMAL + " _"
    );
    private static final Set<String> PAD_KEYS = PAD.stream().flatMap(row -> java.util.Arrays.stream(row.split(" ")))
        .filter(name -> !name.equals("_")).map(name -> "key.keyboard." + name).collect(Collectors.toUnmodifiableSet());

    static boolean pad(String code) { return PAD_KEYS.contains(code); }

    record Action(String group, String icon, String label, String hint) {}
    static Action describe(String id, String fallback) {
        return switch (id) {
            case "key.vector.perspective" -> new Action("Caméra","perspective","Perspective libre","Maintenez la touche pour tourner autour de votre personnage.");
            case "key.vector.zoom" -> new Action("Caméra","zoom","Zoom","Maintenez la touche et ajustez le zoom avec la molette.");
            case "key.vector.camera_lock" -> new Action("Caméra","cameralock","Verrouillage de la caméra","Fixez les angles de vue ou libérez la caméra.");
            case "key.vector.shulker_preview" -> new Action("Inventaire","inventoryStyle","Aperçu des shulkers","Maintenez la touche au survol d’une shulker pour examiner son contenu.");
            case "key.vector.inventory_preview" -> new Action("Inventaire","inventory","Aperçu de l’inventaire","Maintenez la touche pour consulter votre inventaire.");
            case "key.vector.module_hub" -> new Action("Interface","tab","Menu des modules","Ouvrez les modules et leurs réglages.");
            case "key.vector.hud_editor" -> new Action("Interface","coordinates","Éditeur du HUD","Placez et redimensionnez les éléments du HUD.");
            case "key.vector.command_wheel" -> new Action("Interface","wheel","Roue de commandes","Maintenez la touche pour choisir une commande.");
            case "key.vector.ore_alerts" -> new Action("Minage","alerts","Alertes de minerais","Réglez les alertes de minerais.");
            case "key.vector.mining_stats" -> new Action("Minage","session","Sessions de minage","Consultez les statistiques de vos sessions.");
            case "key.vector.block_overlay" -> new Action("Minage","overlay","Surbrillance des blocs","Activez ou désactivez la surbrillance.");
            case "key.vector.auto_mining" -> new Action("Minage","auto","Minage automatique","Démarrez ou arrêtez le minage en galeries.");
            case "key.vector.ore_sweep" -> new Action("Minage","oresweep","Collecte en tunnel","Démarrez ou arrêtez la collecte de minerais en vol.");
            case "key.vector.atlas" -> new Action("Affichage","atlas","Grande carte","Consulter les relevés du radar.");
            case "key.vector.borders" -> new Action("Affichage","borders","Bordures de chunks","Afficher les limites de chunks.");
            case "key.vector.crates" -> new Action("Inventaire","crates","Aura de coffres","Démarrer ou arrêter. Accroupi avec une clé pour associer un coffre.");
            case "key.vector.auto_tnt" -> new Action("Minage","autotnt","Auto TNT","Activez ou arrêtez le module.");
            default -> new Action("Autres","wheel",fallback,"Choisissez une touche ou un bouton de souris.");
        };
    }

    static String cap(String code, String label) {
        if (code.startsWith("key.mouse.")) return switch (code.substring(10)) {
            case "left" -> "Clic G";
            case "right" -> "Clic D";
            case "middle" -> "Milieu";
            default -> "M" + code.substring(10);
        };
        if (code.startsWith("key.keyboard.keypad.")) return switch (code.substring("key.keyboard.keypad.".length())) {
            case "add" -> "+";
            case "subtract" -> "−";
            case "multiply" -> "×";
            case "divide" -> "÷";
            case "equal" -> "=";
            case "decimal", "period" -> ".";
            case "enter" -> "Entrée";
            default -> code.substring("key.keyboard.keypad.".length());
        };
        return switch (code) {
            case "key.keyboard.unknown" -> "—";
            case "key.keyboard.escape" -> "Échap";
            case "key.keyboard.left.control", "key.keyboard.right.control" -> "Ctrl";
            case "key.keyboard.left.shift", "key.keyboard.right.shift" -> "Maj";
            case "key.keyboard.left.alt", "key.keyboard.right.alt" -> "Alt";
            case "key.keyboard.left.win", "key.keyboard.right.win" -> "Win";
            case "key.keyboard.tab" -> "Tab";
            case "key.keyboard.backspace" -> "Retour";
            case "key.keyboard.caps.lock" -> "Verr.";
            case "key.keyboard.menu" -> "Menu";
            case "key.keyboard.enter" -> "Entrée";
            case "key.keyboard.space" -> "Espace";
            case "key.keyboard.up" -> "↑";
            case "key.keyboard.down" -> "↓";
            case "key.keyboard.left" -> "←";
            case "key.keyboard.right" -> "→";
            case "key.keyboard.print.screen" -> "Impr.";
            case "key.keyboard.scroll.lock" -> "Défil.";
            case "key.keyboard.pause" -> "Pause";
            case "key.keyboard.num.lock" -> "Verr. N";
            case "key.keyboard.home" -> "Début";
            case "key.keyboard.insert" -> "Inser.";
            case "key.keyboard.page.up" -> "Page ↑";
            case "key.keyboard.page.down" -> "Page ↓";
            case "key.keyboard.end" -> "Fin";
            case "key.keyboard.delete" -> "Suppr.";
            default -> label.length() == 1 ? label.toUpperCase(Locale.ROOT) : label;
        };
    }

    static boolean bindable(String name) {
        return !name.equals("key.keyboard.escape") && !name.equals("key.keyboard.backspace")
            && !name.equals("key.keyboard.delete") && !name.equals("key.keyboard.unknown");
    }

    static String label(String code, String translated) {
        if (code.startsWith("key.mouse.")) return "Souris " + switch (code.substring(10)) {
            case "left" -> "1";
            case "right" -> "2";
            case "middle" -> "3";
            default -> code.substring(10);
        };
        if (code.startsWith("key.keyboard.keypad.")) return "Pavé " + cap(code,translated);
        return switch (code) {
            case "key.keyboard.left.control" -> "Ctrl gauche";
            case "key.keyboard.right.control" -> "Ctrl droit";
            case "key.keyboard.left.shift" -> "Maj gauche";
            case "key.keyboard.right.shift" -> "Maj droite";
            case "key.keyboard.left.alt" -> "Alt gauche";
            case "key.keyboard.right.alt" -> "Alt droit";
            case "key.keyboard.left.win" -> "Win gauche";
            case "key.keyboard.right.win" -> "Win droite";
            case "key.keyboard.unknown" -> "Sans touche";
            default -> cap(code,translated);
        };
    }

    private ShortcutLayout() {}
}
