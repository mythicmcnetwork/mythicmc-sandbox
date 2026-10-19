package com.mythicmc.sandboxmc.npc.nav;

import com.mythicmc.sandboxmc.engine.trigger.BehaviourRuntime;
import com.mythicmc.sandboxmc.npc.Npc;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Point;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.entity.EntityPose;
import net.minestom.server.entity.Player;
import net.minestom.server.entity.attribute.Attribute;
import net.minestom.server.entity.pathfinding.Navigator;
import net.minestom.server.instance.Instance;
import net.minestom.server.timer.TaskSchedule;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Runtime-only NPC movement over Minestom's Navigator; a patrol that survives a reload starts from on_spawn.
 * PathGenerator.generate is synchronous, so NPCs with no viewers do not move, repaths wait REPATH_INTERVAL
 * ticks, and PATHS_PER_TICK caps A* runs server-wide (losing the race means a stale path, never a freeze).
 * Actions record intent under this monitor on the event thread; only tick() on the instance thread drives the navigator.
 */
public final class NpcNav {

    private enum Mode {
        GOTO,
        WANDER,
        PATROL
    }

    private static final int PATHS_PER_TICK = 8;
    private static final int REPATH_INTERVAL = 10;
    private static final double FOLLOW_DRIFT = 1.5;
    /** Blocks per tick at speed 1.0 - a player's walking pace (4.317 b/s). */
    private static final double NORMAL_SPEED = 0.2;
    private static final double WANDER_LEASH = 16.0;
    private static final int WANDER_MIN_IDLE = 40;
    private static final int WANDER_MAX_IDLE = 140;

    private static final AtomicInteger BUDGET = new AtomicInteger(PATHS_PER_TICK);
    private static volatile boolean started;

    /** Starts the per-tick budget reset; idempotent. Without it the budget would drain to zero and never refill. */
    public static synchronized void start() {
        if (started) {
            return;
        }
        started = true;
        MinecraftServer.getSchedulerManager()
                .buildTask(() -> BUDGET.set(PATHS_PER_TICK))
                .repeat(TaskSchedule.tick(1))
                .schedule();
    }

    private final Npc npc;
    private final Navigator navigator;

    private Mode mode;
    private Pos goal;
    // GOTO: re-resolved every repath so the goal tracks the player.
    private UUID follow;
    private boolean sticky;
    private Pos centre;
    private double radius;
    private int wanderIdle;
    private List<Pos> route = List.of();
    private int leg;
    private int step = 1;
    private boolean pingPong;
    // Floored at 1 block: A* works in whole blocks, so a sub-block goal could never be satisfied.
    private double stopDistance = 1.0;
    private Point lastPathed;
    private long lastPathTick;
    private long ticks;
    // Set by the navigator's completion callback on this NPC's tick thread and consumed next tick, so arrival handling
    // is never split across a repath.
    private boolean arrived;

    public NpcNav(Npc npc) {
        this.npc = npc;
        this.navigator = new Navigator(npc);
    }

    public Navigator navigator() {
        return navigator;
    }

    public synchronized boolean moving() {
        return mode != null;
    }

    /** Walk to a fixed point. Keep {@code stopDistance} at or above 1 for a ground NPC: A* works in blocks. */
    public synchronized void walkTo(Pos target, double speed, double stopDistance) {
        begin(Mode.GOTO, speed, stopDistance);
        this.goal = target;
        this.follow = null;
        this.sticky = false;
    }

    /** Walk to a player; with {@code sticky} keep chasing, otherwise head for where they were and stop. */
    public synchronized void walkTo(Player target, boolean sticky, double speed, double stopDistance) {
        begin(Mode.GOTO, speed, stopDistance);
        this.goal = null;
        this.follow = target != null ? target.getUuid() : null;
        this.sticky = sticky;
    }

    public synchronized void wander(Pos centre, double radius, double speed) {
        begin(Mode.WANDER, speed, 1.0);
        this.centre = centre;
        this.radius = Math.max(2.0, radius);
        this.wanderIdle = 0;
    }

    /**
     * Walk {@code route} in order; {@code pingPong} turns around at the end instead of jumping back. Fewer than two
     * points is ignored.
     */
    public synchronized void patrol(List<Pos> route, boolean pingPong, double speed) {
        if (route == null || route.size() < 2) {
            return;
        }
        begin(Mode.PATROL, speed, 1.0);
        this.route = List.copyOf(route);
        this.pingPong = pingPong;
        this.leg = 0;
        this.step = 1;
    }

    public synchronized void stop() {
        mode = null;
        goal = null;
        follow = null;
        route = List.of();
        lastPathed = null;
        arrived = false;
        navigator.reset();
    }

    private void begin(Mode next, double speed, double stopDistance) {
        navigator.reset();
        this.mode = next;
        this.stopDistance = Math.max(1.0, stopDistance);
        this.lastPathed = null;
        this.lastPathTick = 0;
        this.arrived = false;
        npc.getAttribute(Attribute.MOVEMENT_SPEED).setBaseValue(NORMAL_SPEED * clampSpeed(speed));
    }

