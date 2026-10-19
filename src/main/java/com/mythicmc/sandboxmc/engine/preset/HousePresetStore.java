package com.mythicmc.sandboxmc.engine.preset;

import com.google.gson.reflect.TypeToken;
import com.mythicmc.sandboxmc.engine.ActionInstance;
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

/**
 * Unlike functions, presets persist on every edit via save(House) so a bundle survives a crash; saveAll()
 * on shutdown is a backstop.
 */
public final class HousePresetStore {

    private static final Type MAP_TYPE = new TypeToken<LinkedHashMap<String, List<ActionInstance>>>() {}.getType();

    private final HouseJsonStore<Map<String, List<ActionInstance>>> files;

    public HouseDataArchive.Store archiveStore() {
        return files;
    }

    public HousePresetStore(Path dir) {
        this.files = new HouseJsonStore<>(dir, "presets", MAP_TYPE, LinkedHashMap::new);
    }

    public List<ActionInstance> get(House house, String name) {
        Map<String, List<ActionInstance>> m = files.get(house);
        return m == null ? null : m.get(name);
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

    public boolean duplicate(House house, String name, String newName) {
        synchronized (files) {
            Map<String, List<ActionInstance>> m = files.get(house);
            if (m == null || newName == null || newName.isEmpty()
                    || !m.containsKey(name) || m.containsKey(newName)) {
                return false;
            }
            m.put(newName, Presets.deepCopy(m.get(name)));
            return true;
        }
    }

    public Collection<String> names(House house) {
        Map<String, List<ActionInstance>> m = files.get(house);
        return m == null ? List.of() : new ArrayList<>(m.keySet());
    }

    public void saveAll() {
        files.saveAll();
    }

    public void save(House house) {
        files.save(house);
    }

    public PresetLibrary library(House house) {
        return new PresetLibrary() {
            @Override public String label() {
                return "house";
            }
            @Override public Material icon() {
                return Material.fromKey("minecraft:ender_chest");
            }
            @Override public Collection<String> names() {
                return HousePresetStore.this.names(house);
            }
            @Override public List<ActionInstance> get(String name) {
                return HousePresetStore.this.get(house, name);
            }
            @Override public boolean exists(String name) {
                return HousePresetStore.this.exists(house, name);
            }
            @Override public List<ActionInstance> create(String name) {
                List<ActionInstance> body = HousePresetStore.this.create(house, name);
                save();
                return body;
            }
            @Override public void delete(String name) {
                HousePresetStore.this.delete(house, name);
                save();
            }
            @Override public boolean rename(String from, String to) {
                boolean ok = HousePresetStore.this.rename(house, from, to);
                if (ok) {
                    save();
                }
                return ok;
            }
            @Override public boolean duplicate(String from, String to) {
                boolean ok = HousePresetStore.this.duplicate(house, from, to);
                if (ok) {
                    save();
                }
                return ok;
            }
            @Override public void save() {
                HousePresetStore.this.save(house);
            }
        };
    }
}
