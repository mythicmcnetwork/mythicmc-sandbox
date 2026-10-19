package com.mythicmc.sandboxmc.core.gui.support;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class ThrottleCooldownMap<K> {
    private final long cooldownMillis;
    private final Map<K, Cooldown> cooldowns = new ConcurrentHashMap<>();

    public ThrottleCooldownMap(int ignoredBurst, long cooldownMillis, long ignoredRetentionMillis) {
        this.cooldownMillis = cooldownMillis;
    }

    public Cooldown get(K key) {
        return cooldowns.computeIfAbsent(key, _ -> new Cooldown());
    }

    public final class Cooldown {
        private long nextAllowed;

        public boolean procIfPossible() {
            long now = System.currentTimeMillis();
            if (now < nextAllowed) {
                return false;
            }
            nextAllowed = now + cooldownMillis;
            return true;
        }
    }
}
