package com.mythicmc.sandboxmc.house;

import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class LastHouseStore {

    private static final Type MAP_TYPE = new TypeToken<Map<String, Integer>>() {}.getType();

    private final Path file;
    private final Map<UUID, Integer> slots = new ConcurrentHashMap<>();

    public LastHouseStore(Path file) {
        this.file = file;
        load();
    }

    private void load() {
        Map<String, Integer> raw = JsonFile.read(file, MAP_TYPE);
        if (raw == null) {
            return;
        }
        raw.forEach((id, slot) -> {
            UUID player = HouseManager.parseUuid(id);
            // A malformed key or slot is skipped rather than failing the whole load.
            if (player != null && slot != null && HouseManager.isValidSlot(slot)) {
                slots.put(player, slot);
            }
        });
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
        JsonFile.write(file, raw, MAP_TYPE);
    }
}
