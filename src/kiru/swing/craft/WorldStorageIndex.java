package kiru.swing.craft;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;

/** Rebuild on storage edits or dimension changes, never for ordinary block changes. */
final class WorldStorageIndex {
    private final Long2ObjectOpenHashMap<String> positions = new Long2ObjectOpenHashMap<>();

    void rebuild(Iterable<String> keys, String dimension) {
        positions.clear();
        if (dimension == null) return;
        String prefix = "world:" + dimension + ":";
        for (String key : keys) {
            if (!key.startsWith(prefix)) continue;
            try {
                long pos = Long.parseLong(key, prefix.length(), key.length(), 10);
                if (key.equals(prefix + pos)) positions.put(pos, key);
            } catch (NumberFormatException ignored) {
                // Incomplete or unrecognized save data is not a world position.
            }
        }
    }

    String remove(long position) {
        return positions.isEmpty() ? null : positions.remove(position);
    }
}
