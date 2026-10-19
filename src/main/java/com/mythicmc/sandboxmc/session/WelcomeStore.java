package com.mythicmc.sandboxmc.session;

import com.mythicmc.sandboxmc.util.AtomicWrite;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Persisted as one JSON array of uuids. Minestom's
 * isFirstSpawn() is first-per-session only.
 */
public final class WelcomeStore {

    private static final Logger LOGGER = LoggerFactory.getLogger(WelcomeStore.class);
    private static final Gson GSON = new Gson();
    private static final Type LIST_TYPE = new TypeToken<List<String>>() {}.getType();

    private final Path file;
    private final Set<UUID> seen = ConcurrentHashMap.newKeySet();

    public WelcomeStore(Path file) {
        this.file = file;
        load();
    }

    private void load() {
        if (!Files.exists(file)) {
            return;
        }
        try {
            List<String> raw = GSON.fromJson(Files.readString(file), LIST_TYPE);
            if (raw != null) {
                for (String id : raw) {
                    if (id == null) {
                        continue;
                    }
                    try {
                        seen.add(UUID.fromString(id));
                    } catch (IllegalArgumentException ignored) {
                        // skip malformed uuid entries rather than failing the whole load
                    }
                }
            }
        } catch (IOException | RuntimeException e) {
            LOGGER.warn("Failed to read welcome data from {}: {}", file, e.getMessage());
        }
    }

    /** Records it so it never returns true again. */
    public boolean firstTime(UUID player) {
        if (!seen.add(player)) {
            return false; // already welcomed
        }
        save();
        return true;
    }

    public boolean hasSeen(UUID player) { return seen.contains(player); }

    private synchronized void save() {
        try {
            Files.createDirectories(file.getParent());
            AtomicWrite.writeString(file, GSON.toJson(new ArrayList<>(seen), LIST_TYPE));
        } catch (IOException e) {
            LOGGER.error("Failed to write welcome data to {}: {}", file, e.getMessage());
        }
    }
}
