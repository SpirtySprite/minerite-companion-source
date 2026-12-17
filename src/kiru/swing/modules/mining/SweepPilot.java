package kiru.swing.modules.mining;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** One flight, anchored on the original tunnel axis even while looking at a side wall. */
public final class SweepPilot {
    public interface View {
        boolean loaded(BlockPos pos);
        boolean selected(BlockPos pos);
        boolean exposed(BlockPos pos);
        boolean visible(BlockPos pos, Vec3 point);
        boolean clear(Vec3 offset, Vec3 travel);
        default boolean scanColumn(BlockPos.MutableBlockPos pos, int bottom, int top, List<BlockPos> ores) {
            if (!loaded(pos)) return false;
            for (int y = bottom; y <= top; y++) {
                pos.setY(y);
                if (selected(pos) && exposed(pos)) ores.add(pos.immutable());
            }
            return true;
        }
    }

    private static final int AHEAD = 8, BEHIND = 6, CANDIDATES_PER_TICK = 12;
    private static final int ATTEMPT_TICKS = 60;
    private static final Direction[] FACES = Direction.values();
    private final Vec3 origin, forward, sideways;
    private final BlockPos start;
    private final int radius, dx, dz;
    private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
    private final ArrayList<BlockPos> ores = new ArrayList<>();
    private final HashMap<BlockPos, Integer> retryAt = new HashMap<>();
    private final HashMap<BlockPos, Integer> awaiting = new HashMap<>();
    private int ticks, missed, retryScan;
    private boolean searchWide;
    private final View view;
    private final Comparator<BlockPos> priority = Comparator.comparingDouble(this::score);
    private final boolean grapple;
    private final Route route = new Route();
    private final SweepMotion motion = new SweepMotion();
    private int frontier = -1, station, checked, confirmed, unloaded, stagnant, waiting, age;
    private int held, casts;
    private int verifyDepth = -1, pullTicks, lookAround;
    private BlockPos blocked;
    private final ArrayList<BlockPos> refreshed = new ArrayList<>();
    private boolean accepted, attacking, miningClose;
    private Vec3 eye, gaze, previous, progress, bypass = Vec3.ZERO, detour;
    private double bypassEnd, reach;
    private BlockPos target;
    private String status = "Repérage";

    public SweepPilot(View view, Vec3 origin, Direction heading, int radius) {
        this(view, origin, heading, radius, false);
    }

    public SweepPilot(View view, Vec3 origin, Direction heading, int radius, boolean grapple) {
        this.grapple = grapple;
        this.view = view;
        this.origin = origin;
        this.radius = radius;
        start = BlockPos.containing(origin);
        dx = heading.getStepX();
        dz = heading.getStepZ();
        forward = new Vec3(dx, 0, dz);
        sideways = new Vec3(dz, 0, -dx);
        previous = progress = origin;
    }

    public SweepMotion motion() { return motion; }
    public BlockPos target() { return target; }
    public int confirmed() { return confirmed; }
    public int unresolved() { return missed + retryAt.size(); }
    public String status() { return status; }
    public boolean attacking() { return attacking; }

    // Measure the empty gap between the player's body and the cube, including underfoot.
    public boolean usePickaxe(AABB body) {
        if (!grapple) return true;
        if (target == null) return false;
        double x = Math.max(0, Math.max(target.getX() - body.maxX, body.minX - target.getX() - 1));
        double y = Math.max(0, Math.max(target.getY() - body.maxY, body.minY - target.getY() - 1));
        double z = Math.max(0, Math.max(target.getZ() - body.maxZ, body.minZ - target.getZ() - 1));
        double gapSquared = x*x + y*y + z*z;
        // Allow a little drift while mining, but recover if a delayed pull moves us away.
        if (gapSquared >= 2.25) miningClose = false;
        return miningClose || gapSquared < 1;
    }

    public void attempt(BlockPos pos) {
        if (attacking && pos.equals(target)) {
            held++;
            miningClose = true; // Finish the break even if momentum carries us past the threshold.
        }
    }

    public static boolean cooled(long last, long now) {
        return last == 0 || now - last >= 500_000_000L;
    }

    public void cast(BlockPos pos) {
        if (!attacking || !pos.equals(target)) return;
        casts++;
        held++;
        pullTicks = 10;
    }

