package com.mythicmc.sandboxmc.engine.trigger;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.Behaviour;
import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.npc.Npc;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.Instance;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * Static holder injected once via init before any NPC ticks. Per-NPC runtime state (tick counter, once-only
 * spawn flag, players inside each proximity range) lives in a WeakHashMap keyed by the NPC and is never
 * persisted.
 */
public final class BehaviourRuntime {

    private static final Logger LOGGER = LoggerFactory.getLogger(BehaviourRuntime.class);

    private static final int PROXIMITY_INTERVAL = 4;

    private static volatile Engine engine;
    private static volatile HouseManager houses;

    // WeakHashMap so a removed NPC takes its state with it; synchronized because update() runs on tick
    // threads and onInteract on the event thread.
    private static final Map<Npc, State> STATES = Collections.synchronizedMap(new WeakHashMap<>());

    private static final class State {
        long ticks;
        boolean spawned;
        // Keyed by Behaviour identity so each enter/leave behaviour tracks its own membership at its own
        // range.
        final Map<Behaviour, Set<UUID>> inRange = new IdentityHashMap<>();
    }

    public static void init(Engine engineRef, HouseManager housesRef) {
        engine = engineRef;
        houses = housesRef;
    }

    public static Engine engine() {
        return engine;
    }

    public static com.mythicmc.sandboxmc.house.House houseOf(Npc npc) {
        return (houses != null && npc != null) ? houses.byInstance(npc.getInstance()) : null;
    }

    public static void onInteract(Npc npc, Player player) {
        if (engine == null || npc == null) {
            return;
        }
        for (Behaviour behaviour : behaviours(npc)) {
            if (isTrigger(behaviour, OnInteractTrigger.ID)) {
                fire(npc, behaviour, player);
            }
        }
        // If the NPC points straight at a dialogue, open it after the interact behaviours run.
        String dialogueId = npc.dialogueId();
        if (player != null && dialogueId != null && !dialogueId.isEmpty()) {
            com.mythicmc.sandboxmc.house.House house = houseOf(npc);
            if (house != null) {
                ActionContext ctx = engine.context(player, npc.getInstance()).withData("npc", npc);
                engine.dialogue().open(player, house, dialogueId, ctx);
            }
        }
    }

    public static void onAttack(Npc npc, Player player) {
        if (engine == null || npc == null) {
            return;
        }
        for (Behaviour behaviour : behaviours(npc)) {
            if (isTrigger(behaviour, OnAttackTrigger.ID)) {
                fire(npc, behaviour, player);
            }
        }
    }

    public static void onSpawn(Npc npc) {
        if (engine == null || npc == null) {
            return;
        }
        for (Behaviour behaviour : behaviours(npc)) {
            if (isTrigger(behaviour, OnSpawnTrigger.ID)) {
                fire(npc, behaviour, null);
            }
        }
    }

    /**
     * Called on the NPC's own tick thread, so guarded like tick(): a bad behaviour must not throw into a
     * patrol loop.
     */
    public static void onArrive(Npc npc) {
        if (engine == null || npc == null) {
            return;
        }
        try {
            for (Behaviour behaviour : behaviours(npc)) {
                if (isTrigger(behaviour, OnArriveTrigger.ID)) {
                    fire(npc, behaviour, null);
                }
            }
        } catch (Throwable t) {
            LOGGER.warn("NPC on_arrive failed", t);
        }
    }

    public static void tick(Npc npc) {
        if (engine == null || npc == null) {
            return;
        }
        // Tick thread: a malformed user behaviour must never throw into the entity tick loop, so the whole
        // pass is guarded. engine.run only contains action-level failures.
        try {
            State state = state(npc);
            if (!state.spawned) {
                state.spawned = true;
                onSpawn(npc);
            }
            long now = ++state.ticks;

            List<Behaviour> behaviours = behaviours(npc);
            for (Behaviour behaviour : behaviours) {
                if (isTrigger(behaviour, IntervalTrigger.ID)) {
                    // Floor so a ticks=1 (or 0) behaviour can't run its whole chain every tick on every
                    // NPC.
                    long every = Math.max(IntervalTrigger.MIN_TICKS,
                            readLong(behaviour.trigger.params, "ticks", IntervalTrigger.DEFAULT_TICKS));
                    if (now % every == 0) {
                        fire(npc, behaviour, null);
                    }
                }
            }

            if (now % PROXIMITY_INTERVAL == 0) {
                handleProximity(npc, state, behaviours);
            }
        } catch (Throwable t) {
            LOGGER.warn("NPC behaviour tick failed", t);
        }
    }

    private static void handleProximity(Npc npc, State state, List<Behaviour> behaviours) {
        Instance instance = npc.getInstance();
        for (Behaviour behaviour : behaviours) {
            boolean enter = isTrigger(behaviour, ProximityEnterTrigger.ID);
            boolean leave = isTrigger(behaviour, ProximityLeaveTrigger.ID);
            if (!enter && !leave) {
                continue;
            }
            double range = readDouble(behaviour.trigger.params, "range", ProximityEnterTrigger.DEFAULT_RANGE);
            double rangeSq = range * range;

            Set<UUID> nowInside = new HashSet<>();
            if (instance != null) {
                for (Player player : instance.getPlayers()) {
                    if (player.getPosition().distanceSquared(npc.getPosition()) <= rangeSq) {
                        nowInside.add(player.getUuid());
                    }
                }
            }

            Set<UUID> previous = state.inRange.computeIfAbsent(behaviour, b -> new HashSet<>());
            if (enter) {
                for (UUID uuid : nowInside) {
                    if (!previous.contains(uuid)) {
                        Player player = MinecraftServer.getConnectionManager().getOnlinePlayerByUuid(uuid);
                        if (player != null) {
                            fire(npc, behaviour, player);
                        }
                    }
                }
            } else {
                for (UUID uuid : previous) {
                    if (!nowInside.contains(uuid)) {
                        Player player = MinecraftServer.getConnectionManager().getOnlinePlayerByUuid(uuid);
                        fire(npc, behaviour, player);
                    }
                }
            }
            state.inRange.put(behaviour, nowInside);
        }
    }

    private static void fire(Npc npc, Behaviour behaviour, Player player) {
        Engine e = engine;
        if (e == null || behaviour == null) {
            return;
        }
        ActionContext ctx = e.context(player, npc.getInstance()).withData("npc", npc);
        if (e.testAll(behaviour.conditions, ctx, behaviour.match)) {
            e.run(behaviour.onPass, ctx);
        } else {
            e.run(behaviour.onFail, ctx);
        }
    }

    private static List<Behaviour> behaviours(Npc npc) {
        // Snapshot so a concurrent editor edit doesn't trip iteration on the tick thread.
        return new ArrayList<>(npc.behaviours().behaviours);
    }

    private static boolean isTrigger(Behaviour behaviour, String triggerId) {
        return behaviour != null && behaviour.trigger != null && triggerId.equals(behaviour.trigger.typeId);
    }

    private static State state(Npc npc) {
        return STATES.computeIfAbsent(npc, k -> new State());
    }

    private static long readLong(JsonObject params, String key, long def) {
        try {
            return params != null && params.has(key) && !params.get(key).isJsonNull()
                    ? params.get(key).getAsLong() : def;
        } catch (RuntimeException ex) {
            return def;
        }
    }

    private static double readDouble(JsonObject params, String key, double def) {
        try {
            return params != null && params.has(key) && !params.get(key).isJsonNull()
                    ? params.get(key).getAsDouble() : def;
        } catch (RuntimeException ex) {
            return def;
        }
    }

    private BehaviourRuntime() {
    }
}
