package com.mythicmc.sandboxmc.engine.stat;

import com.mythicmc.sandboxmc.util.AtomicWrite;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * A scope is an opaque key: <owner>-<slot> for a house, world-<id> for a shared world (a UUID owner is never
 * "world"). Loaded lazily; written only by saveAll() on shutdown.
 * Threading: mutators run on instance tick threads while menus read aggregates on the event thread, so every
 * ScopeStats access synchronizes on it and aggregates return copies.
 */
public final class StatStore implements com.mythicmc.sandboxmc.util.HouseDataArchive.Store {

    private static final Logger LOGGER = LoggerFactory.getLogger(StatStore.class);
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String EXT = ".json";

    static final class ScopeStats {
        Map<String, Map<String, Double>> players = new HashMap<>();
        Map<String, Double> globals = new HashMap<>();
        transient Map<String, List<Map.Entry<UUID, Double>>> rankings = new HashMap<>();
    }

    private final Path dir;
    private final Map<String, ScopeStats> byScope = new ConcurrentHashMap<>();

    public StatStore(Path dir) {
        this.dir = dir;
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not create stats dir " + dir, e);
        }
    }

    /** f's result for the scope's stats, under their lock; def when there is no scope. */
    private <T> T on(String scope, T def, Function<ScopeStats, T> f) {
        ScopeStats hs = stats(scope);
        if (hs == null) {
            return def;
        }
        synchronized (hs) {
            return f.apply(hs);
        }
    }

    private static double value(Map<String, Double> m, String key, double def) {
        Double v = m == null ? null : m.get(key);
        return v == null ? def : v;
    }

    public synchronized double getPlayer(UUID player, String scope, String key, double def) {
        return player == null ? def : on(scope, def, hs -> value(hs.players.get(player.toString()), key, def));
    }

    public synchronized double getGlobal(String scope, String key, double def) {
        return on(scope, def, hs -> value(hs.globals, key, def));
    }

    public synchronized void setPlayer(UUID player, String scope, String key, double value) {
        if (player == null) return;
        on(scope, null, hs -> {
            Double previous = hs.players.computeIfAbsent(player.toString(), k -> new HashMap<>()).put(key, value);
            if (previous == null || Double.compare(previous, value) != 0) hs.rankings.remove(key);
            return null;
        });
    }

    public synchronized void setGlobal(String scope, String key, double value) {
        on(scope, null, hs -> hs.globals.put(key, value));
    }

    public synchronized Set<String> allKeys(String scope) {
        return on(scope, Set.of(), hs -> {
            Set<String> keys = new HashSet<>(hs.globals.keySet());
            hs.players.values().forEach(m -> keys.addAll(m.keySet()));
            return keys;
        });
    }

    /** The scope's players by the key's value, highest first, cached until a value changes; n <= 0 is all. */
    public synchronized List<Map.Entry<UUID, Double>> topPlayers(String scope, String key, int n) {
        List<Map.Entry<UUID, Double>> all = on(scope, List.of(), hs -> hs.rankings.computeIfAbsent(key, k -> {
            List<Map.Entry<UUID, Double>> sorted = new ArrayList<>();
            playerValues(scope, key).forEach((player, value) -> sorted.add(Map.entry(player, value)));
            sorted.sort(Map.Entry.<UUID, Double>comparingByValue().reversed());
            return List.copyOf(sorted);
        }));
        return n > 0 && all.size() > n ? all.subList(0, n) : all;
    }

    /** Players whose id is not a UUID are skipped. */
    public synchronized Map<UUID, Double> playerValues(String scope, String key) {
        return on(scope, Map.of(), hs -> {
            Map<UUID, Double> out = new HashMap<>();
            hs.players.forEach((id, m) -> {
                Double v = m.get(key);
                if (v == null) return;
                try {
                    out.put(UUID.fromString(id), v);
                } catch (IllegalArgumentException notAPlayer) {
                    // a hand-edited file's stray key, skipped as documented
                }
            });
            return out;
        });
    }

    public synchronized void deleteKey(String scope, String key) {
        on(scope, null, hs -> {
            hs.rankings.remove(key);
            hs.globals.remove(key);
            hs.players.values().forEach(m -> m.remove(key));
            return null;
        });
    }

    public synchronized void saveAll() {
        LOGGER.info("Saving stats for {} loaded scope(s)...", byScope.size());
        byScope.forEach(this::saveOne);
    }

    @Override
    public Path file(String key) { return dir.resolve(key + EXT); }

    @Override
    public synchronized void flushForArchive(String key) throws IOException {
        ScopeStats hs = byScope.get(key);
        if (hs != null) AtomicWrite.writeString(file(key), GSON.toJson(hs));
    }

    @Override
    public synchronized void forget(String key) { byScope.remove(key); }

    private synchronized void saveOne(String key, ScopeStats hs) {
        if (byScope.get(key) != hs) return;
        // Serialize inside the guard and catch RuntimeException too: one scope Gson chokes on must not cost
        // every later scope in the sweep.
        try {
            String json;
            synchronized (hs) {
                json = GSON.toJson(hs);
            }
            AtomicWrite.writeString(dir.resolve(key + EXT), json);
        } catch (IOException | RuntimeException e) {
            LOGGER.error("Failed to write stats for {}: {}", key, e.getMessage());
        }
    }

    private ScopeStats stats(String scope) {
        return scope == null ? null : byScope.computeIfAbsent(scope, this::load);
    }

    private ScopeStats load(String key) {
        Path file = dir.resolve(key + EXT);
        if (Files.exists(file)) {
            try {
                ScopeStats hs = GSON.fromJson(Files.readString(file), ScopeStats.class);
                if (hs != null) {
                    if (hs.players == null) {
                        hs.players = new HashMap<>();
                    }
                    if (hs.globals == null) {
                        hs.globals = new HashMap<>();
                    }
                    return hs;
                }
            } catch (IOException | RuntimeException e) {
                LOGGER.warn("Failed to read stats {}: {}", file, e.getMessage());
            }
        }
        return new ScopeStats();
    }
}
