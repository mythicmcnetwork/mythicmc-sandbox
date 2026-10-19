package com.mythicmc.sandboxmc.rank;

import com.mythicmc.sandboxmc.core.config.Env;

import net.minestom.server.entity.Player;

import java.util.HashSet;
import java.util.Set;

/**
 * Who counts as staff: the usernames in {@code SANDBOX_DEV_ADMINS}, or everyone with {@code SANDBOX_DEV_ADMIN_ALL=true}.
 * Moderation tools ({@code /find}) and the full override ({@code /admin}) both need it.
 */
public final class Staff {

    /** Operator-set admins (lowercase usernames). */
    private final Set<String> devAdmins;
    /** Dev escape hatch: when {@code SANDBOX_DEV_ADMIN_ALL=true}, every player is admin (local testing). */
    private final boolean allDevAdmin;

    public Staff() {
        // Env, not System.getenv: the IDE path loads .env.local into Env's dotenv map, not the real environment.
        this.devAdmins = parseDevAdmins(Env.get("SANDBOX_DEV_ADMINS", null));
        this.allDevAdmin = Env.getBool("SANDBOX_DEV_ADMIN_ALL", false);
    }

    public boolean isMod(Player player) {
        return isDevAdmin(player);
    }

    public boolean isAdmin(Player player) {
        return isDevAdmin(player);
    }

    /**
     * {@code SANDBOX_DEV_ADMINS} (comma-separated usernames) counts as admin; unset means no admins.
     */
    private boolean isDevAdmin(Player player) {
        if (player == null) {
            return false;
        }
        return allDevAdmin || devAdmins.contains(player.getUsername().toLowerCase());
    }

    private static Set<String> parseDevAdmins(String raw) {
        Set<String> out = new HashSet<>();
        if (raw != null) {
            for (String name : raw.split(",")) {
                String trimmed = name.trim().toLowerCase();
                if (!trimmed.isEmpty()) {
                    out.add(trimmed);
                }
            }
        }
        return out;
    }
}