    public boolean tryNormalBreak() { return casts >= 2 && pullTicks == 0; }
    public boolean castsExhausted() { return casts >= 3; }

    public boolean tracks(BlockPos pos) {
        return pos.equals(target) || (!awaiting.isEmpty() && awaiting.containsKey(pos));
    }

    public void update(BlockPos pos, boolean removed) {
        if (held > 0 && pos.equals(target)) {
            accepted = removed;
        } else if (!awaiting.isEmpty() && awaiting.remove(pos) != null) {
            if (removed) {
                confirmed++;
                retryAt.remove(pos);
                ores.remove(pos);
                revealNeighbours(pos);
            } else if (!ores.contains(pos)) {
                ores.add(pos.immutable());
            }
            checked = 0;
        }
    }

    private int depth(BlockPos pos) {
        return (pos.getX() - start.getX()) * dx + (pos.getZ() - start.getZ()) * dz;
    }

    private double along(Vec3 point) {
        return (point.x - origin.x) * dx + (point.z - origin.z) * dz;
    }

    // Spend the single-plane budget on either discovery or a second pass after crossing.
    private boolean scanPlane(boolean verify) {
        int plane = verify ? verifyDepth : frontier;
        int cx = start.getX() + plane * dx, cz = start.getZ() + plane * dz;
        refreshed.clear();
        for (int side = -radius; side <= radius; side++) {
            int x = cx + side * dz, z = cz - side * dx;
            if (!view.scanColumn(cursor.set(x, start.getY(), z), start.getY() - radius, start.getY() + radius, refreshed)) {
                return false;
            }
        }
        if (verify) {
            ores.removeIf(pos -> depth(pos) == plane);
            checked = 0;
            verifyDepth++;
        } else frontier++;
        ores.addAll(refreshed);
        return true;
    }

    private double score(BlockPos pos) {
        double x = pos.getX() + .5 - eye.x, y = pos.getY() + .5 - eye.y, z = pos.getZ() + .5 - eye.z;
        double distance = Math.sqrt(x*x + y*y + z*z);
        double turn = 1 - (gaze.x * x + gaze.y * y + gaze.z * z) / Math.max(.01, distance);
        return (depth(pos) - station) * 1.4 + distance * .25 + turn * 6 + Math.max(0, distance - reach) * (reach < 7 ? 2 : 1);
    }

    // Replan after each confirmation using the real eye position. Only the first action
    // is committed, so a shorter pull or an area break cannot leave a stale itinerary.
    private final class Route {
        static final int LIMIT = 5;
        final BlockPos[] blocks = new BlockPos[LIMIT];
        final Vec3[] points = new Vec3[LIMIT];
        final double[][] cost = new double[LIMIT][LIMIT];
        BlockPos next;
        int size;

        private double leg(Vec3 from, Vec3 facing, int to) {
            Vec3 delta = points[to].subtract(from);
            double distance = delta.length();
            double yaw = Math.abs(MiningAim.wrap((float)Math.toDegrees(
                    Math.atan2(delta.x, delta.z) - Math.atan2(facing.x, facing.z))));
            double pitch = Math.abs(Math.toDegrees(Math.atan2(delta.y, delta.horizontalDistance())
                    - Math.atan2(facing.y, facing.horizontalDistance())));
            double turn = Math.max(yaw / 15, pitch / 11);
            double flight = Math.max(0, distance - reach) / .4;
            // During a hook cooldown many turns have the same time cost. Prefer the
            // shortest camera path instead of spending that time looking across the room.
            return Math.max(grapple ? Math.max(10, turn) : turn, flight) + (grapple ? 2 : .18) * turn + .15 * flight;
        }

        private double tail(int from, int mask) {
            if (mask == 0) return 0;
            double best = Double.POSITIVE_INFINITY;
            for (int bits = mask; bits != 0; bits &= bits - 1) {
                int i = Integer.numberOfTrailingZeros(bits);
                best = Math.min(best, cost[from][i] + .78 * tail(i, mask ^ (1 << i)));
            }
            return best;
        }

