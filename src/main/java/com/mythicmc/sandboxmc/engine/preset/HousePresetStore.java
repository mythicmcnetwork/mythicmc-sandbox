package com.mythicmc.sandboxmc.engine.preset;

import com.google.gson.reflect.TypeToken;
import com.mythicmc.sandboxmc.engine.ActionInstance;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.util.HouseDataArchive;
import com.mythicmc.sandboxmc.util.HouseJsonStore;
import net.minestom.server.item.Material;

import java.lang.reflect.Type;
import java.nio.file.Path;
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

    public HousePresetStore(Path dir) {
        this.files = new HouseJsonStore<>(dir, "presets", MAP_TYPE, LinkedHashMap::new);
    }

    public HouseDataArchive.Store archiveStore() {
        return files;
    }

    public void saveAll() {
        files.saveAll();
    }

    public PresetLibrary library(House house) {
        return new PresetLibrary("house", Material.ENDER_CHEST, () -> files.get(house), files, () -> files.save(house));
    }
}
