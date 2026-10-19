package com.mythicmc.sandboxmc.house;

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

public final class LastHouseStore {

    private static final Logger LOGGER = LoggerFactory.getLogger(LastHouseStore.class);
    private static final Gson GSON = new Gson();
    private static final Type MAP_TYPE = new TypeToken<Map<String, Integer>>() {}.getType();

    private final Path file;
    private final Map<UUID, Integer> slots = new ConcurrentHashMap<>();

    public LastHouseStore(Path file) {
        this.file = file;
        load();
    }

    private void load() {
        if (!Files.exists(file)) {
            return;
        }
        try {
            Map<String, Integer> raw = GSON.fromJson(Files.readString(file), MAP_TYPE);
            if (raw != null) {
                raw.forEach((id, slot) -> {
                    if (slot != null && HouseManager.isValidSlot(slot)) {
                        try {
                            slots.put(UUID.fromString(id), slot);
                        } catch (IllegalArgumentException ignored) {
                            // skip malformed uuid keys rather than failing the whole load
                        }
                    }
                });
            }
        } catch (IOException | RuntimeException e) {
            LOGGER.warn("Failed to read last-house data from {}: {}", file, e.getMessage());
        }
    }

    public int slotFor(UUID player) {
        return slots.getOrDefault(player, 1);
    }

    public void set(UUID player, int slot) {
        if (!HouseManager.isValidSlot(slot)) {
            return;
        }
        Integer previous = slots.put(player, slot);
        if (previous != null && previous == slot) {
            return;
        }
        save();
    }

    private synchronized void save() {
        Map<String, Integer> raw = new HashMap<>();
        slots.forEach((id, slot) -> raw.put(id.toString(), slot));
        try {
            Files.createDirectories(file.getParent());
            AtomicWrite.writeString(file, GSON.toJson(raw, MAP_TYPE));
        } catch (IOException e) {
            LOGGER.error("Failed to write last-house data to {}: {}", file, e.getMessage());
        }
    }
}
