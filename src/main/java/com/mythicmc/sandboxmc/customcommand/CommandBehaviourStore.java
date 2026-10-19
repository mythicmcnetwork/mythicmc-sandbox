package com.mythicmc.sandboxmc.customcommand;

import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;
import com.mythicmc.sandboxmc.engine.Behaviour;
import com.mythicmc.sandboxmc.engine.TriggerInstance;
import com.mythicmc.sandboxmc.engine.trigger.OnCommandTrigger;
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

/** Per-house custom commands, command word to on_command Behaviour, handed out live. */
public final class CommandBehaviourStore {

    private static final Type MAP_TYPE = new TypeToken<LinkedHashMap<String, Behaviour>>() {}.getType();

    private final HouseJsonStore<Map<String, Behaviour>> files;

    public HouseDataArchive.Store archiveStore() {
        return files;
    }

    public CommandBehaviourStore(Path dir) {
        this.files = new HouseJsonStore<>(dir, "command behaviours", MAP_TYPE, LinkedHashMap::new);
    }

    public Behaviour get(House house, String name) {
        Map<String, Behaviour> m = files.get(house);
        return m == null ? null : m.get(normalise(name));
    }

    public boolean exists(House house, String name) {
        Map<String, Behaviour> m = files.get(house);
        return m != null && m.containsKey(normalise(name));
    }

    public Behaviour getOrCreate(House house, String name) {
        synchronized (files) {
            Map<String, Behaviour> m = files.get(house);
            if (m == null) {
                return null;
            }
            return m.computeIfAbsent(normalise(name), k -> {
                Behaviour behaviour = new Behaviour();
                behaviour.trigger = new TriggerInstance(OnCommandTrigger.ID, new JsonObject());
                return behaviour;
            });
        }
    }

    public void delete(House house, String name) {
        synchronized (files) {
            Map<String, Behaviour> m = files.get(house);
            if (m != null) {
                m.remove(normalise(name));
            }
        }
    }

    public Collection<String> names(House house) {
        Map<String, Behaviour> m = files.get(house);
        return m == null ? List.of() : new ArrayList<>(m.keySet());
    }

    public void saveAll() {
        files.saveAll();
    }

    // Names are case-insensitive and have no leading slash.
    public static String normalise(String name) {
        String trimmed = name.trim().toLowerCase();
        return trimmed.startsWith("/") ? trimmed.substring(1) : trimmed;
    }
}
