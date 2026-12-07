package com.mythicmc.sandboxmc.util;

import com.mythicmc.sandboxmc.house.House;

import java.lang.reflect.Type;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/** A house's id-keyed entries in one JSON map per house; every mutation persists immediately. */
public abstract class HouseIdStore<V> {

    private final HouseJsonStore<Map<String, V>> files;

    protected HouseIdStore(Path root, String what, Type mapType) {
        this.files = new HouseJsonStore<>(root, what, mapType, LinkedHashMap::new);
    }

    public HouseDataArchive.Store archiveStore() {
        return files;
    }

    protected Map<String, V> all(House house) {
        return files.get(house);
    }

    public V get(House house, String id) {
        return all(house).get(id);
    }

    protected V put(House house, String id, V value) {
        all(house).put(id, value);
        save(house);
        return value;
    }

    public void delete(House house, String id) {
        all(house).remove(id);
        save(house);
    }

    public void save(House house) {
        files.save(house);
    }

    public void saveAll() {
        files.saveAll();
    }
}
