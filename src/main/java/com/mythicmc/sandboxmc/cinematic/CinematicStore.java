package com.mythicmc.sandboxmc.cinematic;

import com.google.gson.reflect.TypeToken;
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
import java.util.function.UnaryOperator;

/** Named camera paths per house, in insertion order. Hands out the live point lists. */
public final class CinematicStore {

    private static final Type MAP_TYPE = new TypeToken<LinkedHashMap<String, List<CinematicPoint>>>() {}.getType();

    public HouseDataArchive.Store archiveStore() {
        return files;
    }

    public static final int MAX_POINTS = 64;

    private final HouseJsonStore<Map<String, List<CinematicPoint>>> files;

    public CinematicStore(Path dir) {
        this.files = new HouseJsonStore<>(dir, "cinematics", MAP_TYPE, LinkedHashMap::new,
                CinematicStore::mutableCopy, UnaryOperator.identity());
    }

    public List<CinematicPoint> get(House house, String name) {
        Map<String, List<CinematicPoint>> m = files.get(house);
        return m == null ? null : m.get(name);
    }

    public List<CinematicPoint> create(House house, String name) {
        synchronized (files) {
            Map<String, List<CinematicPoint>> m = files.get(house);
            return m == null ? null : m.computeIfAbsent(name, k -> new ArrayList<>());
        }
    }

    public boolean exists(House house, String name) {
        Map<String, List<CinematicPoint>> m = files.get(house);
        return m != null && m.containsKey(name);
    }

    public void delete(House house, String name) {
        synchronized (files) {
            Map<String, List<CinematicPoint>> m = files.get(house);
            if (m != null) {
                m.remove(name);
            }
        }
    }

    public boolean rename(House house, String oldName, String newName) {
        synchronized (files) {
            Map<String, List<CinematicPoint>> m = files.get(house);
            if (m == null || newName == null || newName.isBlank()
                    || oldName.equals(newName) || !m.containsKey(oldName) || m.containsKey(newName)) {
                return false;
            }
            Map<String, List<CinematicPoint>> rebuilt = new LinkedHashMap<>();
            m.forEach((key, value) -> rebuilt.put(key.equals(oldName) ? newName : key, value));
            m.clear();
            m.putAll(rebuilt);
            return true;
        }
    }

    public boolean duplicate(House house, String name, String newName) {
        synchronized (files) {
            Map<String, List<CinematicPoint>> m = files.get(house);
            if (m == null || newName == null || newName.isBlank()
                    || !m.containsKey(name) || m.containsKey(newName)) {
                return false;
            }
            m.put(newName, new ArrayList<>(m.get(name)));
            return true;
        }
    }

    public Collection<String> names(House house) {
        Map<String, List<CinematicPoint>> m = files.get(house);
        return m == null ? List.of() : new ArrayList<>(m.keySet());
    }

    public void save(House house) {
        files.save(house);
    }

    public void saveAll() {
        files.saveAll();
    }

    private static Map<String, List<CinematicPoint>> mutableCopy(Map<String, List<CinematicPoint>> loaded) {
        Map<String, List<CinematicPoint>> out = new LinkedHashMap<>();
        loaded.forEach((name, points) -> out.put(name, new ArrayList<>(points == null ? List.of() : points)));
        return out;
    }
}
