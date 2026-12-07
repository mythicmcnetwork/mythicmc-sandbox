package com.mythicmc.sandboxmc.gui;

import com.google.gson.reflect.TypeToken;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.util.HouseIdStore;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

public final class ComponentStore extends HouseIdStore<GuiComponent> {

    public ComponentStore(Path root) {
        super(root, "GUI components", new TypeToken<LinkedHashMap<String, GuiComponent>>() {}.getType());
    }

    public Map<String, GuiComponent> components(House house) {
        return all(house);
    }

    /** {@code base}, or {@code base_2}, {@code base_3}... whichever is free first. */
    public String uniqueId(House house, String base) {
        Map<String, GuiComponent> existing = all(house);
        String id = base;
        for (int n = 2; existing.containsKey(id); n++) {
            id = base + "_" + n;
        }
        return id;
    }

    public void put(House house, GuiComponent component) {
        put(house, component.id, component);
    }

    public GuiComponent create(House house, String id) {
        return put(house, id, new GuiComponent(id));
    }
}
