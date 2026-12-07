package com.mythicmc.sandboxmc.engine.trigger;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.Behaviour;
import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.house.House;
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
import java.util.function.Function;

/**
 * Fires NPC behaviours. Static holder injected once via init before any NPC ticks. Per-NPC runtime state (tick
 * counter, once-only spawn flag, players inside each proximity range) lives in a WeakHashMap keyed by the NPC and
 * is never persisted.
 */
public final class BehaviourRuntime {

    private static final Logger LOGGER = LoggerFactory.getLogger(BehaviourRuntime.class);

    private static final int PROXIMITY_INTERVAL = 4;

    private static volatile Engine engine;
    private static volatile HouseManager houses;

    // Synchronized because tick() runs on tick threads and onInteract on the event thread.
    private static final Map<Npc, State> STATES = Collections.synchronizedMap(new WeakHashMap<>());

    private static final class State {
        long ticks;
        boolean spawned;
        // Keyed by Behaviour identity so each enter/leave behaviour tracks its own membership at its own range.
        final Map<Behaviour, Set<UUID>> inRange = new IdentityHashMap<>();
    }

    private BehaviourRuntime() {
    }

    public static void init(Engine engineRef, HouseManager housesRef) {
        engine = engineRef;
        houses = housesRef;
    }

    public static Engine engine() {
        return engine;
    }

    public static House houseOf(Npc npc) {
        return houses != null && npc != null ? houses.byInstance(npc.getInstance()) : null;
    }

    /** Runs the interact behaviours, then opens the dialogue the NPC points straight at, if any. */
    public static void onInteract(Npc npc, Player player) {
        if (engine == null || npc == null) {
            return;
        }
        fireAll(npc, OnInteractTrigger.ID, player);
        String dialogueId = npc.dialogueId();
        House house = houseOf(npc);
        if (player != null && dialogueId != null && !dialogueId.isEmpty() && house != null) {
            engine.dialogue().open(player, house, dialogueId, context(npc, player));
        }
    }

    public static void onAttack(Npc npc, Player player) {
        if (engine != null && npc != null) {
            fireAll(npc, Triggers.ON_ATTACK, player);
        }
    }

    /** On the NPC's own tick thread, so guarded like tick(): a bad behaviour must not throw into a patrol loop. */
    public static void onArrive(Npc npc) {
        guarded(npc, "NPC on_arrive failed", () -> fireAll(npc, Triggers.ON_ARRIVE, null));
    }

    /** A malformed user behaviour must never throw into the entity tick loop; engine.run only contains action failures. */
    public static void tick(Npc npc) {
        guarded(npc, "NPC behaviour tick failed", () -> {
            State state = STATES.computeIfAbsent(npc, k -> new State());
            if (!state.spawned) {
                state.spawned = true;
                fireAll(npc, Triggers.ON_SPAWN, null);
            }
            long now = ++state.ticks;
            List<Behaviour> behaviours = behaviours(npc);
            for (Behaviour behaviour : behaviours) {
                // Floored so a ticks=1 (or 0) behaviour can't run its whole chain every tick on every NPC.
                if (is(behaviour, Triggers.INTERVAL) && now % Math.max(Triggers.MIN_TICKS,
                        read(behaviour.trigger.params, "ticks", JsonElement::getAsLong, Triggers.DEFAULT_TICKS)) == 0) {
                    fire(npc, behaviour, null);
                }
            }
            if (now % PROXIMITY_INTERVAL == 0) {
                proximity(npc, state, behaviours);
            }
        });
    }

    private static void guarded(Npc npc, String failure, Runnable body) {
        if (engine == null || npc == null) {
            return;
        }
        try {
            body.run();
        } catch (Throwable t) {
            LOGGER.warn(failure, t);
        }
    }

    /** Enter fires for players newly inside the range (still online); leave for players gone from it (maybe null). */
    private static void proximity(Npc npc, State state, List<Behaviour> behaviours) {
        Instance instance = npc.getInstance();
        for (Behaviour behaviour : behaviours) {
            boolean enter = is(behaviour, Triggers.PROXIMITY_ENTER);
            if (!enter && !is(behaviour, Triggers.PROXIMITY_LEAVE)) {
                continue;
            }
            double range = read(behaviour.trigger.params, "range", JsonElement::getAsDouble, Triggers.DEFAULT_RANGE);
            Set<UUID> inside = new HashSet<>();
            for (Player player : instance == null ? List.<Player>of() : instance.getPlayers()) {
                if (player.getPosition().distanceSquared(npc.getPosition()) <= range * range) {
                    inside.add(player.getUuid());
                }
            }
            Set<UUID> previous = state.inRange.getOrDefault(behaviour, Set.of());
            Set<UUID> changed = new HashSet<>(enter ? inside : previous);
            changed.removeAll(enter ? previous : inside);
            for (UUID uuid : changed) {
                Player player = MinecraftServer.getConnectionManager().getOnlinePlayerByUuid(uuid);
                if (player != null || !enter) {
                    fire(npc, behaviour, player);
                }
            }
            state.inRange.put(behaviour, inside);
        }
    }

    private static void fireAll(Npc npc, String triggerId, Player player) {
        for (Behaviour behaviour : behaviours(npc)) {
            if (is(behaviour, triggerId)) {
                fire(npc, behaviour, player);
            }
        }
    }

    private static void fire(Npc npc, Behaviour behaviour, Player player) {
        engine.fire(behaviour, context(npc, player));
    }

    private static ActionContext context(Npc npc, Player player) {
        return engine.context(player, npc.getInstance()).withData("npc", npc);
    }

    /** Snapshot so a concurrent editor edit doesn't trip iteration on the tick thread. */
    private static List<Behaviour> behaviours(Npc npc) {
        return new ArrayList<>(npc.behaviours().behaviours);
    }

    private static boolean is(Behaviour behaviour, String triggerId) {
        return behaviour != null && behaviour.trigger != null && triggerId.equals(behaviour.trigger.typeId);
    }

    private static <T> T read(JsonObject params, String key, Function<JsonElement, T> as, T def) {
        try {
            return params != null && params.has(key) && !params.get(key).isJsonNull() ? as.apply(params.get(key)) : def;
        } catch (RuntimeException e) {
            return def;
        }
    }
}
