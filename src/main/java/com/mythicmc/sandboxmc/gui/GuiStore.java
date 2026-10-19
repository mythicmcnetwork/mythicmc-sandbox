package com.mythicmc.sandboxmc.gui;

import com.google.gson.reflect.TypeToken;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.util.HouseJsonStore;
import com.mythicmc.sandboxmc.util.HouseDataArchive;

import java.lang.reflect.Type;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

public final class GuiStore {

    private static final Type MAP_TYPE = new TypeToken<LinkedHashMap<String, CustomGui>>() {}.getType();

    private final HouseJsonStore<Map<String, CustomGui>> files;

    public HouseDataArchive.Store archiveStore() {
        return files;
    }

    public GuiStore(Path root) {
        this.files = new HouseJsonStore<>(root, "custom GUIs", MAP_TYPE, LinkedHashMap::new);
    }

    public Map<String, CustomGui> guis(House house) {
        return files.get(house);
    }

    public CustomGui get(House house, String id) {
        return guis(house).get(id);
    }

    public CustomGui create(House house, String id) {
        CustomGui gui = new CustomGui(id);
        guis(house).put(id, gui);
        save(house);
        return gui;
    }

    public void delete(House house, String id) {
        guis(house).remove(id);
        save(house);
    }

    public void save(House house) {
        files.save(house);
    }

    public void saveAll() {
        files.saveAll();
    }
}
