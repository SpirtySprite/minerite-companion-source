package kiru.swing.modules;

/** Client-thread state. Only the player's request to open a sign expires. */
public final class JoinScreenGuard {
    public static final JoinScreenGuard ACTIVE = new JoinScreenGuard();
    private static final long ACTION_NS = 2_500_000_000L;
    private boolean minerite, requested, usedBlock;
    private long requestedAt, usedAt, hit, adjacent;

    public void begin(String address) {
        minerite = StaffPresence.minerite(address);
        resetInteractions();
    }

    public boolean active() { return minerite; }

    public void resetInteractions() {
        requested = usedBlock = false;
    }

    public void request(long now) {
        if (!minerite) return;
        usedBlock = false;
        requested = true;
        requestedAt = now;
    }

    public void useBlock(long position, long placement, long now) {
        if (!minerite) return;
        requested = false;
        usedBlock = true;
        usedAt = now;
        hit = position;
        adjacent = placement;
    }

    public boolean ignoreSign(long position, long now) {
        if (!minerite) return false;
        boolean prompted = requested && now - requestedAt < ACTION_NS;
        boolean editing = usedBlock && now - usedAt < ACTION_NS && (position == hit || position == adjacent);
        if (!prompted && !editing) return true;
        resetInteractions(); // One interaction should never let through a burst of unrelated signs.
        return false;
    }

    public boolean keepScreen(boolean localScreen, boolean inventoryMenu, boolean carrying, boolean crafting) {
        return minerite && localScreen && inventoryMenu && !carrying && !crafting;
    }
}
