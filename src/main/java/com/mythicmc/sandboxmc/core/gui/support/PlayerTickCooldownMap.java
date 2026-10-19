package com.mythicmc.sandboxmc.core.gui.support;

import net.minestom.server.entity.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class PlayerTickCooldownMap {
    private final long cooldownMillis;
    private final Map<UUID, Cooldown> cooldowns = new ConcurrentHashMap<>();

    public PlayerTickCooldownMap(int ticks) {
        this.cooldownMillis = Math.max(1, ticks) * 50L;
    }

    public Cooldown get(Player player) {
        return cooldowns.computeIfAbsent(player.getUuid(), _ -> new Cooldown());
    }

    public final class Cooldown {
        private long nextAllowed;

        public boolean cooldownIfPossible() {
            long now = System.currentTimeMillis();
            if (now < nextAllowed) {
                return false;
            }
            nextAllowed = now + cooldownMillis;
            return true;
        }

        public boolean isOnCooldown() {
            return System.currentTimeMillis() < nextAllowed;
        }

        public void cooldown() {
            nextAllowed = System.currentTimeMillis() + cooldownMillis;
        }
    }
}
