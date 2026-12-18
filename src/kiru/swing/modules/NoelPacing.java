package kiru.swing.modules;

/** The dialog round trip counts toward the wait after an automatic click. */
final class NoelPacing {
    static boolean canReopen(long clickedAt, long now) {
        return now-clickedAt >= 1_000_000_000L;
    }
}
