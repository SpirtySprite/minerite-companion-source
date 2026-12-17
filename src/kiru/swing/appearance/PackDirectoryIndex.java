package kiru.swing.appearance;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * An ordered view of one open ZIP and one overlay root. Only selects candidates.
 * Minecraft still validates paths, processes metadata and opens the original entries.
 */
public final class PackDirectoryIndex {
    private final ZipFile owner;
    private final List<ZipEntry> all;
    private final Map<String, List<ZipEntry>> directories;

    public static boolean eligible(ZipFile file) {
        int size = file.size();
        return size >= 128 && size <= 65_536;
    }

    public PackDirectoryIndex(ZipFile file, String root, Enumeration<? extends ZipEntry> entries) {
        owner = file;
        var assets = new ArrayList<ZipEntry>();
        var folders = new HashMap<String, List<ZipEntry>>();
        long budget = 8L * 1024 * 1024;
        while (entries.hasMoreElements()) {
            ZipEntry entry = entries.nextElement();
            String name = entry.getName();
            if (!name.startsWith(root)) continue;
            budget -= 2L * name.length();
            if (entry.getExtra() != null) budget -= entry.getExtra().length;
            if (entry.getComment() != null) budget -= 2L * entry.getComment().length();
            if (budget < 0) {
                // Remember this decision. Unusually large metadata stays on the vanilla path.
                all = null;
                directories = Map.of();
                return;
            }
            assets.add(entry);
            if (entry.isDirectory()) continue;
            int namespaceEnd = name.indexOf('/', root.length());
            if (namespaceEnd < 0) continue;
            int folderEnd = name.indexOf('/', namespaceEnd + 1);
            if (folderEnd < 0) continue;
            String folder = name.substring(root.length(), folderEnd);
            folders.computeIfAbsent(folder, key -> new ArrayList<>()).add(entry);
        }
        all = assets;
        directories = folders;
    }

    public boolean owns(ZipFile file) { return owner == file; }
    public boolean available() { return all != null; }
    public Enumeration<ZipEntry> namespaces() { return Collections.enumeration(all); }
    public Enumeration<ZipEntry> entries(String namespace, String path) {
        if (namespace.indexOf('/') >= 0) return namespaces();
        int end = path.indexOf('/');
        String key = namespace + "/" + (end < 0 ? path : path.substring(0, end));
        return Collections.enumeration(directories.getOrDefault(key, List.of()));
    }
}
