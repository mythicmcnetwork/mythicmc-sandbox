package com.mythicmc.sandboxmc.build.support;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class CounterOfIdenticalEvents {
    private final long expiryMillis;
    private final Map<UUID, Entry> entries = new ConcurrentHashMap<>();

    public CounterOfIdenticalEvents(long expiry, TimeUnit unit) {
        this.expiryMillis = unit.toMillis(expiry);
    }

    public int count(UUID uuid, Object event) {
        long now = System.currentTimeMillis();
        Entry entry = entries.get(uuid);
        if (entry == null || now - entry.lastWrite > expiryMillis || !Objects.equals(event, entry.event)) {
            entry = new Entry(event);
        }
        entry.lastWrite = now;
        entries.put(uuid, entry);
        return entry.counter.incrementAndGet();
    }

    private static final class Entry {
        private final Object event;
        private long lastWrite;
        private final AtomicInteger counter = new AtomicInteger();

        private Entry(Object event) {
            this.event = event;
        }
    }
}
