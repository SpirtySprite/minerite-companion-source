package kiru.swing.alerts;

import com.google.gson.JsonElement;
import java.util.List;
import java.util.function.Function;

public final class StateRules {
    public static boolean variant(Function<String, String> property, String variant) {
        if (variant.isEmpty()) { return true; }
        for (String pair : variant.split(",")) {
            String[] parts = pair.split("=", 2);
            if (parts.length != 2 || !matches(property, parts[0], parts[1])) { return false; }
        }
        return true;
    }

    public static boolean condition(Function<String, String> property, JsonElement condition) {
        for (var entry : condition.getAsJsonObject().entrySet()) {
            if (entry.getKey().equals("OR")) {
                boolean any = false;
                for (var child : entry.getValue().getAsJsonArray()) { any |= condition(property, child); }
                if (!any) { return false; }
            } else if (entry.getKey().equals("AND")) {
                for (var child : entry.getValue().getAsJsonArray()) { if (!condition(property, child)) { return false; } }
            } else if (!matches(property, entry.getKey(), entry.getValue().getAsString())) { return false; }
        }
        return true;
    }

    private static boolean matches(Function<String, String> property, String name, String values) {
        String actual = property.apply(name);
        return actual != null && List.of(values.split("\\|")).contains(actual);
    }
}
