package com.mythicmc.sandboxmc.core.auth;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * Player-identity helpers around the two kinds of UUID a Minecraft player can carry.
 *
 * <p>Behind a Velocity proxy or in online mode a player has their real Mojang UUID, a random
 * (version 4) id issued by Mojang. In offline mode there is no Mojang lookup, so the client derives
 * a stable id from the username instead, a name-based (version 3) id, so the same name always maps
 * to the same UUID even with no authentication. These helpers compute that offline id and tell the
 * two kinds apart, which is how offline dev and an authenticated server can share one code path.</p>
 *
 * @see NetworkAuth for how the server is brought up in each mode.
 */
public final class Identity {

    private Identity() {
    }

    /**
     * The offline UUID Minecraft assigns a username when there is no Mojang auth:
     * {@code md5("OfflinePlayer:" + username)} as a version-3 UUID, the exact vanilla scheme. Use it
     * to precompute a player's id before they log in, or to resolve a name to its id in offline dev.
     * Case sensitive, exactly as the client computes it.
     */
    public static UUID offlineUuid(String username) {
        return UUID.nameUUIDFromBytes(("OfflinePlayer:" + username).getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Whether {@code uuid} is a real Mojang id (a random version-4 UUID) rather than an offline,
     * name-derived one. A Velocity-forwarded or online-mode player is version 4; an offline dev
     * player is version 3. Lets code treat a login as authenticated without threading the auth mode
     * through every call.
     */
    public static boolean isMojangUuid(UUID uuid) {
        return uuid != null && uuid.version() == 4;
    }

    /** Whether {@code uuid} is an offline, name-derived id (version 3), the inverse of a real login. */
    public static boolean isOfflineUuid(UUID uuid) {
        return uuid != null && uuid.version() == 3;
    }
}
