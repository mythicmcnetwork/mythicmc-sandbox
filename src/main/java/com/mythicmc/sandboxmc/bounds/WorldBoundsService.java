package com.mythicmc.sandboxmc.bounds;

import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Point;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.Player;
import net.minestom.server.event.GlobalEventHandler;
import net.minestom.server.event.entity.EntityTeleportEvent;
import net.minestom.server.event.instance.InstanceUnregisterEvent;
import net.minestom.server.event.item.ItemDropEvent;
import net.minestom.server.event.player.PlayerBlockPlaceEvent;
import net.minestom.server.event.player.PlayerMoveEvent;
import net.minestom.server.event.player.PlayerSpawnEvent;
import net.minestom.server.instance.Instance;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * The world-bound API and its central enforcement: register a {@link WorldBounds} per instance ({@link #set}); {@link #register()} installs listeners that block every way out (spawn, move, teleport, block place, item drop), so new code that moves a player is bounded for free.
 * {@link #isEnforced()} is the master switch: off keeps bounds registered but restricts nothing. Callers deciding themselves use {@link #allows} or {@link #clamp}.
 */
public final class WorldBoundsService {

    // Houses unload, so register() drops the entry when the instance unregisters or every unloaded world stays reachable here.
    private static final Map<Instance, WorldBounds> BOUNDS = new ConcurrentHashMap<>();
    private static volatile boolean enforced = true;
    // Where a player who falls through the floor is sent, injected by Main so this package keeps no house dependency. Null reverts the move.
    private static volatile Function<Instance, Pos> voidRespawn = instance -> null;

    private WorldBoundsService() {
    }

    public static void set(Instance instance, WorldBounds bounds) {
        BOUNDS.put(instance, bounds);
    }

    public static void clear(Instance instance) {
        BOUNDS.remove(instance);
    }

    public static WorldBounds boundsOf(Instance instance) {
        return BOUNDS.get(instance);
    }

    public static boolean isEnforced() {
        return enforced;
    }

    /**
     * Where to drop a player who falls below {@code minY}, per instance. Injected by {@code Main}; null falls back to the plain revert. Only the floor uses this.
     */
    public static void setVoidRespawn(Function<Instance, Pos> resolver) {
        voidRespawn = resolver != null ? resolver : (instance -> null);
    }

    /**
     * True when enforcement is off, the instance has no bounds, or the point is inside them.
     */
    public static boolean allows(Instance instance, Point point) {
        if (!enforced || instance == null) {
            return true;
        }
        WorldBounds bounds = BOUNDS.get(instance);
        return bounds == null || bounds.contains(point);
    }

    /**
     * For block writes: uses block-cell containment, so a block at the border coordinate (fully outside the wall) is rejected. Stops fluids pooling one column past the edge.
     */
    public static boolean allowsBlock(Instance instance, int x, int y, int z) {
        if (!enforced || instance == null) {
            return true;
        }
        WorldBounds bounds = BOUNDS.get(instance);
        return bounds == null || bounds.containsBlock(x, y, z);
    }

    public static Pos clamp(Instance instance, Pos pos) {
        if (instance == null) {
            return pos;
        }
        WorldBounds bounds = BOUNDS.get(instance);
        return bounds == null ? pos : bounds.clamp(pos);
    }

    public static void register() {
        GlobalEventHandler events = MinecraftServer.getGlobalEventHandler();

        events.addListener(InstanceUnregisterEvent.class, event -> clear(event.getInstance()));

        // Walking/flying/knockback out reverts the move. Falling below minY instead cancels the fall and drops the player at the world's spawn next tick (in-bounds, so it never loops).
        events.addListener(PlayerMoveEvent.class, event -> {
            Instance instance = event.getInstance();
            Pos to = event.getNewPosition();
            if (allows(instance, to)) {
                return;
            }
            event.setCancelled(true);
            WorldBounds bounds = BOUNDS.get(instance);
            if (bounds != null && to.y() < bounds.minY()) {
                Pos spawn = voidRespawn.apply(instance);
                if (spawn != null) {
                    Player player = event.getPlayer();
                    player.scheduler().scheduleNextTick(() -> player.teleport(spawn));
                }
            }
        });

        // EntityTeleportEvent can't be cancelled, so snap back into bounds next tick; the corrective teleport is in-bounds so it never loops. Covers every entity.
        events.addListener(EntityTeleportEvent.class, event -> {
            Entity entity = event.getEntity();
            Instance instance = entity.getInstance();
            if (!allows(instance, event.getNewPosition())) {
                Pos safe = clamp(instance, event.getNewPosition());
                entity.scheduler().scheduleNextTick(() -> entity.teleport(safe));
            }
        });

        events.addListener(PlayerBlockPlaceEvent.class, event -> {
            Point p = event.getBlockPosition();
            if (!allowsBlock(event.getInstance(), p.blockX(), p.blockY(), p.blockZ())) {
                event.setCancelled(true);
            }
        });

        events.addListener(ItemDropEvent.class, event -> {
            if (!allows(event.getInstance(), event.getPlayer().getPosition())) {
                event.setCancelled(true);
            }
        });

        events.addListener(PlayerSpawnEvent.class, event -> {
            Player player = event.getPlayer();
            if (!allows(event.getInstance(), player.getPosition())) {
                player.teleport(clamp(event.getInstance(), player.getPosition()));
            }
        });
    }
}
