package com.mythicmc.sandboxmc.permission;

import net.minestom.server.entity.Player;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Per-player admin mode ({@code /admin}): the player acts as owner of whatever sandbox they stand in and every {@link Permissions#has} check passes.
 * Lives in the {@code permission} package to avoid a cycle (permission must not depend on session/house). State is in-memory, concurrent and cleared on disconnect; who may toggle it is gated in the command.
 */
public final class AdminMode {

    private static final Set<UUID> active = ConcurrentHashMap.newKeySet();

    private AdminMode() {
    }

    public static boolean toggle(Player player) {
        UUID id = player.getUuid();
        if (active.remove(id)) {
            return false;
        }
        active.add(id);
        return true;
    }

    public static boolean isActive(Player player) {
        return player != null && active.contains(player.getUuid());
    }

    public static boolean isActive(UUID uuid) {
        return uuid != null && active.contains(uuid);
    }

    public static void disable(UUID uuid) {
        active.remove(uuid);
    }
}