    private static double clampSpeed(double speed) {
        // Above ~3 the NPC outruns the follower's per-tick step and teleports between nodes; below 0.1 it never reaches
        // the next node.
        return Math.clamp(speed, 0.1, 3.0);
    }

    public synchronized void tick() {
        if (mode == null) {
            return;
        }
        ticks++;
        // Gate 1: nobody can see this NPC. Keep the mode but skip the navigator.
        if (npc.getViewers().isEmpty()) {
            return;
        }
        // A sitting NPC is slaved to its seat, so moveTowards would fight the mount; stand up to walk.
        if (npc.getPose() == EntityPose.SITTING || npc.getVehicle() != null) {
            return;
        }
        Instance instance = npc.getInstance();
        if (instance == null) {
            return;
        }
        // Leash, wandering only: a stroll has no destination pulling it back, so a bad node or shove can lose it. Stop
        // rather than teleport; Npc handles the void rescue.
        if (mode == Mode.WANDER && centre != null) {
            double escape = radius + WANDER_LEASH;
            if (npc.getPosition().distanceSquared(centre) > escape * escape) {
                stop();
                return;
            }
        }

        Pos target = resolveGoal(instance);
        if (target != null && shouldRepath(target)) {
            requestPath(target);
        }
        navigator.tick();

        if (arrived) {
            arrived = false;
            onArrived();
        }
    }

    private Pos resolveGoal(Instance instance) {
        switch (mode) {
            case GOTO -> {
                if (follow == null) {
                    return goal;
                }
                Player target = null;
                for (Player player : instance.getPlayers()) {
                    if (player.getUuid().equals(follow)) {
                        target = player;
                        break;
                    }
                }
                if (target == null) {
                    stop();
                    return null;
                }
                return target.getPosition();
            }
            case PATROL -> {
                return route.isEmpty() ? null : route.get(Math.floorMod(leg, route.size()));
            }
            case WANDER -> {
                if (wanderIdle > 0) {
                    wanderIdle--;
                    return null;
                }
                if (goal == null) {
                    goal = pickWanderSpot();
                }
                return goal;
            }
            default -> {
                return null;
            }
        }
    }

    /**
     * A random spot in the stroll disc. Y stays at the centre's: the ground node generator snaps the target to the
     * surface.
     */
    private Pos pickWanderSpot() {
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        double angle = rng.nextDouble(Math.PI * 2);
        // sqrt keeps picks uniform over the disc.
        double distance = Math.sqrt(rng.nextDouble()) * radius;
        return centre.add(new Vec(Math.cos(angle) * distance, 0, Math.sin(angle) * distance));
    }

    private boolean shouldRepath(Pos target) {
        if (lastPathed == null) {
            return true;
        }
        if (ticks - lastPathTick < REPATH_INTERVAL) {
            return false;
        }
        // A fixed goal is pathed once (the navigator repaths long routes); only a moving target that has really drifted
        // earns a fresh A*.
        return follow != null && target.distanceSquared(lastPathed) > FOLLOW_DRIFT * FOLLOW_DRIFT;
    }

    private void requestPath(Pos target) {
        if (BUDGET.getAndDecrement() <= 0) {
            BUDGET.incrementAndGet();
            return;
        }
        lastPathTick = ticks;
        lastPathed = target;
        if (!navigator.setPathTo(target, stopDistance, () -> arrived = true)) {
            // setPathTo refuses unloaded, out-of-bounds or already-reached goals; treat that as arrival so patrol and
            // wander move on instead of retrying every REPATH_INTERVAL.
            arrived = true;
        }
    }

    private void onArrived() {
        switch (mode) {
            case GOTO -> {
                if (!sticky) {
                    stop();
                    BehaviourRuntime.onArrive(npc);
                }
            }
            case WANDER -> {
                goal = null;
                lastPathed = null;
                wanderIdle = ThreadLocalRandom.current().nextInt(WANDER_MIN_IDLE, WANDER_MAX_IDLE);
            }
            case PATROL -> {
                lastPathed = null;
                int size = route.size();
                if (pingPong && (leg + step < 0 || leg + step >= size)) {
                    step = -step;
                }
                leg = Math.floorMod(leg + step, size);
                BehaviourRuntime.onArrive(npc);
            }
            default -> {
            }
        }
    }

    /**
     * Reads a {@code "x,y,z; x,y,z; ..."} route as the patrol action stores it. Malformed legs are skipped so one typo
     * does not fail the route.
     */
    public static List<Pos> parseRoute(String raw) {
        List<Pos> out = new ArrayList<>();
        if (raw == null || raw.isBlank()) {
            return out;
        }
        for (String leg : raw.split(";")) {
            String[] parts = leg.trim().split(",");
            if (parts.length != 3) {
                continue;
            }
            try {
                out.add(new Pos(Double.parseDouble(parts[0].trim()),
                        Double.parseDouble(parts[1].trim()),
                        Double.parseDouble(parts[2].trim())));
            } catch (NumberFormatException ignored) {
            }
        }
        return out;
    }
}
