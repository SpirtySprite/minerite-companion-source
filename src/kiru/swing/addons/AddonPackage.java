package kiru.swing.addons;

import java.io.*;
import java.nio.charset.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.zip.*;

public record AddonPackage(AddonManifest manifest, String script, String hash, byte[] archive) {
    public static final int MAX_BYTES = 524288, MAX_SCRIPT = 65536;
    public static AddonPackage read(byte[] bytes) throws IOException {
        if (bytes.length == 0 || bytes.length > MAX_BYTES) throw new IOException("Archive trop volumineuse");
        var files = new HashMap<String, byte[]>();
        try (var zip = new ZipInputStream(new ByteArrayInputStream(bytes), StandardCharsets.UTF_8)) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                String name = entry.getName();
                if (!Set.of("addon.json", "main.lua", "README.md").contains(name) || entry.isDirectory() || files.containsKey(name)) throw new IOException("Fichier non autorisé : " + name);
                byte[] contents = zip.readNBytes(MAX_SCRIPT + 1);
                if (contents.length > MAX_SCRIPT) throw new IOException("Fichier trop volumineux");
                files.put(name, contents);
            }
        }
        if (!files.containsKey("addon.json") || !files.containsKey("main.lua")) throw new IOException("addon.json et main.lua sont requis");
        try {
            var decoder = StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT);
            String manifest = decoder.decode(java.nio.ByteBuffer.wrap(files.get("addon.json"))).toString();
            String script = decoder.decode(java.nio.ByteBuffer.wrap(files.get("main.lua"))).toString();
            if (script.indexOf('\0') >= 0 || script.startsWith("\u001bLua")) throw new IOException("Seul le code source Lua est accepté");
            return new AddonPackage(AddonManifest.parse(manifest), script, digest(bytes), bytes.clone());
        } catch (RuntimeException failure) { throw new IOException("Archive invalide : " + failure.getMessage(), failure); }
    }
    public static String digest(byte[] bytes) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)); }
        catch (java.security.NoSuchAlgorithmException impossible) { throw new AssertionError(impossible); }
    }
}
