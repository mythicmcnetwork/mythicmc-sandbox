package com.mythicmc.sandboxmc.particle;

import com.mythicmc.sandboxmc.util.AtomicWrite;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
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
 * Each player's cosmetic-particle state. The "see others' trails" toggle is a durable preference persisted to
 * {@code data/players/particle-trails.json}, written synchronously on every change.
 *
 * <p>The equipped trail is NOT personal: it is only handed out by a house's {@code set_trail} behaviour, so it is an in-memory,
 * house-scoped grant keyed to the instance it was granted in and dropped on disconnect. See {@link ActiveTrail}.</p>
 */
public final class ParticleStore {

    private static final Logger LOGGER = LoggerFactory.getLogger(ParticleStore.class);
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type MAP_TYPE = new TypeToken<HashMap<String, Prefs>>() {}.getType();

    public static final class Prefs {
        boolean showOthers = true;

        Prefs() {
        }
    }

    /**
     * A live house-scoped trail grant. {@code scope} is the id of the instance set_trail ran in; {@code trailId} is the
     * catalog preset id, null for a studio-built spec.
     */
    private record ActiveTrail(ParticleSpec spec, String trailId, UUID scope) {
    }

    private final Path file;
    private final Map<String, Prefs> prefs = new ConcurrentHashMap<>();
    private final Map<String, ActiveTrail> trails = new ConcurrentHashMap<>();
    private final Object writeLock = new Object();

    public ParticleStore(Path file) {
        this.file = file;
        load();
    }

    private void load() {
        if (!Files.isRegularFile(file)) {
            return;
        }
        try {
            Map<String, Prefs> loaded = GSON.fromJson(Files.readString(file), MAP_TYPE);
            if (loaded != null) {
                loaded.forEach((k, v) -> {
                    if (k != null && v != null) {
                        prefs.put(k, v);
                    }
                });
            }
        } catch (IOException | RuntimeException e) {
            LOGGER.error("Failed to load particle trails from {}: {}", file, e.getMessage());
        }
    }

    private Prefs mutablePrefs(UUID player) {
        return prefs.computeIfAbsent(player.toString(), k -> new Prefs());
    }

    public String trailId(UUID player) {
        ActiveTrail t = trails.get(player.toString());
        return t == null ? null : t.trailId();
    }

    public ParticleSpec trailSpec(UUID player) {
        ActiveTrail t = trails.get(player.toString());
        return t == null ? null : t.spec();
    }

    public UUID trailScope(UUID player) {
        ActiveTrail t = trails.get(player.toString());
        return t == null ? null : t.scope();
    }

    public void setTrail(UUID player, String effectId, UUID scope) {
        if (effectId == null || effectId.isBlank()) {
            clearTrail(player);
            return;
        }
        trails.put(player.toString(), new ActiveTrail(ParticleCatalog.spec(effectId), effectId, scope));
    }

    public void setTrailSpec(UUID player, ParticleSpec spec, UUID scope) {
        if (spec == null) {
            clearTrail(player);
            return;
        }
        trails.put(player.toString(), new ActiveTrail(spec.copy(), null, scope));
    }

    public void clearTrail(UUID player) {
        trails.remove(player.toString());
    }

    public boolean showOthers(UUID player) {
        Prefs p = prefs.get(player.toString());
        return p == null || p.showOthers;
    }

    public void setShowOthers(UUID player, boolean show) {
        mutablePrefs(player).showOthers = show;
        saveAll();
    }

    public void saveAll() {
        synchronized (writeLock) {
            try {
                Path parent = file.getParent();
                if (parent != null) {
                    Files.createDirectories(parent);
                }
                AtomicWrite.writeString(file, GSON.toJson(new HashMap<>(prefs), MAP_TYPE));
            } catch (IOException | RuntimeException e) {
                LOGGER.error("Failed to save particle trails to {}: {}", file, e.getMessage());
            }
        }
    }
}
