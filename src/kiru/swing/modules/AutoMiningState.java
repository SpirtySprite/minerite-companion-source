package kiru.swing.modules;


public final class AutoMiningState {
    public boolean active;
    public boolean sprint;
    private boolean shiftWasDown;
    public void start(boolean shiftDown) { active = true; sprint = false; shiftWasDown = shiftDown; }
    public void stop() { active = false; sprint = false; shiftWasDown = false; }
    public void synchronizeShift(boolean down){shiftWasDown=down;}
    public void tick(boolean allowed, boolean shiftDown) {
        if (!allowed) { stop(); return; }
        if (active && shiftDown && !shiftWasDown) { sprint = !sprint; }
        shiftWasDown = shiftDown;
    }
}
