package com.mythicmc.sandboxmc.engine.function;

import com.google.gson.reflect.TypeToken;
import com.mythicmc.sandboxmc.engine.ActionInstance;
import com.mythicmc.sandboxmc.engine.preset.PresetLibrary;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.util.HouseJsonStore;
import com.mythicmc.sandboxmc.util.HouseDataArchive;

import net.minestom.server.item.Material;

import java.lang.reflect.Type;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/** Insertion-ordered; each list is mutated in place by ActionListEditor, so the live list is handed out. */
public final class FunctionStore {

    private static final Type MAP_TYPE = new TypeToken<LinkedHashMap<String, List<ActionInstance>>>() {}.getType();

    private final HouseJsonStore<Map<String, List<ActionInstance>>> files;
    // Keyed by (house, name), not house alone: a house ships several default functions, and a house-only
    // key would let the first suppress the rest.
    private final Set<String> seeded = ConcurrentHashMap.newKeySet();

    public HouseDataArchive.Store archiveStore() {
        return files;
    }

    public void forgetSeeds(String key) {
        seeded.removeIf(seed -> seed.startsWith(key + "/"));
    }

    public FunctionStore(Path dir) {
        this.files = new HouseJsonStore<>(dir, "functions", MAP_TYPE, LinkedHashMap::new);
    }

    public void preload(House house) {
        files.get(house);
    }

    /** The house's functions as a library; functions persist on flush and shutdown, not per edit. */
    private PresetLibrary library(House house) {
        return new PresetLibrary("functions", Material.WRITABLE_BOOK, () -> files.get(house), files, () -> {});
    }

    public List<ActionInstance> get(House house, String name) {
        return library(house).get(name);
    }

    /**
     * Idempotent, called on every house entry. An owner who empties the body keeps the function; only
     * deleting it lets it re-seed.
     */
    public void seedDefault(House house, String name, Supplier<List<ActionInstance>> body) {
        synchronized (files) {
            if (house == null || !house.dataActive() || name == null) {
                return;
            }
            if (!seeded.add(HouseJsonStore.key(house) + "/" + name)) {
                return; // already handled this house's copy of this function this session
            }
            Map<String, List<ActionInstance>> m = files.get(house);
            if (m != null && !m.containsKey(name)) {
                // Copy into a mutable list: the editor mutates the seeded body in place, and List.of threw
                // on "add action".
                m.put(name, new ArrayList<>(body.get()));
            }
        }
    }

    public List<ActionInstance> create(House house, String name) {
        return library(house).create(name);
    }

    public boolean exists(House house, String name) {
        return library(house).exists(name);
    }

    public void delete(House house, String name) {
        library(house).delete(name);
    }

    /** True on success; no-op if the source is missing, the names match, or newName is taken. */
    public boolean rename(House house, String oldName, String newName) {
        return library(house).rename(oldName, newName);
    }

    /** Deep copy appended at the end; no-op if the source is missing or newName is blank or taken. */
    public boolean duplicate(House house, String name, String newName) {
        return library(house).duplicate(name, newName);
    }

    public Collection<String> names(House house) {
        return library(house).names();
    }

    public void save(House house) {
        files.save(house);
    }

    public void saveAll() {
        files.saveAll();
    }
}