        int first() {
            next = null;
            if (size == 1) return 0;
            int mask = (1 << size) - 1;
            for (int i = 0; i < size; i++) {
                Vec3 direction = points[i].subtract(eye);
                double distance = direction.length();
                // Model a partial pull. The next decision always uses measured displacement.
                double standOff = grapple ? distance * .6 : reach - .35;
                Vec3 landing = eye.add(direction.scale(Math.max(0, distance - standOff) / Math.max(.01, distance)));
                for (int j = 0; j < size; j++) if (i != j)
                    cost[i][j] = leg(landing, direction, j);
            }
            int choice = 0;
            double best = Double.POSITIVE_INFINITY;
            for (int i = 0; i < size; i++) {
                int depth = depth(blocks[i]) - station;
                double value = leg(eye, gaze, i) + .78 * tail(i, mask ^ (1 << i))
                        + depth * .7 + Math.min(0, depth + 1) * 3
                        + (reach < 7 ? .8 * score(blocks[i]) : 0);
                if (value < best) { best = value; choice = i; }
            }
            int remaining = mask ^ (1 << choice);
            best = Double.POSITIVE_INFINITY;
            for (int j = 0; j < size; j++) if (j != choice) {
                double value = cost[choice][j] + .78 * tail(j, remaining ^ (1 << j));
                if (value < best) { best = value; next = blocks[j]; }
            }
            return choice;
        }
    }

    private Vec3 aimPoint(BlockPos pos) {
        var center = Vec3.atCenterOf(pos);
        if (view.visible(pos, center)) return center;
        // A neighbouring block can hide the centre but leave part of a face open.
        for (var face : FACES) {
            double x = face.getStepX(), y = face.getStepY(), z = face.getStepZ();
            if ((eye.x-center.x)*x + (eye.y-center.y)*y + (eye.z-center.z)*z <= .5) continue;
            var point = center.add(x*.48, y*.48, z*.48);
            if (view.visible(pos, point)) return point;
        }
        return null;
    }

    private void unlock() {
        target = null;
        detour = null;
        casts = held = waiting = age = checked = 0;
        accepted = attacking = miningClose = false;
        stagnant = 0;
    }

    // Keep the first failure eligible for a second approach, even across a plane rescan.
    // A second failure parks this ore until it leaves the local survey window.
    private boolean defer(BlockPos pos, String reason) {
        retryAt.put(pos, retryAt.containsKey(pos) ? Integer.MAX_VALUE : ticks + 16);
        status = reason + " · " + pos.toShortString();
        motion.releaseInput();
        if (pos.equals(target)) unlock();
        blocked = null;
        checked = 0;
        return true;
    }

    public void failedCast() {
        if (target != null) defer(target, "Grappin sans effet");
    }

    private void cleared() {
        retryAt.remove(target);
        ores.remove(target);
        revealNeighbours(target);
        unlock();
    }

    private void revealNeighbours(BlockPos mined) {
        // Include newly revealed neighbours even when their plane is already behind the scanner.
        for (var face : FACES) {
            var adjacent = mined.relative(face);
            int depth = depth(adjacent);
            int side = (adjacent.getX()-start.getX()) * dz - (adjacent.getZ()-start.getZ()) * dx;
            if (depth < Math.max(-1, station-BEHIND) || depth >= frontier || Math.abs(side) > radius
                    || Math.abs(adjacent.getY()-start.getY()) > radius) continue;
            if (view.loaded(adjacent) && view.selected(adjacent) && !ores.contains(adjacent)) ores.add(adjacent);
        }
    }

