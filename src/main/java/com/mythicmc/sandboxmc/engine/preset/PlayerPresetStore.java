package com.mythicmc.sandboxmc.engine.preset;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.mythicmc.sandboxmc.engine.ActionInstance;
import com.mythicmc.sandboxmc.util.AtomicWrite;
import net.minestom.server.item.Material;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Personal library, travels with the player across houses. Loaded whole into a ConcurrentHashMap; inner
 * maps keep creation order; every change writes the whole file.
 */
public final class PlayerPresetStore {

    private static final Logger LOGGER = LoggerFactory.getLogger(PlayerPresetStore.class);
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type MAP_TYPE =
            new TypeToken<Map<String, Map<String, List<ActionInstance>>>>() {}.getType();

    private final Path file;
    private final Map<String, Map<String, List<ActionInstance>>> byPlayer = new ConcurrentHashMap<>();
    private final Object writeLock = new Object();

    public PlayerPresetStore(Path file) {
        this.file = file;
        if (!Files.isRegularFile(file)) {
            return;
        }
        try {
            Map<String, Map<String, List<ActionInstance>>> loaded = GSON.fromJson(Files.readString(file), MAP_TYPE);
            if (loaded != null) {
                loaded.forEach((k, v) -> {
                    if (k != null && v != null) byPlayer.put(k, new LinkedHashMap<>(v));
                });
            }
        } catch (IOException | RuntimeException e) {
            LOGGER.error("Failed to load player presets from {}: {}", file, e.getMessage());
        }
    }

    public void saveAll() {
        synchronized (writeLock) {
            try {
                Path parent = file.getParent();
                if (parent != null) {
                    Files.createDirectories(parent);
                }
                AtomicWrite.writeString(file, GSON.toJson(byPlayer, MAP_TYPE));
            } catch (IOException | RuntimeException e) {
                LOGGER.error("Failed to save player presets to {}: {}", file, e.getMessage());
            }
        }
    }

    public PresetLibrary library(UUID player) {
        return new PresetLibrary("personal", Material.BUNDLE,
                () -> byPlayer.computeIfAbsent(player.toString(), k -> new LinkedHashMap<>()), this, this::saveAll);
    }
}
