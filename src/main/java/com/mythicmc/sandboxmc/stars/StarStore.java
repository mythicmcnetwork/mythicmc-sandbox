package com.mythicmc.sandboxmc.stars;

import com.mythicmc.sandboxmc.util.AtomicWrite;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Each player's Sandbox Star balance and the ISO week last granted, as one {@code uuid -> {balance, week}} JSON map. Safe off the tick; writes flush immediately and on shutdown.
 */
public final class StarStore {

    private static final Logger LOGGER = LoggerFactory.getLogger(StarStore.class);
    private static final Gson GSON = new Gson();
    private static final Type MAP_TYPE = new TypeToken<Map<String, Entry>>() {}.getType();

    /**
     * Per-player record. Paid visitors are kept per owner, not per plot, so recreating a sandbox does not pay again.
     */
    private static final class Entry {
        int balance;
        String week;
        java.util.Set<String> paidVisitors;
    }

    private final Path file;
    private final Map<UUID, Entry> data = new ConcurrentHashMap<>();

    public StarStore(Path file) {
        this.file = file;
        load();
    }

    private void load() {
        if (!Files.exists(file)) {
            return;
        }
        try {
            Map<String, Entry> raw = GSON.fromJson(Files.readString(file), MAP_TYPE);
            if (raw != null) {
                raw.forEach((id, entry) -> {
                    if (entry == null) {
                        return;
                    }
                    try {
                        data.put(UUID.fromString(id), entry);
                    } catch (IllegalArgumentException ignored) {
                    }
                });
            }
        } catch (IOException | RuntimeException e) {
            LOGGER.warn("Failed to read star data from {}: {}", file, e.getMessage());
        }
    }

    private Entry entry(UUID player) {
        return data.computeIfAbsent(player, id -> new Entry());
    }

    public int balance(UUID player) {
        Entry e = data.get(player);
        return e == null ? 0 : e.balance;
    }

    public synchronized void add(UUID player, int amount) {
        if (amount <= 0) {
            return;
        }
        entry(player).balance += amount;
        saveLater();
    }

    public synchronized boolean trySpend(UUID player, int amount) {
        if (amount <= 0) {
            return false;
        }
        Entry e = entry(player);
        if (e.balance < amount) {
            return false;
        }
        e.balance -= amount;
        saveLater();
        return true;
    }

    public String lastGrantWeek(UUID player) {
        Entry e = data.get(player);
        return e == null ? null : e.week;
    }

    public synchronized void setGrantWeek(UUID player, String week) {
        entry(player).week = week;
        saveLater();
    }

    /**
     * Grant {@code amount} for {@code week} once, in one step and one save, so a crash between credit and stamp cannot pay twice.
     */
    public synchronized java.util.OptionalInt grantWeek(UUID player, String week, int amount) {
        Entry e = entry(player);
        if (week.equals(e.week)) {
            return java.util.OptionalInt.empty();
        }
        e.balance += amount;
        e.week = week;
        saveLater();
        return java.util.OptionalInt.of(e.balance);
    }

    /**
     * Pay {@code owner} for {@code visitor}'s first visit to any of their sandboxes, once ever; empty when already paid.
     */
    public synchronized java.util.OptionalInt rewardVisit(UUID owner, UUID visitor, int amount) {
        Entry e = entry(owner);
        if (e.paidVisitors == null) {
            e.paidVisitors = new java.util.HashSet<>();
        }
        if (!e.paidVisitors.add(visitor.toString())) {
            return java.util.OptionalInt.empty();
        }
        e.balance += amount;
        saveLater();
        return java.util.OptionalInt.of(e.balance);
    }

    // Single coalescing writer: a burst is one write and the whole-file rewrite never runs on the tick.
    private final java.util.concurrent.ExecutorService writer = java.util.concurrent.Executors.newSingleThreadExecutor(
            Thread.ofPlatform().daemon().name("star-store-writer").factory());
    private final java.util.concurrent.atomic.AtomicBoolean writeQueued = new java.util.concurrent.atomic.AtomicBoolean();

    private void saveLater() {
        if (writeQueued.compareAndSet(false, true)) {
            writer.execute(() -> {
                writeQueued.set(false);
                save();
            });
        }
    }

    void awaitWrites() throws InterruptedException, java.util.concurrent.ExecutionException {
        writer.submit(() -> { }).get();
    }

    private final Object writeLock = new Object();

    /** Snapshots under the store lock, writes outside it, so mutations never wait on the disk. Writes stay in order. */
    public void save() {
        synchronized (writeLock) {
            String json;
            synchronized (this) {
                Map<String, Entry> raw = new HashMap<>();
                data.forEach((id, entry) -> raw.put(id.toString(), entry));
                json = GSON.toJson(raw, MAP_TYPE);
            }
            write(json);
        }
    }

    private void write(String json) {
        try {
            Files.createDirectories(file.getParent());
            AtomicWrite.writeString(file, json);
        } catch (IOException e) {
            LOGGER.error("Failed to write star data to {}: {}", file, e.getMessage());
        }
    }
}
