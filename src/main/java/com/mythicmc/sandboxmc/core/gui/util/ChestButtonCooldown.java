package com.mythicmc.sandboxmc.core.gui.util;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ChestButtonCooldown {
    private final Map<UUID, Long> nextUse = new ConcurrentHashMap<>();
    private final long millis;

    public ChestButtonCooldown(Duration duration) {
        this.millis = duration.toMillis();
    }

    public boolean cooldownIfPossible(UUID playerId) {
        long now = System.currentTimeMillis();
        Long next = nextUse.get(playerId);
        if (next != null && next > now) {
            return false;
        }
        nextUse.put(playerId, now + millis);
        return true;
    }
}
