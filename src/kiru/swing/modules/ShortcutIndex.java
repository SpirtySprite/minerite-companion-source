package kiru.swing.modules;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import kiru.swing.ui.ShulkerBinding;
import kiru.swing.web.WebUi;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;

/** Snapshot of the live bindings. Rebuilt on entry or edits, never during a render loop. */
final class ShortcutIndex {
    record Entry(KeyMapping mapping, ShortcutLayout.Action action, String binding, String clashes,
                 String defaultKey, String searchable) {
        String id() { return mapping.getName(); }
        boolean unbound() { return mapping.isUnbound(); }
        boolean shared() { return !clashes.isEmpty(); }
        JsonObject web(boolean listening) {
            return WebUi.object("id",id(),"label",action.label(),"icon",action.icon(),"group",action.group(),
                "hint",action.hint(),"binding",binding,"code",mapping.saveString(),"defaultKey",defaultKey,
                "clashes",clashes,"unbound",unbound(),"original",mapping.isDefault(),"listening",listening);
        }
    }

    private final Map<String,List<KeyMapping>> owners = new HashMap<>();
    private final Map<String,InputConstants.Key> keys = new HashMap<>();
    private final Map<String,Entry> byId = new LinkedHashMap<>();
    private final List<Entry> entries;
    private JsonArray board, pad;
    private int shared, unbound, changed;

    ShortcutIndex(KeyMapping[] mappings) {
        for (var key : mappings) {
            if (key.isUnbound()) continue;
            owners.computeIfAbsent(key.saveString(), ignored -> new ArrayList<>()).add(key);
            if (key.getName().equals(ShulkerBinding.NAME) && key.isDefault()) {
                owners.computeIfAbsent("key.keyboard.right.control", ignored -> new ArrayList<>()).add(key);
            }
        }
        var sorted = new ArrayList<Entry>();
        for (var key : mappings) {
            if (!key.getName().startsWith("key.vector.")) continue;
            String name = translate(key);
            var action = ShortcutLayout.describe(key.getName(), name);
            String translated = key.isUnbound() ? "Sans touche" : key.getTranslatedKeyMessage().getString();
            String current = ShortcutLayout.label(key.saveString(), translated);
            String original = label(key.getDefaultKey());
            String clashes = conflicts(key, key.saveString());
            if (key.getName().equals(ShulkerBinding.NAME)) {
                original = "Ctrl gauche ou droit";
                if (key.isDefault()) current = original;
            }
            String terms = String.join(" ",name,action.label(),action.group(),action.hint(),current,translated,clashes,
                key.getName().substring("key.vector.".length()).replace('_',' '));
            var entry = new Entry(key,action,current,clashes,original,ModuleCatalog.normalize(terms));
            if (entry.shared()) shared++;
            if (entry.unbound()) unbound++;
            if (!key.isDefault()) changed++;
            sorted.add(entry);
        }
        sorted.sort(Comparator.comparingInt(entry -> switch (entry.action().group()) {
            case "Caméra" -> 0;
            case "Inventaire" -> 1;
            case "Interface" -> 2;
            case "Minage" -> 3;
            default -> 4;
        }));
        for (var entry : sorted) byId.put(entry.id(),entry);
        entries = List.copyOf(sorted);
    }

    List<Entry> entries() { return entries; }
    Entry find(String id) { return byId.get(id); }
    int shared() { return shared; }
    int unbound() { return unbound; }
    int changed() { return changed; }

    static String label(InputConstants.Key key) {
        return ShortcutLayout.label(key.getName(), key.getDisplayName().getString());
    }

    private static String translate(KeyMapping key) {
        return Component.translatable(key.getName()).getString();
    }

    private static String describeOwner(KeyMapping key) {
        String label = translate(key);
        if (key.getName().startsWith("key.vector.")) return ShortcutLayout.describe(key.getName(),label).label();
        if (key.getCategory()==KeyMapping.Category.DEBUG) return label + " (débogage)";
        if (key.getCategory()==KeyMapping.Category.CREATIVE) return label + " (créatif)";
        return label;
    }

    String conflicts(KeyMapping selected, String code) {
        var assigned = owners.getOrDefault(code,List.of()).stream();
        if (selected.getName().equals(ShulkerBinding.NAME) && code.equals("key.keyboard.left.control")) {
            assigned = java.util.stream.Stream.concat(assigned,owners.getOrDefault("key.keyboard.right.control",List.of()).stream());
        }
        return assigned.filter(other -> other != selected).map(ShortcutIndex::describeOwner)
            .distinct().collect(Collectors.joining(", "));
    }

    JsonArray board(boolean showPad) {
        if (showPad && pad != null) return pad;
        if (!showPad && board != null) return board;
        var result = new JsonArray();
        for (var names : showPad ? ShortcutLayout.PAD : ShortcutLayout.ROWS) {
            var row = new JsonArray();
            for (var name : names.split(" ")) row.add(name.equals("_") ? null : cap("key.keyboard." + name));
            result.add(row);
        }
        var mouse = new JsonArray();
        for (var name : ShortcutLayout.MOUSE) mouse.add(cap("key.mouse." + name));
        result.add(mouse);
        if (showPad) pad = result; else board = result;
        return result;
    }

    private JsonObject cap(String code) {
        var key = InputConstants.getKey(code);
        if (ShortcutLayout.bindable(code)) keys.put(code,key);
        String label = key.getDisplayName().getString();
        var assigned = owners.getOrDefault(code,List.of());
        var client = assigned.stream().filter(k -> k.getName().startsWith("key.vector.")).toList();
        return WebUi.object("code",code,"label",ShortcutLayout.cap(code,label),"name",ShortcutLayout.label(code,label),
            "owners",assigned.stream().map(ShortcutIndex::describeOwner).distinct().collect(Collectors.joining(", ")),
            "client",!client.isEmpty(),"shared",!client.isEmpty() && assigned.size()>1,"disabled",!keys.containsKey(code));
    }

    InputConstants.Key key(String code) { return keys.get(code); }
}
