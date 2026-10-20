package kiru.swing.imports;

 
public final class CisailleAnimation {
    public record Frame(float frame, float cooldown) { }
    public static Frame sample(float ticks, float swing) {
        float phase = Math.floorMod((long) Math.floor(ticks), 300);
        float frame = phase < 18 ? 75 + phase : Math.floorMod((long) Math.floor(ticks), 64);
        return new Frame(frame, swing > 0 && swing < 1 ? 1 - swing : 0);
    }
    public static final class Playback {
        private float start = Float.NaN;
        private boolean held;
        private float finish;
        public Frame sample(float ticks, boolean mining) { return sample(ticks, mining, 10); }
        public Frame sample(float ticks, boolean mining, int frames) {
            frames = Math.max(1, frames);
            if (mining && (!held && (!Float.isFinite(start) || ticks >= finish))) { start = ticks; }
            if (Float.isFinite(start) && ticks < start) { reset(); if (mining) { start = ticks; } }
            if (mining && Float.isFinite(start)) {
                finish = start + ((float) Math.floor((ticks - start) / frames) + 1) * frames;
            }
            held = mining;
            if (Float.isFinite(start) && ticks < finish) {
                float phase = (ticks - start) % frames;
                
                
                return new Frame(64, Math.max(0.0001f, 1 - phase / frames));
            }
            return CisailleAnimation.sample(ticks, 0);
        }
        public void reset() { start = Float.NaN; finish = 0; held = false; }
    }
}
