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
import java.util.ArrayList;
import java.util.List;

/**
 * NPCs lifted into a placeable item but not yet placed back: the safety net so a dropped or lost item never destroys
 * the NPC (/npcs lists them as picked up). remove() is the single consume point and returns whether the id was still
 * present, so a stale or duplicated pickup item cannot spawn a second copy. Persists eagerly on every mutation
 * (stored-npcs.json) so a crash after a pickup keeps the NPC.
 */
public final class StoredNpcStore {

    private static final Logger LOGGER = LoggerFactory.getLogger(StoredNpcStore.class);
    private static final Gson GSON = new Gson();
    private static final Type LIST_TYPE = new TypeToken<List<StoredNpc>>() {}.getType();

    public record StoredNpc(String id, EntitySnapshot snapshot) {
    }

    private final Path file;
    private final List<StoredNpc> entries;

    StoredNpcStore(Path houseDir) {
        this.file = houseDir.resolve("stored-npcs.json");
        this.entries = load();
    }

    public synchronized List<StoredNpc> all() {
        return List.copyOf(entries);
    }

    public synchronized boolean isEmpty() {
        return entries.isEmpty();
    }

    public synchronized void add(String id, EntitySnapshot snapshot) {
        entries.add(new StoredNpc(id, snapshot));
        save();
    }

    public synchronized boolean remove(String id) {
        boolean removed = entries.removeIf(entry -> entry.id().equals(id));
        if (removed) {
            save();
        }
        return removed;
    }

    private List<StoredNpc> load() {
        if (!Files.exists(file)) {
            return new ArrayList<>();
        }
        try {
            List<StoredNpc> loaded = GSON.fromJson(Files.readString(file), LIST_TYPE);
            return loaded == null ? new ArrayList<>() : new ArrayList<>(loaded);
        } catch (IOException | RuntimeException e) {
            LOGGER.warn("Failed to read stored NPCs from {}: {}", file, e.getMessage());
            return new ArrayList<>();
        }
    }

    private void save() {
        try {
            Files.createDirectories(file.getParent());
            AtomicWrite.writeString(file, GSON.toJson(entries, LIST_TYPE));
        } catch (IOException e) {
            LOGGER.error("Failed to write stored NPCs to {}: {}", file, e.getMessage());
        }
    }
}
