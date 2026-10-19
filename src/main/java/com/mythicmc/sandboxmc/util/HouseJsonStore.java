package com.mythicmc.sandboxmc.util;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mythicmc.sandboxmc.house.House;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

/**
 * One JSON file per house keyed {@code <owner-uuid>-<slot>}, loaded lazily and flushed on shutdown.
 * Failures are logged, never thrown, so {@link #saveAll} reaches every house.
 * Serialization runs under this store's monitor; a store mutating from several threads guards with {@code synchronized (files)}.
 */
public final class HouseJsonStore<V> implements HouseDataArchive.Store {

    private static final Logger LOGGER = LoggerFactory.getLogger(HouseJsonStore.class);
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String EXT = ".json";

    private final Path dir;
    private final String what;
    private final Type type;
    private final Supplier<V> empty;
    private final UnaryOperator<V> onLoad;
    private final UnaryOperator<V> onSave;
    private final Map<String, V> byHouse = new ConcurrentHashMap<>();

    public HouseJsonStore(Path dir, String what, Type type, Supplier<V> empty) {
        this(dir, what, type, empty, UnaryOperator.identity(), UnaryOperator.identity());
    }

    public HouseJsonStore(Path dir, String what, Type type, Supplier<V> empty,
                          UnaryOperator<V> onLoad, UnaryOperator<V> onSave) {
        this.dir = dir;
        this.what = what;
        this.type = type;
        this.empty = empty;
        this.onLoad = onLoad;
        this.onSave = onSave;
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not create " + what + " dir " + dir, e);
        }
    }

    public synchronized V get(House house) {
        return house == null ? null : !house.dataActive() ? empty.get() : byHouse.computeIfAbsent(key(house), this::load);
    }

    public synchronized void save(House house) {
        if (house == null || !house.dataActive()) {
            return;
        }
        String key = key(house);
        V value = byHouse.get(key);
        if (value != null) {
            write(key, value);
        }
    }

    public synchronized void saveAll() {
        LOGGER.info("Saving {} for {} loaded house(s)...", what, byHouse.size());
        byHouse.forEach(this::write);
    }

    public static String key(House house) {
        return key(house.owner(), house.slot());
    }

    public static String key(java.util.UUID owner, int slot) {
        return owner + "-" + slot;
    }

    @Override
    public Path file(String key) { return dir.resolve(key + EXT); }

    @Override
    public synchronized void flushForArchive(String key) throws IOException {
        V value = byHouse.get(key);
        if (value != null) AtomicWrite.writeString(file(key), GSON.toJson(onSave.apply(value), type));
    }

    @Override
    public synchronized void forget(String key) { byHouse.remove(key); }

    private synchronized void write(String key, V value) {
        if (byHouse.get(key) != value) return;
        Path file = dir.resolve(key + EXT);
        try {
            AtomicWrite.writeString(file, GSON.toJson(onSave.apply(value), type));
        } catch (IOException | RuntimeException e) {
            LOGGER.error("Failed to write {} for {}: {}", what, key, e.getMessage());
        }
    }

    private V load(String key) {
        Path file = dir.resolve(key + EXT);
        if (!Files.isRegularFile(file)) {
            return empty.get();
        }
        try {
            V value = GSON.fromJson(Files.readString(file), type);
            if (value != null) {
                return onLoad.apply(value);
            }
        } catch (IOException | RuntimeException e) {
            LOGGER.error("Failed to read {} {}: {}", what, file, e.getMessage());
        }
        return empty.get();
    }
}
