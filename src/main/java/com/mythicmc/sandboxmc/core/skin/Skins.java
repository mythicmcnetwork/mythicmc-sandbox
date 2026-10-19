package com.mythicmc.sandboxmc.core.skin;

import com.mythicmc.sandboxmc.core.auth.Names;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import net.minestom.server.entity.PlayerSkin;
import net.minestom.server.event.GlobalEventHandler;
import net.minestom.server.event.player.PlayerSkinInitEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/**
 * Gives every player their real Mojang skin. In Velocity or online mode the login already carries
 * the authed skin and this service leaves it untouched (but caches it). In offline dev (a local
 * "press Play") the player has no textures and renders as a blank Steve, so we fetch one by
 * username and apply it.
 *
 * <p>Skins come from {@link PlayerSkin#fromUsername} (offline UUIDs are name-derived, not Mojang's,
 * so a uuid lookup would miss, we always resolve by username). That call makes a blocking HTTP
 * request to Mojang, which must never run on the tick, so it runs on a small daemon pool behind an
 * in-process cache.</p>
 *
 * <p>On join {@link PlayerSkinInitEvent} sets a cached skin instantly; a cache miss leaves the default
 * for that one tick, resolves off the tick, then applies the real skin at runtime via
 * {@link Player#setSkin}, so a Mojang outage only ever costs a blank skin, never a blocked login.</p>
 */
public final class Skins {

    private static final Logger LOGGER = LoggerFactory.getLogger(Skins.class);
    private final ExecutorService io = Executors.newFixedThreadPool(2, r -> {
        Thread t = new Thread(r, "skin-io");
        t.setDaemon(true);
        return t;
    });
    private final Map<String, PlayerSkin> cache = new ConcurrentHashMap<>();

    /** Apply real skins on connect, warming the caches. Call once at startup. */
    public void register(GlobalEventHandler events) {
        events.addListener(PlayerSkinInitEvent.class, event -> {
            Player player = event.getPlayer();
            String username = Names.real(player);
            // Velocity forwarding or online-mode auth already supplied the real, Mojang-authed
            // skin. Keep it and never hit the Mojang API, but still warm the caches with it so later
            // head renders (a menu showing an offline player's head) resolve instantly. Only offline
            // dev (no forwarded skin) falls through to a username lookup.
            if (event.getSkin() != null) {
                warmCache(username, event.getSkin());
                return;
            }
            PlayerSkin cached = cache.get(key(username));
            if (cached != null) {
                event.setSkin(cached);
                return;
            }
            // Cold path: spawn as default, then pop to the real skin once Mojang answers.
            resolve(username, skin -> MinecraftServer.getSchedulerManager().scheduleNextTick(() -> {
                if (skin != null && player.isOnline()) {
                    player.setSkin(skin);
                }
            }));
        });
    }

    /** The cached skin for a username, or {@code null} if not resolved yet. */
    public PlayerSkin cached(String username) {
        return cache.get(key(username));
    }

    /**
     * Resolve a username's skin off the tick and cache it, then hand it to {@code onResolved} (on the
     * io thread, or {@code null} if Mojang has no such player or is unreachable). Checks the in-memory
     * map, then Mojang.
     */
    public void resolve(String username, Consumer<PlayerSkin> onResolved) {
        String key = key(username);
        PlayerSkin hit = cache.get(key);
        if (hit != null) {
            if (onResolved != null) {
                onResolved.accept(hit);
            }
            return;
        }
        io.execute(() -> {
            PlayerSkin skin = fromMojang(username);
            if (skin != null) {
                cache.put(key, skin);
            }
            if (onResolved != null) {
                onResolved.accept(skin);
            }
        });
    }

    private void warmCache(String username, PlayerSkin skin) {
        String key = key(username);
        cache.put(key, skin);
    }

    private PlayerSkin fromMojang(String username) {
        try {
            return PlayerSkin.fromUsername(username);
        } catch (Exception e) {
            LOGGER.warn("Could not fetch skin for {} from Mojang: {}", username, e.getMessage());
            return null;
        }
    }

    private static String key(String username) {
        return username.toLowerCase(Locale.ROOT);
    }

    /** Stop the io pool on server shutdown. */
    public void close() {
        io.shutdownNow();
    }
}
