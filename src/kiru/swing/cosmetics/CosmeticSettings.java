package kiru.swing.cosmetics;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class CosmeticSettings {
    enum Slot {
        HAT("hat", "Coiffe", List.of("astrolabe_hat", "kitsune_hood", "hanami_hat", "elytrae_hat", "polar_hat", "umbra_hat", "glacier_hat")),
        BANDANA("bandana", "Bandana", List.of("cinder_scarf", "tide_wrap", "hanami_bandana", "elytrae_bandana", "polar_bandana", "umbra_bandana", "glacier_bandana")),
        WRISTS("wrists", "Poignets", List.of("tide_cuff", "hanami_wrist", "elytrae_wrist", "polar_wrist", "umbra_wrist", "glacier_wrist")),
        ANKLES("ankles", "Chevilles", List.of("comet_spur", "hanami_ankle", "elytrae_ankle", "polar_ankle", "umbra_ankle", "glacier_ankle"));

        final String key, label;
        final List<String> styles;
        Slot(String key, String label, List<String> styles) {
            this.key = key;
            this.label = label;
            this.styles = styles;
        }
    }

    static final List<String> COMPANIONS = List.of("braise", "pelagia", "ember_fox", "hanami_companion", "elytrae_companion", "polar_companion", "umbra_companion", "glacier_companion");
    static final List<String> BELTS = List.of("orrery", "lantern_belt", "hanami_waist", "elytrae_waist", "polar_waist", "umbra_waist", "glacier_waist");
    enum WingStyle {
        CORBEAU("vitrail", "Corbeau de forge", "Des rémiges métalliques s’ouvrent autour d’une mécanique de précision"),
        ABYSSAL("abyssal", "Draconide des abysses", "De longues griffes tendent les membranes d’un dragon des profondeurs"),
        SERAPH("seraph", "Séraphin de l’éclipse", "Des ailes célestes encadrent une éclipse"),
        AUREOLE("aureole", "Auréole", "Des panneaux articulés forment une auréole dans le dos"),
        NOCTURNE("nocturne", "Nocturne", "Des ailes sombres aux plumes étagées"),
        HANAMI("hanami_wings", "Éventails du printemps", "Éventails de soie et branches de cerisier en fleurs"),
        ELYTRAE("elytrae_wings", "Machaon émeraude", "Des ocelles lumineux sur des ailes de jade"),
        POLAR("polar_wings", "Réacteurs boréaux", "Deux paires de turbines et dix stabilisateurs mobiles"),
        UMBRA("umbra_wings", "Nef des ombres", "Vitraux améthyste et pendentifs rubis"),
        GLACIER("glacier_wings", "Éclat polaire", "Des rémiges de glace autour d’un astrolabe à double rotation"),
        VESPERA("vespera_wings", "Vespera", "De fines nervures sombres tendent deux voiles écarlates parsemés de braises"),
        ALCYON("alcyon_wings", "Alcyon", "Trois rangées de plumes blanches et deux étoiles suspendues à des chaînes d’or"),
        IOLITE("iolite_wings", "Iolite", "Des prismes d’améthyste flottent autour de deux fermoirs en or rose");

        final String id;
        final String label;
        final String description;

        WingStyle(String id, String label, String description) {
            this.id = id;
            this.label = label;
            this.description = description;
        }
    }

    public boolean enabled = true;
    // Keep the original equip fields so existing wardrobe selections survive updates.
    public boolean braise;
    public boolean nocturne;
    public boolean orrery;
    public boolean sleeping;
    public String wings = "auto";
    public String wingStyle = "aureole";
    public String companionStyle = "braise";
    public String beltStyle = "orrery";
    public Map<String, String> accessories = new HashMap<>();
    public double size = 1;

    public void sanitize() {
        if (!"open".equals(wings) && !"folded".equals(wings)) wings = "auto";
        wingStyle = currentWing().id;
        if (companionStyle == null || !COMPANIONS.contains(companionStyle)) companionStyle = "braise";
        if (beltStyle == null || !BELTS.contains(beltStyle)) beltStyle = "orrery";
        Map<String, String> valid = new HashMap<>();
        for (var slot : Slot.values()) {
            var id = equipped(slot);
            if (id != null) valid.put(slot.key, id);
        }
        accessories = valid;
        size = Math.clamp(Double.isFinite(size) ? size : 1, .65, 1.25);
    }

    WingStyle currentWing() {
        for (var style : WingStyle.values()) {
            if (style.id.equals(wingStyle)) return style;
        }
        return WingStyle.AUREOLE;
    }

    void equipWing(WingStyle style) {
        wingStyle = style.id;
        nocturne = true;
    }

    boolean spreadWings(boolean flying, boolean crouching) {
        if (!"auto".equals(wings)) return "open".equals(wings);
        if (flying) return true;
        return !crouching && (WingStyle.VESPERA.id.equals(wingStyle)
                || WingStyle.ALCYON.id.equals(wingStyle) || WingStyle.IOLITE.id.equals(wingStyle));
    }

    void stepWing(int direction) {
        var styles = WingStyle.values();
        equipWing(styles[Math.floorMod(currentWing().ordinal() + direction, styles.length)]);
    }

    void nextCompanion() {
        companionStyle = COMPANIONS.get((COMPANIONS.indexOf(companionStyle) + 1) % COMPANIONS.size());
        braise = true;
    }

    void nextBelt() {
        beltStyle = BELTS.get((BELTS.indexOf(beltStyle) + 1) % BELTS.size());
        orrery = true;
    }

    String equipped(Slot slot) {
        var id = accessories == null ? null : accessories.get(slot.key);
        return id != null && slot.styles.contains(id) ? id : null;
    }

    void nextAccessory(Slot slot) {
        String old = equipped(slot);
        int next = old == null ? 0 : slot.styles.indexOf(old) + 1;
        if (next == slot.styles.size()) accessories.remove(slot.key);
        else accessories.put(slot.key, slot.styles.get(next));
    }
}
