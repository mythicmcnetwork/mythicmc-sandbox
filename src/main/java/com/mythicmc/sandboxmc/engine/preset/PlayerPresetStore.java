package com.mythicmc.sandboxmc.engine.preset;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.mythicmc.sandboxmc.engine.ActionInstance;
import com.mythicmc.sandboxmc.util.AtomicWrite;
import net.minestom.server.item.Material;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Personal library, travels with the player across houses. Loaded whole into a ConcurrentHashMap; inner
 * maps keep creation order; every change writes the whole file.
 */
public final class PlayerPresetStore {

    private static final Logger LOGGER = LoggerFactory.getLogger(PlayerPresetStore.class);
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type MAP_TYPE =
            new TypeToken<Map<String, Map<String, List<ActionInstance>>>>() {}.getType();

    private final Path file;
    private final Map<String, Map<String, List<ActionInstance>>> byPlayer = new ConcurrentHashMap<>();
    private final Object writeLock = new Object();

    public PlayerPresetStore(Path file) {
        this.file = file;
        load();
    }

    private void load() {
        if (!Files.isRegularFile(file)) {
            return;
        }
        try {
            Map<String, Map<String, List<ActionInstance>>> loaded =
                    GSON.fromJson(Files.readString(file), MAP_TYPE);
            if (loaded != null) {
                loaded.forEach((k, v) -> {
                    if (k != null && v != null) {
                        byPlayer.put(k, new LinkedHashMap<>(v));
                    }
                });
            }
        } catch (IOException | RuntimeException e) {
            LOGGER.error("Failed to load player presets from {}: {}", file, e.getMessage());
        }
    }

    private Map<String, List<ActionInstance>> forPlayer(UUID player) {
        return byPlayer.computeIfAbsent(player.toString(), k -> new LinkedHashMap<>());
    }

    public List<ActionInstance> get(UUID player, String name) {
        return forPlayer(player).get(name);
    }

    public synchronized List<ActionInstance> create(UUID player, String name) {
        return forPlayer(player).computeIfAbsent(name, k -> new ArrayList<>());
    }

    public boolean exists(UUID player, String name) {
        return forPlayer(player).containsKey(name);
    }

    public synchronized void delete(UUID player, String name) {
        forPlayer(player).remove(name);
    }

    public synchronized boolean rename(UUID player, String oldName, String newName) {
        Map<String, List<ActionInstance>> m = forPlayer(player);
        if (newName == null || oldName.equals(newName) || !m.containsKey(oldName) || m.containsKey(newName)) {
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

    public synchronized boolean duplicate(UUID player, String name, String newName) {
        Map<String, List<ActionInstance>> m = forPlayer(player);
        if (newName == null || newName.isEmpty() || !m.containsKey(name) || m.containsKey(newName)) {
            return false;
        }
        m.put(newName, Presets.deepCopy(m.get(name)));
        return true;
    }

    public Collection<String> names(UUID player) {
        return new ArrayList<>(forPlayer(player).keySet());
    }

    public void saveAll() {
        synchronized (writeLock) {
            try {
                Path parent = file.getParent();
                if (parent != null) {
                    Files.createDirectories(parent);
                }
                AtomicWrite.writeString(file, GSON.toJson(byPlayer, MAP_TYPE));
            } catch (IOException | RuntimeException e) {
                LOGGER.error("Failed to save player presets to {}: {}", file, e.getMessage());
            }
        }
    }

    public PresetLibrary library(UUID player) {
        return new PresetLibrary() {
            @Override public String label() {
                return "personal";
            }
            @Override public Material icon() {
                return Material.fromKey("minecraft:bundle");
            }
            @Override public Collection<String> names() {
                return PlayerPresetStore.this.names(player);
            }
            @Override public List<ActionInstance> get(String name) {
                return PlayerPresetStore.this.get(player, name);
            }
            @Override public boolean exists(String name) {
                return PlayerPresetStore.this.exists(player, name);
            }
            @Override public List<ActionInstance> create(String name) {
                List<ActionInstance> body = PlayerPresetStore.this.create(player, name);
                save();
                return body;
            }
            @Override public void delete(String name) {
                PlayerPresetStore.this.delete(player, name);
                save();
            }
            @Override public boolean rename(String from, String to) {
                boolean ok = PlayerPresetStore.this.rename(player, from, to);
                if (ok) {
                    save();
                }
                return ok;
            }
            @Override public boolean duplicate(String from, String to) {
                boolean ok = PlayerPresetStore.this.duplicate(player, from, to);
                if (ok) {
                    save();
                }
                return ok;
            }
            @Override public void save() {
                PlayerPresetStore.this.saveAll();
            }
        };
    }
}