    public boolean tick(Vec3 eye, Vec3 velocity, float yaw, float pitch, double reach, double speed) {
        ticks++;
        if (!awaiting.isEmpty()) {
            for (var it = awaiting.entrySet().iterator(); it.hasNext();) {
                var entry = it.next();
                if (entry.getValue() <= ticks) it.remove();
            }
        }
        this.eye = eye;
        this.reach = reach;
        attacking = false;
        double allowedStep = pullTicks > 0 ? Math.max(5, reach + 1) : 5;
        if (pullTicks > 0) pullTicks--;
        double stepSquared = previous.distanceToSqr(eye);
        if (stepSquared > allowedStep * allowedStep) return stop("Déplacement inattendu");
        if (stepSquared > 4) {
            // A late pull can land us on the opposite side of the obstacle.
            bypass = Vec3.ZERO;
            detour = null;
            checked = stagnant = 0;
            progress = eye;
        }
        previous = eye;
        if (!Double.isFinite(reach) || reach < 1) return stop("Portée insuffisante");
        boolean verify = target == null && verifyDepth < station && frontier > station + 3
                && (frontier > station + AHEAD || verifyDepth < station - 2);
        boolean stalled = (verify || frontier <= station + AHEAD) && (ticks < retryScan || !scanPlane(verify));
        if (stalled && ticks >= retryScan) retryScan = ticks + 5;
        if ((target != null && !view.loaded(target)) || (stalled && target == null && ores.isEmpty())) {
            status = "Chargement de la galerie";
            motion.fly(Vec3.ZERO, velocity, speed);
            if (++unloaded > 80) return stop("Zone non chargée");
            return true;
        }
        if (!stalled) unloaded = 0;
        Vec3 point = null;
        if (target != null) {
            if (!view.selected(target)) {
                if (held == 0) cleared();
                else if (accepted) {
                    confirmed++;
                    cleared();
                } else {
                    if (++waiting > 10) {
                        awaiting.put(target, ticks + 80);
                        return defer(target, "Casse non confirmée");
                    }
                    status = "Confirmation du serveur";
                    // Begin the turn during network latency. Keep the attack locked out
                    // until confirmation, and return to the original ore on correction.
                    if (!grapple && route.next != null && waiting <= 10 && view.loaded(route.next) && view.selected(route.next)) {
                        var preview = aimPoint(route.next);
                        if (preview != null) motion.look(yaw, pitch, preview.subtract(eye));
                    }
                    motion.fly(Vec3.ZERO, velocity, speed);
                    return true;
                }
            } else {
                waiting = 0;
                if (detour != null && eye.distanceToSqr(detour) < .20) detour = null;
                point = detour != null ? detour : aimPoint(target);
                if (point == null) unlock();
            }
        }
        // Finish a sidestep before pursuing a distant target across the obstruction.
        if (target == null && (bypass == Vec3.ZERO || searchWide) && !ores.isEmpty()) {
            if (checked == 0) {
                gaze = Vec3.directionFromRotation(pitch, yaw);
                ores.sort(priority);
            }
            route.size = 0;
            int budget = CANDIDATES_PER_TICK;
            while (checked < ores.size() && budget-- > 0) {
                var pos = ores.get(checked);
                if (!view.loaded(pos)) { checked++; continue; }
                if (!view.selected(pos)) { ores.remove(checked); continue; }
                checked++;
                if (retryAt.getOrDefault(pos, 0) > ticks) continue;
                // Cruise closer first rather than making long diagonal trips to distant walls.
                int ahead = depth(pos) - station;
                double margin = reach < 7 && ahead <= 6 ? 3 : 0;
                if (!searchWide && ahead > 3 && !eye.closerThan(Vec3.atCenterOf(pos), reach + margin)) continue;
                var candidate = aimPoint(pos);
                if (candidate == null) continue;
                if (stalled && eye.distanceToSqr(candidate) > reach * reach) continue;
                route.blocks[route.size] = pos;
                route.points[route.size++] = candidate;
                if (route.size == Route.LIMIT) break;
            }
            if (route.size > 0) {
                int choice = route.first();
                target = route.blocks[choice];
                awaiting.remove(target);
                searchWide = false;
                point = route.points[choice];
            }
            if (target == null && checked < ores.size()) {
                motion.fly(Vec3.ZERO, velocity, speed);
                return true;
            }
            checked = 0;
        }
        Vec3 travel;
        if (target != null) {
            unloaded = 0;
            if (++age > 120 || (age > 40 && held == 0 && detour == null
                    && point.distanceToSqr(eye) <= reach * reach)) return defer(target, "Cible inaccessible");
            Vec3 delta = point.subtract(eye);
            motion.look(yaw, pitch, delta);
            double distance = delta.length();
            // The centre is inside the block. The near face is reachable before its centre.
            double excess = Math.max(0, distance - reach + (age > 20 && held == 0 ? .35 : -.10));
            travel = excess > 0 ? delta.scale((excess + .4) / distance) : Vec3.ZERO;
            // Keep coasting toward an upcoming vein while turning and mining. Stay inside
            // the surveyed strip and leave enough space to brake before a floating block.
            if (excess == 0 && detour == null && depth(target) > along(eye) + 1
                    && along(eye) < station + 2 && reach > 6 && view.clear(Vec3.ZERO, forward.scale(2.45))) {
                travel = forward.scale(.85);
            }
            if (detour != null) {
                travel = delta;
            } else if (held >= ATTEMPT_TICKS) {
                return defer(target, "Minerai toujours présent");
            }
            attacking = detour == null; // final permission is Minecraft's own fresh crosshair hit
            status = detour != null ? "Contournement" : excess > 0 ? "Approche" : held > 0 ? "Extraction" : "Visée";
        } else {
            if (stalled) {
                status = "Chargement de la galerie";
                motion.fly(Vec3.ZERO, velocity, speed);
                if (++unloaded > 80) return stop("Zone non chargée");
                return true;
            }
            motion.look(yaw, pitch, forward);
            // Classify everything in the braking corridor before deciding to fly around it.
            if (frontier <= station + 3 || verifyDepth < station - 2) {
                motion.fly(Vec3.ZERO, velocity, speed);
                return true;
            }
            // Keep occluded targets in the queue. Try both sides before reporting a blocked layer.
            BlockPos pending = null;
            if (bypass == Vec3.ZERO) for (var ore : ores) {
                if (depth(ore) <= station - 3 && !retryAt.containsKey(ore) && view.selected(ore) && view.exposed(ore)) {
                    pending = ore;
                    break;
                }
            }
            if (pending != null) {
                if (!pending.equals(blocked)) { blocked = pending; lookAround = 0; }
                if (++lookAround > 20) return defer(pending, "Couche incomplète");
                Vec3 offset = origin.add(forward.scale(along(eye))).subtract(eye)
                        .add(sideways.scale(lookAround <= 10 ? 1.6 : -1.6));
                motion.fly(steerClear(offset, velocity), velocity, speed);
                status = "Vérification de la couche";
                return true;
            }
            travel = cruise(velocity);
            if (travel == null) {
                if (frontier <= station + AHEAD || verifyDepth < station || velocity.horizontalDistanceSqr() > .001) {
                    motion.fly(Vec3.ZERO, velocity, speed);
                    return true;
                }
                if (!searchWide && !ores.isEmpty()) {
                    searchWide = true;
                    checked = 0;
                    motion.fly(Vec3.ZERO, velocity, speed);
                    return true;
                }
                for (var ore : ores) {
                    int retry = retryAt.getOrDefault(ore, 0);
                    if (retry > ticks && retry != Integer.MAX_VALUE) {
                        motion.fly(Vec3.ZERO, velocity, speed);
                        return true;
                    }
                }
                for (var ore : ores) {
                    if (depth(ore) <= station + 2 && view.selected(ore) && view.exposed(ore))
                        return stop("Couche incomplète · " + ore.toShortString());
                }
                return stop("Fin de galerie ou passage obstrué");
            }
            searchWide = false;
            status = "Recherche en vol";
        }
        if (travel.lengthSqr() < .09 || eye.distanceToSqr(progress) > .09) {
            progress = eye;
            stagnant = 0;
        } else if (++stagnant > 24) {
            if (target != null) return defer(target, "Passage bloqué");
            if (stagnant > 48) return stop("Passage bloqué");
            searchWide = true;
        }
        if (stagnant == 5 && target != null && detour == null) {
            detour = sidestep(travel);
            if (detour != null) {
                travel = detour.subtract(eye);
                attacking = false;
            }
        }
        boolean cruising = target == null && bypass == Vec3.ZERO && ores.isEmpty()
                && travel.dot(forward) > 2 && view.clear(Vec3.ZERO, forward.scale(5));
        motion.fly(stalled ? Vec3.ZERO : target == null ? travel : steerClear(travel, velocity), velocity, speed, cruising);
        return true;
    }

