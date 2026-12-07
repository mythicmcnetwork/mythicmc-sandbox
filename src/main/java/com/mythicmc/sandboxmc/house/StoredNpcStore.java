package com.mythicmc.sandboxmc.house;

import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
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
        List<StoredNpc> loaded = JsonFile.read(file, LIST_TYPE);
        return loaded == null ? new ArrayList<>() : new ArrayList<>(loaded);
    }

    private void save() {
        JsonFile.write(file, entries, LIST_TYPE);
    }
}
