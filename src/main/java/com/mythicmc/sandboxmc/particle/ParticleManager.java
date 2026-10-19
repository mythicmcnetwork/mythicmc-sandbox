package com.mythicmc.sandboxmc.particle;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.session.Vanish;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Player;
import net.minestom.server.event.GlobalEventHandler;
import net.minestom.server.event.player.PlayerDisconnectEvent;
import net.minestom.server.instance.Instance;
import net.minestom.server.timer.Task;
import net.minestom.server.timer.TaskSchedule;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Drives every player's equipped trail: one repeating task (every 2 ticks) emits each trail at the wearer's feet to nearby
 * same-instance players with "show others' particles" on, plus the owner. A trail is a house-scoped grant: set_trail records the
 * instance, and it emits only while the recipient stands in that house world. The animation tick is a monotonic counter, never a
 * clock or random source, so rotating shapes spin deterministically.
 */
public final class ParticleManager {

    // Render cull: a particle is only sent to players within this squared distance (~15 blocks) of the emission point.
    private static final double RENDER_RADIUS_SQ = 15.0 * 15.0;
    // Ambient nodes are many and static, so they re-emit every 8 ticks instead of 2 to stay inside the packet budget.
    private static final int AMBIENT_INTERVAL = 8;

    private static final double TPS = 20.0;

    private static ParticleStore store;
    private static Task task;
    private static Task ambientTask;
    private static long tick;
    private static long ambientCycle;

    private ParticleManager() {
    }

    public static void init(ParticleStore store) {
        ParticleManager.store = store;
        if (task == null) {
            task = MinecraftServer.getSchedulerManager()
                    .buildTask(ParticleManager::tickTrails)
                    .repeat(TaskSchedule.tick(2))
                    .schedule();
        }
        if (ambientTask == null) {
            ambientTask = MinecraftServer.getSchedulerManager()
                    .buildTask(ParticleManager::tickAmbient)
                    .repeat(TaskSchedule.tick(AMBIENT_INTERVAL))
                    .schedule();
        }
    }

    public static void register(GlobalEventHandler events) {
        events.addListener(PlayerDisconnectEvent.class, event -> clearTrail(event.getPlayer().getUuid()));
    }

    /** Cancels both schedulers. Call first on shutdown, before the store is flushed. */
    public static void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
        if (ambientTask != null) {
            ambientTask.cancel();
            ambientTask = null;
        }
    }

    private static void tickTrails() {
        tick++;
        if (store == null) {
            return;
        }
        List<Player> owners = new ArrayList<>(MinecraftServer.getConnectionManager().getOnlinePlayers());
        for (int i = 0; i < owners.size(); i++) {
            // Rotate first access to shared viewer budgets so crowded plots do not starve one trail.
            Player owner = owners.get((int) ((i + tick) % owners.size()));
            ParticleSpec spec = store.trailSpec(owner.getUuid());
            if (spec == null) {
                continue;
            }
            Instance instance = owner.getInstance();
            if (instance == null) {
                continue;
            }
            // A trail is house-scoped: it renders only while the recipient stands in the house world it was handed out
            // in (set_trail records that instance).
            UUID scope = store.trailScope(owner.getUuid());
            if (scope == null || !instance.getUuid().equals(scope)) {
                continue;
            }
            Pos pos = owner.getPosition();
            ParticleEmitter.emit(viewersFor(owner, instance, pos), pos, spec, tick);
        }
    }

    /** Re-emits every house's ambient particles to the show-others viewer set; houses with no players are skipped. */
    private static void tickAmbient() {
        ambientCycle++;
        HouseManager houses = SandboxServices.houses();
        if (houses == null) {
            return; // not installed yet (startup race); nothing to emit
        }
        for (House house : houses.loadedHouses()) {
            Instance instance = house.instance();
            List<AmbientNode> nodes = house.ambientParticles().nodes();
            if (nodes.isEmpty() || instance.getPlayers().isEmpty()) {
                continue;
            }
            for (int i = 0; i < nodes.size(); i++) {
                AmbientNode node = nodes.get((int) ((i + ambientCycle) % nodes.size()));
                if (!dueThisCycle(node)) {
                    continue;
                }
                Pos at = node.pos();
                List<Player> viewers = viewersNear(instance, at);
                if (!viewers.isEmpty()) {
                    ParticleEmitter.emit(viewers, at, node.spec, tick);
                }
            }
        }
    }

    /**
     * Whether an ambient node shows this cycle: interval 0 is constant, otherwise once per intervalSeconds, mapped onto
     * {@value #AMBIENT_INTERVAL}-tick cycles.
     */
    private static boolean dueThisCycle(AmbientNode node) {
        int seconds = node.intervalSeconds;
        if (seconds <= 0) {
            return true;
        }
        long cyclesPer = Math.max(1, Math.round(seconds * TPS / AMBIENT_INTERVAL));
        return ambientCycle % cyclesPer == 0;
    }

    private static List<Player> viewersFor(Player owner, Instance instance, Pos pos) {
        List<Player> viewers = new ArrayList<>();
        viewers.add(owner);
        // A vanished owner shows their trail only to themselves, so others never see it.
        if (Vanish.isVanished(owner.getUuid())) {
            return viewers;
        }
        for (Player other : instance.getPlayers()) {
            if (other == owner) {
                continue;
            }
            if (!store.showOthers(other.getUuid())) {
                continue;
            }
            if (other.getPosition().distanceSquared(pos) > RENDER_RADIUS_SQ) {
                continue;
            }
            viewers.add(other);
        }
        return viewers;
    }

    /**
     * Players in {@code instance} within the {@value #RENDER_RADIUS_SQ} (blocks squared) render cull of {@code pos} who
     * opted to see others' particles.
     */
    public static List<Player> viewersNear(Instance instance, Pos pos) {
        List<Player> viewers = new ArrayList<>();
        if (instance == null || pos == null) {
            return viewers;
        }
        for (Player player : instance.getPlayers()) {
            if (store != null && !store.showOthers(player.getUuid())) {
                continue;
            }
            if (player.getPosition().distanceSquared(pos) > RENDER_RADIUS_SQ) {
                continue;
            }
            viewers.add(player);
        }
        return viewers;
    }

    /** Grants a catalog preset by id, scoped to the instance it was handed out in. */
    public static void setTrail(UUID player, String effectId, UUID scope) {
        if (store != null) {
            store.setTrail(player, effectId, scope);
        }
    }

    /** Grants a studio-built spec, scoped to the instance it was handed out in. */
    public static void setTrailSpec(UUID player, ParticleSpec spec, UUID scope) {
        if (store != null) {
            store.setTrailSpec(player, spec, scope);
        }
    }

    public static void clearTrail(UUID player) {
        if (store != null) {
            store.clearTrail(player);
        }
    }

    public static String trail(UUID player) {
        return store == null ? null : store.trailId(player);
    }

    public static ParticleSpec trailSpec(UUID player) {
        return store == null ? null : store.trailSpec(player);
    }

    public static boolean showOthers(UUID player) {
        return store == null || store.showOthers(player);
    }

    public static void setShowOthers(UUID player, boolean show) {
        if (store != null) {
            store.setShowOthers(player, show);
        }
    }
}