    // A solid between two veins may require a temporary step perpendicular to the approach.
    private Vec3 sidestep(Vec3 travel) {
        Vec3 next = travel.normalize().scale(2.6);
        for (var face : FACES) {
            if (face.getAxis().isVertical()) continue;
            Vec3 offset = new Vec3(face.getStepX() * 1.6, 0, face.getStepZ() * 1.6);
            if (Math.abs(offset.dot(next)) < 3 && view.clear(Vec3.ZERO, offset) && view.clear(offset, next))
                return eye.add(offset);
        }
        return null;
    }

    // Include the braking distance on the old heading when switching to a new vein.
    private boolean corridor(Vec3 delta, Vec3 drift) {
        double x = Math.min(0, Math.min(delta.x, drift.x));
        double y = Math.min(0, Math.min(delta.y, drift.y));
        double z = Math.min(0, Math.min(delta.z, drift.z));
        return view.clear(new Vec3(x, y, z), new Vec3(Math.max(0, Math.max(delta.x, drift.x)) - x,
                Math.max(0, Math.max(delta.y, drift.y)) - y, Math.max(0, Math.max(delta.z, drift.z)) - z));
    }

    // The eye ray can pass just above a block that would catch the player's feet.
    // Brake on the obstructed axis and slide along the free one until the whole body fits.
    private Vec3 steerClear(Vec3 travel, Vec3 velocity) {
        if (travel.lengthSqr() < .01) return travel;
        double x = Math.clamp(travel.x + velocity.x * 4, -1.85, 1.85);
        double y = Math.clamp(travel.y + velocity.y * 2.5, -.95, .95);
        double z = Math.clamp(travel.z + velocity.z * 4, -1.85, 1.85);
        var drift = velocity.multiply(3.6, 2.5, 3.6);
        if (corridor(new Vec3(x, y, z), drift)) return travel;
        if (x*x + z*z > .01 && corridor(new Vec3(x, 0, z), drift)) return new Vec3(travel.x, 0, travel.z);
        if (Math.abs(y) > .26 && corridor(new Vec3(0, y, 0), drift)) return new Vec3(0, travel.y, 0);
        if (Math.abs(x) > .1 && corridor(new Vec3(x, 0, 0), drift)) return new Vec3(travel.x, 0, 0);
        if (Math.abs(z) > .1 && corridor(new Vec3(0, 0, z), drift)) return new Vec3(0, 0, travel.z);
        return Vec3.ZERO;
    }

