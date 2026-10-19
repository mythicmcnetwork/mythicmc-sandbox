package com.mythicmc.sandboxmc.gui;

import com.google.gson.reflect.TypeToken;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.util.HouseJsonStore;
import com.mythicmc.sandboxmc.util.HouseDataArchive;

import java.lang.reflect.Type;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

public final class ComponentStore {

    private static final Type MAP_TYPE = new TypeToken<LinkedHashMap<String, GuiComponent>>() {}.getType();

    private final HouseJsonStore<Map<String, GuiComponent>> files;

    public HouseDataArchive.Store archiveStore() {
        return files;
    }

    public ComponentStore(Path root) {
        this.files = new HouseJsonStore<>(root, "GUI components", MAP_TYPE, LinkedHashMap::new);
    }

    public Map<String, GuiComponent> components(House house) {
        return files.get(house);
    }

    public GuiComponent get(House house, String id) {
        return components(house).get(id);
    }

    public String uniqueId(House house, String base) {
        Map<String, GuiComponent> existing = components(house);
        if (!existing.containsKey(base)) {
            return base;
        }
        int n = 2;
        while (existing.containsKey(base + "_" + n)) {
            n++;
        }
        return base + "_" + n;
    }

    public void put(House house, GuiComponent component) {
        components(house).put(component.id, component);
        save(house);
    }

    public GuiComponent create(House house, String id) {
        GuiComponent component = new GuiComponent(id);
        components(house).put(id, component);
        save(house);
        return component;
    }

    public void delete(House house, String id) {
        components(house).remove(id);
        save(house);
    }

    public void save(House house) {
        files.save(house);
    }

    public void saveAll() {
        files.saveAll();
    }
}
