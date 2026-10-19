package com.mythicmc.sandboxmc.engine.function;

import com.google.gson.reflect.TypeToken;
import com.mythicmc.sandboxmc.engine.ActionInstance;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.util.HouseJsonStore;
import com.mythicmc.sandboxmc.util.HouseDataArchive;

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

    public List<ActionInstance> get(House house, String name) {
        Map<String, List<ActionInstance>> m = files.get(house);
        return m == null ? null : m.get(name);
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
        synchronized (files) {
            Map<String, List<ActionInstance>> m = files.get(house);
            return m == null ? null : m.computeIfAbsent(name, k -> new ArrayList<>());
        }
    }

    public boolean exists(House house, String name) {
        Map<String, List<ActionInstance>> m = files.get(house);
        return m != null && m.containsKey(name);
    }

    public void delete(House house, String name) {
        synchronized (files) {
            Map<String, List<ActionInstance>> m = files.get(house);
            if (m != null) {
                m.remove(name);
            }
        }
    }

    /** True on success; no-op if the source is missing, the names match, or newName is taken. */
    public boolean rename(House house, String oldName, String newName) {
        synchronized (files) {
            Map<String, List<ActionInstance>> m = files.get(house);
            if (m == null || newName == null || oldName.equals(newName)
                    || !m.containsKey(oldName) || m.containsKey(newName)) {
                return false;
            }
            Map<String, List<ActionInstance>> rebuilt = new LinkedHashMap<>();
            for (Map.Entry<String, List<ActionInstance>> e : m.entrySet()) {
                rebuilt.put(e.getKey().equals(oldName) ? newName : e.getKey(), e.getValue());
            }
            m.clear();
            m.putAll(rebuilt);
            return true;
        }
    }

    /** Deep copy appended at the end; no-op if the source is missing or newName is blank or taken. */
    public boolean duplicate(House house, String name, String newName) {
        synchronized (files) {
            Map<String, List<ActionInstance>> m = files.get(house);
            if (m == null || newName == null || newName.isEmpty()
                    || !m.containsKey(name) || m.containsKey(newName)) {
                return false;
            }
            List<ActionInstance> source = m.get(name);
            List<ActionInstance> copy = new ArrayList<>(source.size());
            for (ActionInstance a : source) {
                copy.add(new ActionInstance(a.typeId, a.params == null ? null : a.params.deepCopy()));
            }
            m.put(newName, copy);
            return true;
        }
    }

    public Collection<String> names(House house) {
        Map<String, List<ActionInstance>> m = files.get(house);
        return m == null ? List.of() : new ArrayList<>(m.keySet());
    }

    public void save(House house) {
        files.save(house);
    }

    public void saveAll() {
        files.saveAll();
    }
}
