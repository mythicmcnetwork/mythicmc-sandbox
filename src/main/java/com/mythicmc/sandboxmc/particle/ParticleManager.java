package com.mythicmc.sandboxmc.particle;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.house.House;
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
 * Emits every equipped trail (every 2 ticks) and every house's ambient nodes (every 8). A trail renders only while
 * its wearer stands in the instance set_trail granted it in. The animation tick is a counter, never a clock, so
 * rotating shapes spin deterministically.
 */
public final class ParticleManager {

    /** Particles reach only players within ~15 blocks of the emission point. */
    private static final double RENDER_RADIUS_SQ = 15.0 * 15.0;
    /** Ambient nodes are many and static, so they re-emit every 8 ticks to stay inside the packet budget. */
    private static final int AMBIENT_INTERVAL = 8;

    private static ParticleStore store;
    private static final List<Task> TASKS = new ArrayList<>();
    private static long tick;
    private static long ambientCycle;

    private ParticleManager() {
    }

    public static void init(ParticleStore store) {
        ParticleManager.store = store;
        TASKS.add(MinecraftServer.getSchedulerManager().buildTask(ParticleManager::tickTrails)
                .repeat(TaskSchedule.tick(2)).schedule());
        TASKS.add(MinecraftServer.getSchedulerManager().buildTask(ParticleManager::tickAmbient)
                .repeat(TaskSchedule.tick(AMBIENT_INTERVAL)).schedule());
    }

    public static void register(GlobalEventHandler events) {
        events.addListener(PlayerDisconnectEvent.class, event -> store.clearTrail(event.getPlayer().getUuid()));
    }

    /** Call first on shutdown, before the store is flushed. */
    public static void stop() {
        TASKS.forEach(Task::cancel);
        TASKS.clear();
    }

    private static void tickTrails() {
        tick++;
        List<Player> owners = new ArrayList<>(MinecraftServer.getConnectionManager().getOnlinePlayers());
        for (int i = 0; i < owners.size(); i++) {
            // Rotate first access to shared viewer budgets so crowded plots do not starve one trail.
            Player owner = owners.get((int) ((i + tick) % owners.size()));
            ParticleSpec spec = store.trailSpec(owner.getUuid());
            Instance instance = owner.getInstance();
            if (spec != null && instance != null && instance.getUuid().equals(store.trailScope(owner.getUuid()))) {
                Pos pos = owner.getPosition();
                // A vanished owner's trail shows only to themselves.
                List<Player> viewers = Vanish.isVanished(owner.getUuid()) ? List.of(owner) : viewersNear(instance, pos, owner);
                ParticleEmitter.emit(viewers, pos, spec, tick);
            }
        }
    }

    /** Houses with no players are skipped. */
    private static void tickAmbient() {
        ambientCycle++;
        if (SandboxServices.houses() == null) {
            return;
        }
        for (House house : SandboxServices.houses().loadedHouses()) {
            Instance instance = house.instance();
            List<AmbientNode> nodes = house.ambientParticles().nodes();
            if (nodes.isEmpty() || instance.getPlayers().isEmpty()) {
                continue;
            }
            for (int i = 0; i < nodes.size(); i++) {
                AmbientNode node = nodes.get((int) ((i + ambientCycle) % nodes.size()));
                List<Player> viewers = dueThisCycle(node) ? viewersNear(instance, node.pos()) : List.of();
                if (!viewers.isEmpty()) {
                    ParticleEmitter.emit(viewers, node.pos(), node.spec, tick);
                }
            }
        }
    }

    /** Interval 0 is constant; otherwise once per intervalSeconds, mapped onto 8-tick cycles. */
    private static boolean dueThisCycle(AmbientNode node) {
        if (node.intervalSeconds <= 0) {
            return true;
        }
        return ambientCycle % Math.max(1, Math.round(node.intervalSeconds * 20.0 / AMBIENT_INTERVAL)) == 0;
    }

    /** Players near {@code pos} who opted to see others' particles. */
    public static List<Player> viewersNear(Instance instance, Pos pos) {
        return viewersNear(instance, pos, null);
    }

    /** The same, with {@code owner} always first whatever their own setting and distance. */
    private static List<Player> viewersNear(Instance instance, Pos pos, Player owner) {
        List<Player> viewers = new ArrayList<>();
        if (owner != null) {
            viewers.add(owner);
        }
        for (Player player : instance.getPlayers()) {
            if (player != owner && store.showOthers(player.getUuid())
                    && player.getPosition().distanceSquared(pos) <= RENDER_RADIUS_SQ) {
                viewers.add(player);
            }
        }
        return viewers;
    }

    public static boolean showOthers(UUID player) {
        return store.showOthers(player);
    }

    public static void setShowOthers(UUID player, boolean show) {
        store.setShowOthers(player, show);
    }
}
