package com.mythicmc.sandboxmc.session;

import com.mythicmc.sandboxmc.core.config.Env;
import com.mythicmc.sandboxmc.core.text.Text;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * SANDBOX_ALLOWLIST (comma-separated usernames): when set only those may join, kicked at
 * configuration. Unset disables the gate.
 */
public final class BetaAllowlist {

    private static final Logger LOG = LoggerFactory.getLogger(BetaAllowlist.class);

    // Lower-cased. Empty means the gate is off.
    private final Set<String> allowed;

    private BetaAllowlist(Set<String> allowed) {
        this.allowed = allowed;
    }

    public static BetaAllowlist fromEnv() {
        Set<String> names = new HashSet<>();
        for (String raw : Env.get("SANDBOX_ALLOWLIST", "").split(",")) {
            String name = raw.trim().toLowerCase(Locale.ROOT);
            if (!name.isEmpty()) {
                names.add(name);
            }
        }
        return new BetaAllowlist(Collections.unmodifiableSet(names));
    }

    public boolean enabled() {
        return !allowed.isEmpty();
    }

    public boolean allows(String username) {
        return allowed.isEmpty() || allowed.contains(username.toLowerCase(Locale.ROOT));
    }

    /** Returns true if the player was rejected, so the caller stops configuring them. */
    public boolean rejectIfNotAllowed(Player player) {
        if (!enabled() || allows(player.getUsername())) {
            return false;
        }
        player.kick(Text.color(Strings.text(player, "session.beta-allowlist.kick-message")));
        LOG.info("Beta allowlist rejected {} (not on the {}-name list).", player.getUsername(), allowed.size());
        return true;
    }

    public void logState() {
        if (enabled()) {
            LOG.info("Beta allowlist ACTIVE: {} allowed username(s). Everyone else is kicked at login.", allowed.size());
        } else {
            LOG.info("Beta allowlist off (SANDBOX_ALLOWLIST unset): the sandbox is open to everyone.");
        }
    }
}
