package kiru.swing;

import java.util.Set;

public final class TargetModels {
    private static final Set<String> TIERS = Set.of(
            "ancestral_pickaxe", "antique_pickaxe", "astral_pickaxe", "celeste_pickaxe",
            "commun_pickaxe", "divin_pickaxe", "elite_pickaxe", "epique_pickaxe",
            "legendaire_pickaxe", "mythique_pickaxe", "peu_commun_pickaxe", "primordial_pickaxe",
            "pulsar_pickaxe", "rare_pickaxe", "spectral_pickaxe", "super_rare_pickaxe",
            "ultime_pickaxe", "void_pickaxe");

    private TargetModels() { }

    public static boolean matches(String namespace, String path, boolean kiruPackSelected) {
        if (namespace.equals("astrea") && path.equals("pickaxes/20_eternal")) { return true; }
        if (!kiruPackSelected) { return false; }
        return namespace.equals("nexo") && TIERS.contains(path)
                || namespace.equals("personal_override") && path.equals("pickaxes/20_eternal");
    }
}
