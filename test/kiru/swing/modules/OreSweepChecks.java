package kiru.swing.modules;

import com.google.gson.Gson;
import java.util.HashSet;
import java.util.Set;
import kiru.swing.modules.mining.MiningAim;
import kiru.swing.modules.mining.SweepMotion;
import kiru.swing.modules.mining.SweepPilot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class OreSweepChecks {
    private static final Vec3 ORIGIN = new Vec3(.5, 64.5, .5);
    private static void check(boolean ok, String message) { if (!ok) throw new AssertionError(message); }

    /** Deterministic test gallery. The ray test uses block bounds, not the pilot's chosen aim point. */
    private static final class Tunnel implements SweepPilot.View {
        final Set<BlockPos> targets = new HashSet<>(), solids = new HashSet<>(), hidden = new HashSet<>();
        final SweepPilot pilot;
        Vec3 eye = ORIGIN, velocity = Vec3.ZERO;
        float yaw, pitch;
        int reads, maxReads, rays, ticks, end = 22;
        int lastJump = -10, vertical;
        boolean loaded = true;
        int unloadedFrom = Integer.MAX_VALUE;
        double reach = 13;
        Tunnel(int radius) { this(radius, Direction.SOUTH); }
        Tunnel(int radius, Direction heading) { this(radius, heading, false); }
        Tunnel(int radius, Direction heading, boolean hook) { pilot = new SweepPilot(this, eye, heading, radius, hook); }
        @Override public boolean loaded(BlockPos pos) { return loaded && pos.getZ() < unloadedFrom; }
        @Override public boolean selected(BlockPos pos) { reads++; return targets.contains(pos); }
        @Override public boolean exposed(BlockPos pos) { return !hidden.contains(pos); }
        @Override public boolean visible(BlockPos pos, Vec3 point) {
            rays++;
            return pos.equals(hit(point));
        }
        BlockPos hit(Vec3 point) {
            double nearest = Double.POSITIVE_INFINITY;
            BlockPos hit = null;
            for (var blocks : java.util.List.of(targets, solids)) for (BlockPos pos : blocks) {
                var clip = new AABB(pos).clip(eye,point);
                if (clip.isEmpty()) continue;
                double dist = clip.get().distanceToSqr(eye);
                if (dist < nearest) { nearest = dist; hit = pos; }
            }
            return hit;
        }
        @Override public boolean clear(Vec3 offset, Vec3 travel) {
            var box = new AABB(eye.x-.3, eye.y-1.62, eye.z-.3, eye.x+.3, eye.y+.18, eye.z+.3)
                    .move(offset).expandTowards(travel);
            if (box.maxZ >= end) return false;
            for (BlockPos pos : solids) if (box.intersects(new AABB(pos))) return false;
            for (BlockPos pos : targets) if (box.intersects(new AABB(pos))) return false;
            return true;
        }
        boolean tick() {
            reads = 0;
            ticks++;
            boolean running = pilot.tick(eye, velocity, yaw, pitch, reach, .05);
            maxReads = Math.max(reads, maxReads);
            if (!running) return false;
            var input = pilot.motion();
            check(Math.abs(input.yaw-yaw) <= 15.01 && Math.abs(input.pitch-pitch) <= 11.01, "View snapped");
            yaw = input.yaw;
            pitch = input.pitch;
            if (input.vertical == 1 && vertical != 1) {
                check(ticks-lastJump >= 8, "Double jump disabled flight");
                lastJump = ticks;
            }
            vertical = input.vertical;
            return true;
        }
        void move() {
            var input = pilot.motion().movement;
            double angle = Math.toRadians(yaw), sin = Math.sin(angle), cos = Math.cos(angle);
            check(Math.hypot(input.x,input.y) <= 1.00001, "Flight exceeded normal input");
            var step = velocity.add(.05*(input.x*cos-input.y*sin), .15*vertical, .05*(input.x*sin+input.y*cos));
            check(clear(Vec3.ZERO, step), "Flight path enters a wall at " + eye);
            eye = eye.add(step);
            velocity = step.multiply(.91,.6,.91);
        }
        BlockPos attack() {
            if (!pilot.attacking()) return null;
            var hit = hit(eye.add(Vec3.directionFromRotation(pitch, yaw).scale(reach)));
            if (hit == null || !hit.equals(pilot.target())) return null;
            check(targets.contains(hit), "Hit unselected block");
            pilot.attempt(hit);
            return hit;
        }
        void clear(BlockPos pos) {
            targets.remove(pos);
            pilot.update(pos, true);
            pilot.update(pos, true);
        }
    }

    private static void confirmation() {
        var ore = new BlockPos(0,64,3);
        var t = new Tunnel(12);
        t.targets.add(ore);
        for (int i=0; i<10 && t.tick(); i++) if (t.attack()!=null) break;
        check(ore.equals(t.pilot.target()), "Failed to target ore");
        t.targets.remove(ore);
        t.pilot.update(ore.above(),true);
        for (int i=0;i<8;i++) check(t.tick() && t.pilot.confirmed()==0 && t.pilot.target()!=null,"Counted local prediction or another block");
        t.pilot.update(ore,true);
        t.pilot.update(ore,false);
        t.targets.add(ore);
        check(t.tick() && t.pilot.confirmed()==0 && t.attack()!=null, "Server correction lost the target");
        t.clear(ore);
        for(int i=0;i<5;i++) check(t.tick(),"Stopped after confirmation");
        check(t.pilot.confirmed()==1 && t.pilot.target()==null,"Confirmation was lost or counted twice");

        var denied = new Tunnel(12);
        denied.targets.add(ore);
        int attempts = 0, gaps = 0;
        var good = new BlockPos(3,64,5);
        denied.targets.add(good);
        for(int i=0;i<300 && denied.tick();i++) {
            if (good.equals(denied.pilot.target()) && good.equals(denied.attack())) {
                denied.clear(good);
                continue;
            }
            if(denied.attack()!=null) attempts++;
            else if(attempts>0) gaps++;
        }
        check(attempts>60 && gaps>=8 && denied.pilot.confirmed()==1 && denied.pilot.unresolved()==1,
                "Failed target prevented collection or was counted " + attempts + " " + denied.pilot.status());

        var ghost = new Tunnel(12);
        ghost.targets.add(ore);
        ghost.targets.add(good);
        for(int i=0;i<150 && ghost.tick();i++) {
            var hit = ghost.attack();
            if (ore.equals(hit)) ghost.targets.remove(ore);
            if (good.equals(hit)) ghost.clear(good);
            ghost.move();
        }
        check(ghost.eye.z>15 && ghost.pilot.unresolved()==1 && ghost.pilot.confirmed()==1, "Missing server acknowledgement");
    }

    private static void route(double reach) {
        var t = new Tunnel(12);
        t.reach = reach;
        var first = new BlockPos(5,64,2);
        var covered = first.east();
        var out = new BlockPos(13,64,7);
        var behindWall = new BlockPos(0,64,24);
        t.targets.addAll(Set.of(first,covered,new BlockPos(-7,68,6),new BlockPos(1,73,9),new BlockPos(-4,58,14),
                new BlockPos(7,66,19),out,behindWall));
        t.hidden.add(covered);
        t.solids.add(new BlockPos(0,64,11));
        for(int x=-14;x<=14;x++) for(int y=52;y<=76;y++) t.solids.add(new BlockPos(x,y,22));
        double maxX=0;
        while(t.ticks<800 && t.tick()) {
            var hit = t.attack();
            if(hit!=null) {
                check(!hit.equals(out) && !hit.equals(behindWall), "Selected through a wall or outside radius");
                if(hit.equals(first)) t.hidden.clear();
                t.clear(hit);
            }
            t.move();
            maxX=Math.max(maxX, Math.abs(t.eye.x-.5));
        }
        String report="reach="+reach+" ticks="+t.ticks+" confirmed="+t.pilot.confirmed()+" remaining="+t.targets+" status="+t.pilot.status()+" eye="+t.eye;
        check(t.pilot.confirmed()==6 && t.targets.equals(Set.of(out,behindWall)), report);
        check(t.pilot.status().contains("Fin de galerie") && t.eye.z>19 && Math.abs(t.eye.x-.5)<.65, report);
        check(t.maxReads <= 25*25 + 20,"Scanned more than a single plane in one tick");
        if(reach>12) check(maxX<2, "Unnecessary detour with extended reach");
        else check(maxX>1.8,"Short reach should approach walls");
        System.out.println("SWEEP_SIM "+report);
    }

    private static void headings() {
        for (var direction : java.util.List.of(Direction.SOUTH, Direction.WEST, Direction.NORTH, Direction.EAST)) {
            var t = new Tunnel(8, direction);
            int dx = direction.getStepX(), dz = direction.getStepZ();
            t.yaw = (float)Math.toDegrees(Math.atan2(-dx, dz));
            t.targets.add(new BlockPos(4*dx + 3*dz, 65, 4*dz - 3*dx));
            while (t.ticks < 55 && t.tick()) {
                var hit = t.attack();
                if (hit != null) t.clear(hit);
                t.move();
            }
            var displacement = t.eye.subtract(ORIGIN);
            check(t.pilot.confirmed()==1 && displacement.x*dx + displacement.z*dz > 9 &&
                    Math.abs(displacement.x*dz-displacement.z*dx) < .3, "Lost heading " + direction);
        }
    }

    private static void stress(boolean obstacles) {
        var random = new java.util.Random(559876);
        int confirmed = 0;
        for (double reach : new double[]{4.5, 13}) {
            for (int i=0; i<60; i++) {
                var t = new Tunnel(12);
                t.reach = reach;
                t.end = 45;
                if (obstacles) {
                    t.solids.add(new BlockPos(0,64,10));
                    t.solids.add(new BlockPos(0,65,21));
                    t.solids.add(new BlockPos(0,63,33));
                }
                t.yaw = random.nextFloat(-40f,40f);
                t.pitch = random.nextFloat(-28f,28f);
                while (t.targets.size() < 15) {
                    int side = random.nextInt(-11,12), height = random.nextInt(-10,11);
                    int distance = side*side + height*height;
                    if (distance < 18 || distance > 142) continue;
                    t.targets.add(new BlockPos(side,64+height,random.nextInt(0,44)));
                }
                BlockPos pending = null;
                int delay = 0, hits = 0;
                while (t.ticks < 2200 && t.tick()) {
                    if (pending != null && --delay == 0) {
                        t.pilot.update(pending,true);
                        pending = null;
                    }
                    var hit = t.attack();
                    if (hit != null && ++hits >= 3) {
                        check(pending == null, "Switched before confirmation");
                        t.targets.remove(hit);
                        pending = hit;
                        delay = 1 + random.nextInt(5);
                        hits = 0;
                    }
                    t.move();
                }
                check(t.pilot.confirmed()==15 && t.eye.z>41 && t.ticks<2200 && t.maxReads<=645,
                        "Course " + i + " reach=" + reach + " " + t.pilot.status() + " at " + t.eye + " remaining=" + t.targets);
                confirmed += t.pilot.confirmed();
            }
        }
        System.out.println("SWEEP_STRESS obstacles=" + obstacles + " courses=120 confirmed=" + confirmed);
    }

    private static void dense(double reach, int seed) {
        var t = new Tunnel(16);
        t.reach = reach;
        t.end = 52;
        var random = new java.util.Random(seed);
        // A wide, irregular cylindrical tunnel. Suspended ordinary debris can block the way
        // to the rare ores on the sides, and individual blocks can overlap in projection.
        for(int z=2; z<=50; z++){
            for(int j=0; j<4; j++){
                double angle = random.nextDouble() * 2 * Math.PI;
                double radius = j==0 ? 9+random.nextDouble()*4 : 2.5+random.nextDouble()*8;
                var pos = new BlockPos((int)Math.round(Math.cos(angle)*radius),64+(int)Math.round(Math.sin(angle)*radius),z);
                if (t.targets.contains(pos)||t.solids.contains(pos)) continue;
                if(j==0 || j==1 && z%2==0) t.targets.add(pos);
                else t.solids.add(pos);
            }
        }
        t.solids.add(new BlockPos(0,64,16));
        t.solids.add(new BlockPos(0,63,30));
        int count = t.targets.size();
        int maxRays = 0;
        while (t.ticks < 5000) {
            t.rays = 0;
            if (!t.tick()) break;
            maxRays = Math.max(maxRays,t.rays);
            var hit = t.attack();
            if (hit != null) t.clear(hit);
            t.move();
        }
        System.out.println("SWEEP_DENSE reach="+reach+" course="+seed+" ticks="+t.ticks);
        check(t.pilot.confirmed()==count && t.targets.isEmpty() && t.eye.z>48 && maxRays<=48 && t.ticks<5000,
                "Dense gallery " + seed + " reach=" + reach + " " + t.pilot.status() + " at " + t.eye + " remaining=" + t.targets);
    }

    private static void layersAndGrapple() {
        check(SweepPilot.cooled(0,1) && !SweepPilot.cooled(1,500_000_000L)
                && SweepPilot.cooled(1,500_000_001L), "Half-second ability cooldown");
        var late = new Tunnel(16);
        var missed = new BlockPos(-5,62,3);
        while (late.ticks < 110 && late.tick()) {
            if (late.ticks == 9) late.targets.add(missed);
            var hit = late.attack();
            if (hit != null) late.clear(hit);
            late.move();
        }
        check(late.pilot.confirmed()==1, "Second pass missed a newly exposed ore");
        var blocked = new Tunnel(16);
        blocked.targets.add(missed);
        for(int z=-2; z<12; z++) for(int y=59; y<70; y++) blocked.solids.add(new BlockPos(-3,y,z));
        var beyond = new BlockPos(3,64,17);
        blocked.targets.add(beyond);
        while (blocked.ticks < 180 && blocked.tick()) {
            var hit = blocked.attack();
            if (hit != null) blocked.clear(hit);
            blocked.move();
        }
        check(blocked.pilot.unresolved()==1 && !blocked.targets.contains(beyond) && blocked.eye.z > 17,
                "Occluded ore stopped gallery " + blocked.eye + " " + blocked.pilot.status());
        var failed = new Tunnel(16, Direction.SOUTH, true);
        var rejected = new BlockPos(0,64,3);
        failed.targets.add(rejected);
        failed.targets.add(new BlockPos(4,64,6));
        int failures = 0;
        while (failed.ticks < 120 && failed.tick()) {
            if (failed.pilot.attacking()) {
                if (rejected.equals(failed.pilot.target())) {
                    failed.pilot.failedCast();
                    failures++;
                } else {
                    var hit = failed.attack();
                    if (hit != null) failed.clear(hit);
                }
            }
            failed.move();
        }
        check(failures > 0 && failures <= 2 && failed.pilot.confirmed()==1 && failed.pilot.unresolved()==1,
                "Ineffective grapple blocked next ore");
        for (boolean grapple : new boolean[]{true, false}) {
            var bridge = new Tunnel(16, Direction.SOUTH, grapple);
            for (int x=-4; x<=4; x++) bridge.solids.add(new BlockPos(x,63,5));
            bridge.targets.add(new BlockPos(2,64,16));
            while (bridge.ticks < 175 && bridge.tick()) {
                var hit = bridge.attack();
                if (hit != null) bridge.clear(hit);
                bridge.move();
            }
            check(bridge.eye.z > 17 && bridge.pilot.confirmed()==1,
                    "Vertical bypass " + bridge.eye + " " + bridge.pilot.status());
        }
        System.out.println("SWEEP_RECOVERY_PASSED occlusion, failed casts and vertical bypass");
        var hook = new Tunnel(16, Direction.SOUTH, true);
        hook.reach=15;
        var first = new BlockPos(0,64,7);
        var second = new BlockPos(4,64,9);
        hook.targets.add(first);
        hook.targets.add(second);
        long last = 0;
        while (hook.ticks < 140 && hook.tick()) {
            long now = hook.ticks * 50_000_000L;
            var hit = hook.hit(hook.eye.add(Vec3.directionFromRotation(hook.pitch,hook.yaw).scale(hook.reach)));
            if (hook.pilot.attacking() && hit != null && hit.equals(hook.pilot.target()) && SweepPilot.cooled(last,now)) {
                hook.pilot.cast(hit);
                last = now;
                hook.clear(hit);
                if (hit.equals(first)) hook.eye = hook.eye.add(0,0,6);
            }
            hook.move();
        }
        check(hook.pilot.confirmed()==2, "Lost a target after the grapple pull");
        System.out.println("SWEEP_LAYER_PASSED second pass, blocked layer, pull, cooldown");
    }

    private static void grappleRoute() {
        var t = new Tunnel(16, Direction.SOUTH, true);
        t.reach = 15;
        t.end = 38;
        for (int z=3; z<=30; z+=3) {
            t.targets.add(new BlockPos(-6,64+z%5,z));
            t.targets.add(new BlockPos(7,61+z%4,z));
            t.targets.add(new BlockPos(2,72,z));
        }
        long last = 0;
        BlockPos pending = null;
        int response = 0;
        while (t.ticks < 1100 && t.tick()) {
            if (pending != null) {
                check(!t.pilot.attacking(), "Acted before confirmation");
                if (t.ticks >= response) {
                    t.pilot.update(pending, true);
                    pending = null;
                }
            }
            long now = t.ticks * 50_000_000L;
            if (t.pilot.attacking() && SweepPilot.cooled(last, now)) {
                var pos = t.hit(t.eye.add(Vec3.directionFromRotation(t.pitch,t.yaw).scale(t.reach)));
                if (pos != null && pos.equals(t.pilot.target())) {
                    t.pilot.cast(pos);
                    t.targets.remove(pos);
                    pending = pos;
                    last = now;
                    response = t.ticks + 3;
                    // Vary the pull length so a predicted landing is never authoritative.
                    t.eye = t.eye.lerp(Vec3.atCenterOf(pos), t.ticks%2==0 ? .45 : .7);
                    t.velocity = Vec3.ZERO;
                }
            }
            t.move();
        }
        check(t.pilot.confirmed()==30 && t.targets.isEmpty() && t.eye.z>34,
                "Grapple route " + t.pilot.status() + " left " + t.targets);
        System.out.println("SWEEP_GRAPPLE_ROUTE ticks="+t.ticks+" confirmed="+t.pilot.confirmed());
    }

    private static void closeRange() {
        var t = new Tunnel(16, Direction.SOUTH, true);
        var ore = new BlockPos(0,64,3);
        t.targets.add(ore);
        for (int i=0; i<10 && t.tick(); i++) if (t.pilot.attacking()) break;
        check(ore.equals(t.pilot.target()), "Missing grapple target");
        var near = new AABB(.2,63,.41,.8,64.8,2.01);
        var boundary = new AABB(.2,63,1.4,.8,64.8,2);
        check(!t.pilot.usePickaxe(boundary), "Exactly one block should allow grapple");
        check(t.pilot.usePickaxe(new AABB(.2,65,3.2,.8,66.8,3.8)), "Standing on ore");
        t.pilot.cast(ore);
        check(!t.pilot.usePickaxe(boundary), "Cast locked pickaxe mode");
        t.eye = new Vec3(.5,64.5,1.71);
        check(t.tick() && !SweepPilot.cooled(1,50_000_001) && t.pilot.usePickaxe(near), "Close after pull");
        check(ore.equals(t.attack()) && t.pilot.usePickaxe(boundary), "Interrupted close break");
        t.clear(ore);
        var next = new BlockPos(0,64,7);
        t.targets.add(next);
        for (int i=0; i<16 && t.tick(); i++) if (next.equals(t.pilot.target())) break;
        check(t.pilot.confirmed()==1 && next.equals(t.pilot.target()) && !t.pilot.usePickaxe(near), "Grapple did not resume");
        System.out.println("SWEEP_CLOSE_PASSED boundary, underfoot, cooldown, drift and resume");
    }

    private static void recovery() {
        var first = new BlockPos(0,64,3);
        var second = new BlockPos(3,64,6);
        var fallback = new Tunnel(12,Direction.SOUTH,true);
        fallback.targets.add(first);
        fallback.targets.add(second);
        int casts = 0;
        for (int i=0;i<60 && fallback.tick();i++) {
            if (!fallback.pilot.attacking()) continue;
            if (second.equals(fallback.pilot.target())) break;
            if (casts == 0 || i == 16) {
                fallback.pilot.cast(first);
                casts++;
            }
            if (fallback.pilot.tryNormalBreak()) {
                check(i>=26 && first.equals(fallback.attack()),"Premature fallback");
                fallback.clear(first);
            }
        }
        check(fallback.pilot.confirmed()==1 && !fallback.pilot.tryNormalBreak()
                && second.equals(fallback.pilot.target()),"Hook fallback did not reset");
        var partial = new Tunnel(12);
        partial.targets.add(first);
        partial.targets.add(second);
        partial.unloadedFrom = 4;
        while (partial.ticks<160 && partial.tick()) {
            if (partial.ticks == 35) {
                check(partial.pilot.confirmed()==1 && partial.eye.z < 3, "Scan stalled a loaded target");
                partial.unloadedFrom = Integer.MAX_VALUE;
            }
            if (partial.ticks > 10) {
                var hit = partial.attack();
                if (hit != null) partial.clear(hit);
            }
            partial.move();
        }
        check(partial.pilot.confirmed()==2 && partial.eye.z>17,"Failed to resume scan");
        for (boolean restore : new boolean[]{false,true}) {
            var t = new Tunnel(12);
            t.targets.add(first);
            t.targets.add(second);
            int sent = -1;
            while (t.ticks < 170 && t.tick()) {
                if (sent > 0 && t.ticks == sent + 28) {
                    if (restore) t.targets.add(first);
                    t.pilot.update(first,!restore);
                    t.pilot.update(first,!restore);
                }
                var hit = t.attack();
                if (first.equals(hit) && sent < 0) {
                    sent = t.ticks;
                    t.targets.remove(first);
                } else if (hit != null) t.clear(hit);
                t.move();
            }
            check(t.pilot.confirmed()==2 && t.pilot.unresolved()==0 && t.targets.isEmpty(),
                    "Late update restore=" + restore + " confirmed=" + t.pilot.confirmed() + " left=" + t.targets);
        }
        for (boolean hook : new boolean[]{false,true}) {
            var t = new Tunnel(12,Direction.SOUTH,hook);
            for (int i=-4;i<=4;i++) {
                t.solids.add(new BlockPos(i,63,6));
                t.solids.add(new BlockPos(0,64+i,6));
            }
            t.targets.add(new BlockPos(2,66,16));
            while (t.ticks<200 && t.tick()) {
                var hit = t.attack();
                if (hit != null) t.clear(hit);
                t.move();
            }
            check(t.eye.z>17 && t.pilot.confirmed()==1, "Diagonal gap " + t.eye + " " + t.pilot.status());
        }
        System.out.println("SWEEP_RECOVERY_ADVANCED_PASSED delayed break, rollback and diagonal opening");
    }

    public static void main(String[] args) {
        recovery();
        closeRange();
        grappleRoute();
        layersAndGrapple();
        var settings = new OreSweepSettings();
        check(settings.selected.isEmpty(), "Should require explicit selection");
        settings.selected.addAll(Set.of("model:minerite:celeste","block:minecraft:gold_ore","invalid"));
        settings.radius = 42;
        var copy = new Gson().fromJson(new Gson().toJson(settings),OreSweepSettings.class);
        copy.sanitize();
        check(copy.selected.size()==2 && copy.radius==16, "Ore settings did not round-trip");
        var turn = new SweepMotion();
        turn.look(179,0,Vec3.directionFromRotation(0,-179));
        check(turn.yaw>179 && Math.abs(MiningAim.wrap(turn.yaw+179))<2, "Long turn across 180 degrees");
        var loading = new Tunnel(12);
        loading.loaded = false;
        while(loading.ticks<90 && loading.tick()) check(loading.reads==0 && loading.pilot.motion().movement.length()==0,"Read or entered unloaded chunk");
        check(loading.pilot.status().contains("non chargée"),"No timeout for unloaded terrain");
        confirmation();
        var glide = new Tunnel(16);
        var vein = new BlockPos(2, 64, 6);
        glide.targets.add(vein);
        boolean movingHit = false;
        while (glide.ticks < 40 && glide.tick()) {
            if (glide.attack() != null) {
                movingHit = glide.velocity.horizontalDistanceSqr() > .001 && glide.pilot.motion().movement.length() > 0;
                break;
            }
            glide.move();
        }
        check(movingHit, "Should keep flying while mining a reachable vein on a clear path");
        headings();
        route(13);
        route(4.5);
        stress(false);
        stress(true);
        for (double reach : new double[]{13,4.5}) for(int seed=1;seed<=6;seed++) dense(reach,seed);
        System.out.println("SWEEP_DENSE_PASSED 12 courses with suspended ores and obstructions, 2 reach settings");
        var empty = new Tunnel(16);
        empty.end=102;
        while(empty.ticks<500 && empty.tick()) empty.move();
        check(empty.eye.z > 99 && empty.maxReads<=1089 && empty.rays==0,"Empty tunnel scan cost or cruise speed");
        System.out.println("ORE_SWEEP_CHECKS_PASSED empty100Ticks="+empty.ticks+" maxReads="+empty.maxReads+" rays="+empty.rays);
    }
}
