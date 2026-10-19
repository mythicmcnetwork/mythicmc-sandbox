package com.mythicmc.sandboxmc.worldgen;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.house.HouseVisits;
import com.mythicmc.sandboxmc.util.Worlds;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.Instance;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Enters a shared world through the configuration phase. Its custom dimension and biomes are registered lazily, so a
 * plain setInstance across dimensions sends a respawn the client cannot resolve and it disconnects ("Failed to decode
 * packet clientbound/minecraft:respawn"). Reconfiguring resends the registries first. Minestom respawns at the
 * respawn point in the instance the AsyncPlayerConfigurationEvent hands back, so enter sets both; the target sits in
 * a static map keyed by uuid because the config handler is wired before the world store exists.
 */
public final class WorldEntry {

    private static final Map<UUID, Instance> pending = new ConcurrentHashMap<>();

    private WorldEntry() {
    }

    private static final int PREWARM_RADIUS = 1;

    /**
     * Chunks around the spawn are generated off-tick first so the player never lands in ungenerated terrain. A live
     * rebuild keeps the player in place and uses routeTo directly.
     */
    public static void enter(Player player, SandboxWorld world) {
        Instance instance = world.instance();
        Pos spawn = world.spawnPoint();
        int cx = spawn.blockX() >> 4;
        int cz = spawn.blockZ() >> 4;
        List<CompletableFuture<?>> loads = new ArrayList<>();
        for (int dx = -PREWARM_RADIUS; dx <= PREWARM_RADIUS; dx++) {
            for (int dz = -PREWARM_RADIUS; dz <= PREWARM_RADIUS; dz++) {
                loads.add(instance.loadChunk(cx + dx, cz + dz));
            }
        }
        // loadChunk completes on a generation thread, so hop back onto the player's scheduler before reconfiguring,
        // and skip it if they disconnected meanwhile.
        CompletableFuture.allOf(loads.toArray(CompletableFuture[]::new))
                .whenComplete((ignored, error) -> player.scheduler().scheduleNextTick(() -> {
                    if (player.isRemoved()) {
                        return;
                    }
                    routeTo(player, instance, spawn);
                }));
    }

    public static void routeTo(Player player, Instance instance, Pos respawn) {
        player.setRespawnPoint(respawn);
        pending.put(player.getUuid(), instance);
        player.startConfigurationPhase();
    }

    /** A player is reconfiguring into this instance, so the idle unload must leave it alone. */
    public static boolean isPending(Instance instance) {
        return pending.containsValue(instance);
    }

    /** Back to the sandbox they last used, the way a deleted world empties out. */
    public static void sendHome(Player player) {
        HouseManager houses = SandboxServices.houses();
        int slot = SandboxServices.lastHouses().slotFor(player.getUuid());
        HouseVisits.prepare(player, houses, player.getUuid(), slot,
                house -> Worlds.send(player, house.instance(), house.arrival(player, house.worldSpawn())));
    }

    /**
     * Read once, then cleared. The caller ignores it on a first login so a stale entry cannot hijack a normal spawn.
     */
    public static Instance take(UUID uuid) {
        return pending.remove(uuid);
    }
}
