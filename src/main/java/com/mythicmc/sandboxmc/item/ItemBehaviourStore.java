package com.mythicmc.sandboxmc.item;

import com.google.gson.reflect.TypeToken;
import com.mythicmc.sandboxmc.engine.Behaviour;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.util.HouseJsonStore;
import com.mythicmc.sandboxmc.util.HouseDataArchive;

import java.lang.reflect.Type;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;

/**
 * The engine {@link Behaviour}s of a house's custom items, keyed by {@link CustomItemStore} id, one map per house under {@code data/sandbox/item-behaviours/}; disk work belongs to {@link HouseJsonStore}. Lists are handed out live for the editor to mutate in place.
 */
public final class ItemBehaviourStore {

    private static final Type MAP_TYPE = new TypeToken<LinkedHashMap<Integer, List<Behaviour>>>() {}.getType();

    private final HouseJsonStore<Map<Integer, List<Behaviour>>> files;

    public HouseDataArchive.Store archiveStore() {
        return files;
    }

    public ItemBehaviourStore(Path dir) {
        this.files = new HouseJsonStore<>(dir, "item behaviours", MAP_TYPE, LinkedHashMap::new,
                UnaryOperator.identity(), ItemBehaviourStore::withoutEmpty);
    }

    public List<Behaviour> get(House house, int id) {
        Map<Integer, List<Behaviour>> m = files.get(house);
        return m == null ? null : m.get(id);
    }

    /**
     * The live list, created if absent; editor changes persist on the next {@link #saveAll}.
     */
    public List<Behaviour> getOrCreate(House house, int id) {
        synchronized (files) {
            Map<Integer, List<Behaviour>> m = files.get(house);
            return m == null ? null : m.computeIfAbsent(id, k -> new ArrayList<>());
        }
    }

    public void delete(House house, int id) {
        synchronized (files) {
            Map<Integer, List<Behaviour>> m = files.get(house);
            if (m != null) {
                m.remove(id);
            }
        }
    }

    public void saveAll() {
        files.saveAll();
    }

    /**
     * The copy for disk, without empty lists (merely browsing an item creates its live list).
     */
    private static Map<Integer, List<Behaviour>> withoutEmpty(Map<Integer, List<Behaviour>> items) {
        Map<Integer, List<Behaviour>> pruned = new LinkedHashMap<>();
        items.forEach((id, list) -> {
            if (list != null && !list.isEmpty()) {
                pruned.put(id, list);
            }
        });
        return pruned;
    }
}
