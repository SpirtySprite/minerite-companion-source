package kiru.swing.ui;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

public final class ClientBrand {
    private static final String NAME = loadName();

    public static String name() { return NAME; }

    private static String loadName() {
        // Generated from this mod's metadata. A namespaced resource also works in tests without Fabric.
        try (var stream = ClientBrand.class.getResourceAsStream("/assets/kiru/client-name.txt")) {
            if (stream == null) throw new IllegalStateException("Missing client display name");
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8).strip();
        } catch (IOException failure) {
            throw new IllegalStateException("Could not read the client display name", failure);
        }
    }

    private ClientBrand() {}
}
