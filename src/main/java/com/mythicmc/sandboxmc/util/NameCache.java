package com.mythicmc.sandboxmc.util;

import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import net.minestom.server.event.GlobalEventHandler;
import net.minestom.server.event.player.AsyncPlayerConfigurationEvent;
import net.minestom.server.utils.mojang.MojangUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/**
 * Shared off-thread uuid to username cache. A Mojang lookup blocks on HTTP and must never run on the tick (it froze the server once), so a miss resolves on a daemon pool.
 */
public final class NameCache {

    private static final Logger LOGGER = LoggerFactory.getLogger(NameCache.class);

    private static final String PENDING = "...";

    private static final ConcurrentHashMap<UUID, String> NAMES = new ConcurrentHashMap<>();
    // Lower-cased name to uuid, for resolving an offline player from a typed name.
    private static final ConcurrentHashMap<String, UUID> UUIDS = new ConcurrentHashMap<>();
    // uuids with a resolve in flight, so a miss read on every tick fires at most one lookup.
    private static final Set<UUID> RESOLVING = ConcurrentHashMap.newKeySet();

    private static final ExecutorService IO = Executors.newFixedThreadPool(2, r -> {
        Thread t = new Thread(r, "name-io");
        t.setDaemon(true);
        return t;
    });

    private NameCache() {
    }

    public static void register(GlobalEventHandler events) {
        events.addListener(AsyncPlayerConfigurationEvent.class, event -> {
            Player player = event.getPlayer();
            seed(player.getUuid(), player.getUsername());
        });
    }

    public static void seed(UUID uuid, String name) {
        if (uuid != null && name != null && !name.isBlank()) {
            NAMES.put(uuid, name);
            UUIDS.put(name.toLowerCase(), uuid);
        }
    }

    /**
     * Callback gets the uuid, or null if unknown to Mojang. Runs inline for online or already-seen names, else on a daemon thread, so a caller opening a menu must marshal back onto the tick.
     */
    public static void resolveUuid(String name, Consumer<UUID> callback) {
        if (name == null || name.isBlank()) {
            callback.accept(null);
            return;
        }
        Player online = MinecraftServer.getConnectionManager().getOnlinePlayerByUsername(name);
        if (online != null) {
            seed(online.getUuid(), online.getUsername());
            callback.accept(online.getUuid());
            return;
        }
        UUID cached = UUIDS.get(name.toLowerCase());
        if (cached != null) {
            callback.accept(cached);
            return;
        }
        IO.execute(() -> {
            UUID resolved = null;
            try {
                resolved = MojangUtils.getUUID(name);
            } catch (Exception e) {
                LOGGER.debug("Could not resolve uuid for {}: {}", name, e.getMessage());
            }
            if (resolved != null) {
                seed(resolved, name);
            }
            callback.accept(resolved);
        });
    }

    /**
     * Never blocks: returns the cached or online name, or {@code "..."} while a background resolve runs.
     */
    public static String nameNow(UUID uuid) {
        if (uuid == null) {
            return PENDING;
        }
        String cached = NAMES.get(uuid);
        if (cached != null) {
            return cached;
        }
        Player online = MinecraftServer.getConnectionManager().getOnlinePlayerByUuid(uuid);
        if (online != null) {
            seed(uuid, online.getUsername());
            return online.getUsername();
        }
        kickOff(uuid);
        return PENDING;
    }

    private static void kickOff(UUID uuid) {
        if (!RESOLVING.add(uuid)) {
            return;
        }
        IO.execute(() -> {
            try {
                String name = MojangUtils.getUsername(uuid);
                if (name != null && !name.isBlank()) {
                    NAMES.put(uuid, name);
                }
            } catch (Exception e) {
                LOGGER.debug("Could not resolve name for {}: {}", uuid, e.getMessage());
            } finally {
                RESOLVING.remove(uuid);
            }
        });
    }
}
