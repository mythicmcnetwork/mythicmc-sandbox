package com.mythicmc.sandboxmc.build.support.cooldown;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public class CooldownMap<K, C extends AbstractCooldown> {
    private final Map<K, C> cooldowns = new ConcurrentHashMap<>();
    private final Supplier<C> factory;

    public CooldownMap(Supplier<C> factory) {
        this.factory = factory;
    }

    public C get(K key) {
        return cooldowns.computeIfAbsent(key, _ -> factory.get());
    }

    public void forget(K key) {
        cooldowns.remove(key);
    }
}
