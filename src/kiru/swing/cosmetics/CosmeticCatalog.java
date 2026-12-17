package kiru.swing.cosmetics;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

final class CosmeticCatalog {
    enum Category {
        ALL("Tout"), WINGS("Ailes"), HATS("Coiffes", CosmeticSettings.Slot.HAT),
        BANDANAS("Bandanas", CosmeticSettings.Slot.BANDANA), BELTS("Ceintures"),
        PETS("Compagnons"), WRISTS("Poignets", CosmeticSettings.Slot.WRISTS),
        ANKLES("Chevilles", CosmeticSettings.Slot.ANKLES);

        final String label;
        final CosmeticSettings.Slot slot;
        Category(String label) { this(label, null); }
        Category(String label, CosmeticSettings.Slot slot) { this.label = label; this.slot = slot; }

        List<String> styles() {
            return switch (this) {
                case ALL -> List.of();
                case WINGS -> Arrays.stream(CosmeticSettings.WingStyle.values()).map(wing -> wing.id).toList();
                case BELTS -> CosmeticSettings.BELTS;
                case PETS -> CosmeticSettings.COMPANIONS;
                default -> slot.styles;
            };
        }

        String worn(CosmeticSettings s) {
            return switch (this) {
                case ALL -> null;
                case WINGS -> s.nocturne ? s.wingStyle : null;
                case BELTS -> s.orrery ? s.beltStyle : null;
                case PETS -> s.braise ? s.companionStyle : null;
                default -> s.equipped(slot);
            };
        }
    }

    record Piece(String id, Category category) {
        String label() { return LocalCosmetics.label(id); }
        boolean worn(CosmeticSettings s) { return id.equals(category.worn(s)); }
        void wear(CosmeticSettings s, boolean on) {
            if (!on && !worn(s)) return;
            switch (category) {
                case WINGS -> { s.nocturne = on; if (on) s.wingStyle = id; }
                case BELTS -> { s.orrery = on; if (on) s.beltStyle = id; }
                case PETS -> { s.braise = on; if (on) s.companionStyle = id; }
                case ALL -> throw new IllegalStateException("The whole collection is not an equipment slot");
                default -> {
                    if (on) s.accessories.put(category.slot.key, id);
                    else s.accessories.remove(category.slot.key);
                }
            }
        }
    }

    // Show one piece from each slot before the next row of alternatives.
    static final List<Piece> PIECES = pieces();
    private static List<Piece> pieces() {
        var items = new ArrayList<Piece>();
        int position = 0, previous;
        do {
            previous = items.size();
            for (var category : Category.values()) {
                var ids = category.styles().stream()
                    .sorted(java.util.Comparator.comparingInt(CosmeticCatalog::collectionOrder)).toList();
                if (position < ids.size()) items.add(new Piece(ids.get(position), category));
            }
            position++;
        } while (items.size() > previous);
        return List.copyOf(items);
    }

    private static int collectionOrder(String id) {
        return switch (id.split("_", 2)[0]) {
            case "vespera" -> -3;
            case "alcyon" -> -2;
            case "iolite" -> -1;
            case "glacier" -> 0;
            case "hanami" -> 1;
            case "elytrae" -> 2;
            case "polar" -> 3;
            case "umbra" -> 4;
            default -> 5;
        };
    }

    static List<Piece> matching(Category category, String query) {
        String needle = normalize(query.strip());
        return PIECES.stream().filter(p -> category == Category.ALL || p.category == category)
            .filter(p -> needle.isEmpty() || normalize(p.label() + " " + p.category.label + " " + p.id).contains(needle))
            .toList();
    }

    static String previewId(Category category, CosmeticSettings equipped, Piece candidate) {
        return candidate != null && candidate.category == category ? candidate.id : category.worn(equipped);
    }

    private static String normalize(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}+", "")
            .toLowerCase(Locale.ROOT);
    }

    private CosmeticCatalog() {}
}
