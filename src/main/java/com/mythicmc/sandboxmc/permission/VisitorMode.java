package com.mythicmc.sandboxmc.permission;

import net.minestom.server.entity.GameMode;
import net.minestom.server.entity.Player;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Per-player visitor mode, the inverse of {@link AdminMode}: an owner, member or admin experiences their own house as a guest ({@link Relationship#VISITOR} everywhere), so a creator can test without a second account. Overrides admin mode (see {@link Access#can}).
 * {@link Access}, {@link com.mythicmc.sandboxmc.SandboxServices#canManage} and the engine's role query all consult this. In-memory, concurrent, cleared on disconnect. Enter/exit orchestration lives in {@code session.VisitorTest}.
 */
public final class VisitorMode {

    private static final Set<UUID> active = ConcurrentHashMap.newKeySet();
    private static final Map<UUID, GameMode> stashedGamemode = new ConcurrentHashMap<>();

    private VisitorMode() {
    }

    public static void activate(UUID uuid) {
        if (uuid != null) {
            active.add(uuid);
        }
    }

    public static void deactivate(UUID uuid) {
        if (uuid != null) {
            active.remove(uuid);
        }
    }

    public static boolean isActive(Player player) {
        return player != null && active.contains(player.getUuid());
    }

    public static boolean isActive(UUID uuid) {
        return uuid != null && active.contains(uuid);
    }

    public static boolean anyActive() {
        return !active.isEmpty();
    }

    public static void stashGamemode(UUID uuid, GameMode mode) {
        if (uuid != null && mode != null) {
            stashedGamemode.put(uuid, mode);
        }
    }

    public static GameMode takeStashedGamemode(UUID uuid) {
        return uuid == null ? null : stashedGamemode.remove(uuid);
    }

    public static void disable(UUID uuid) {
        if (uuid != null) {
            active.remove(uuid);
            stashedGamemode.remove(uuid);
        }
    }
}
