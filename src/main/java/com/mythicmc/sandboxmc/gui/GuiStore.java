package com.mythicmc.sandboxmc.gui;

import com.google.gson.reflect.TypeToken;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.util.HouseIdStore;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

public final class GuiStore extends HouseIdStore<CustomGui> {

    public GuiStore(Path root) {
        super(root, "custom GUIs", new TypeToken<LinkedHashMap<String, CustomGui>>() {}.getType());
    }

    public Map<String, CustomGui> guis(House house) {
        return all(house);
    }

    public CustomGui create(House house, String id) {
        return put(house, id, new CustomGui(id));
    }
}