    private Vec3 cruise(Vec3 velocity) {
        double depth = along(eye);
        int next = (int)Math.floor(depth);
        if (next > station) {
            // A hook pull must not skip the slices between the old and new positions.
            station = Math.min(next, frontier - 1);
            if (!retryAt.isEmpty()) {
                for (var it = retryAt.keySet().iterator(); it.hasNext();) {
                    var pos = it.next();
                    if (depth(pos) < station - BEHIND && !awaiting.containsKey(pos)) {
                        missed++;
                        ores.remove(pos);
                        it.remove();
                    }
                }
            }
        }
        if (depth >= bypassEnd) bypass = Vec3.ZERO;
        Vec3 center = origin.add(forward.scale(depth)).add(bypass).subtract(eye);
        if (center.lengthSqr() > .09) {
            Vec3 correction = steerClear(center, velocity);
            if (correction.lengthSqr() > .09) return correction;
            // Brake lateral drift before accelerating along the edge of a floating block.
            if (Math.abs(velocity.dot(sideways)) > .08) return Vec3.ZERO;
        }
        var ahead = forward.scale(2.45);
        if (view.clear(Vec3.ZERO, ahead)) {
            if (center.lengthSqr() <= .09 && center.lengthSqr() > .0001 && view.clear(Vec3.ZERO, ahead.add(center)))
                return ahead.add(center);
            return ahead;
        }
        // A floating unselected ore can sit on the flight line. Move around it without mining it.
        for (int i = 0; i < 12; i++) {
            double sign = (i & 1) == 0 ? 1 : -1;
            Vec3 offset = i < 4 ? sideways.scale(sign * (i < 2 ? 1.35 : 2.45))
                    : i < 8 ? new Vec3(0, sign * (i < 6 ? 1.25 : 2.35), 0)
                    : sideways.scale(sign * 1.5).add(0, i < 10 ? 1.5 : -2.35, 0);
            Vec3 lane = eye.add(offset).subtract(origin.add(forward.scale(depth)));
            if (lane.lengthSqr() <= radius * radius && view.clear(Vec3.ZERO, offset) && view.clear(offset, forward.scale(4))) {
                bypass = lane;
                bypassEnd = depth + 4.3;
                return offset;
            }
        }
        return null;
    }

    private boolean stop(String message) {
        status = target == null ? message : message + " · " + target.toShortString();
        attacking = false;
        return false;
    }
}
