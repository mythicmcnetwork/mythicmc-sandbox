package com.mythicmc.sandboxmc.build.storage.playerdata;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.mythicmc.sandboxmc.security.ItemSanitizer;
import com.mythicmc.sandboxmc.util.AtomicWrite;
import net.kyori.adventure.nbt.TagStringIO;
import net.minestom.server.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Per-player Build Mode state in data/players/buildmode.json: whether they were building, and their hotbar
 * (slots 0..7, as SNBT). Slot 8 is the pinned star. In memory only until init().
 */
public final class BuildModeStore {

    private static final Logger LOGGER = LoggerFactory.getLogger(BuildModeStore.class);
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type STORED_TYPE = new TypeToken<HashMap<String, Stored>>() {}.getType();

    private static final class Stored {
        boolean active;
        Map<String, String> hotbar = new HashMap<>();
    }

    private static final Map<UUID, Boolean> ACTIVE = new ConcurrentHashMap<>();
    private static final Map<UUID, ItemStack[]> HOTBARS = new ConcurrentHashMap<>();

    private static volatile Path file;
    private static final Object WRITE_LOCK = new Object();

    private BuildModeStore() {
    }

    public static void init(Path backingFile) {
        file = backingFile;
        if (backingFile == null || !Files.isRegularFile(backingFile)) {
            return;
        }
        try {
            Map<String, Stored> loaded = GSON.fromJson(Files.readString(backingFile), STORED_TYPE);
            if (loaded == null) {
                return;
            }
            loaded.forEach((playerKey, stored) -> {
                UUID playerId = parseUuid(playerKey);
                if (playerId == null || stored == null) {
                    return;
                }
                if (stored.active) {
                    ACTIVE.put(playerId, true);
                }
                ItemStack[] hotbar = readHotbar(playerId, stored.hotbar);
                if (hotbar != null) {
                    HOTBARS.put(playerId, hotbar);
                }
            });
        } catch (IOException | RuntimeException e) {
            AtomicWrite.failIfStrict(e);
            LOGGER.error("Failed to load Build Mode state from {}: {}", backingFile, e.getMessage());
        }
    }

    public static boolean wasActive(UUID player) {
        return ACTIVE.getOrDefault(player, false);
    }

    public static void setActive(UUID player, boolean active) {
        if (active) {
            ACTIVE.put(player, true);
        } else {
            ACTIVE.remove(player);
        }
    }

    public static ItemStack[] hotbar(UUID player) {
        return HOTBARS.get(player);
    }

    public static void setHotbar(UUID player, ItemStack[] hotbar) {
        if (hotbar == null) {
            HOTBARS.remove(player);
        } else {
            HOTBARS.put(player, hotbar.clone());
        }
    }

    public static void saveAll() {
        Path target = file;
        if (target == null) {
            return; // in-memory only (no init)
        }
        Map<String, Stored> out = new HashMap<>();
        HOTBARS.forEach((playerId, hotbar) -> out.computeIfAbsent(playerId.toString(), _ -> new Stored())
                .hotbar.putAll(writeHotbar(playerId, hotbar)));
        ACTIVE.forEach((playerId, active) -> {
            if (active) {
                out.computeIfAbsent(playerId.toString(), _ -> new Stored()).active = true;
            }
        });
        try {
            synchronized (WRITE_LOCK) {
                Files.createDirectories(target.getParent());
                AtomicWrite.writeString(target, GSON.toJson(out));
            }
        } catch (IOException | RuntimeException e) {
            AtomicWrite.failIfStrict(e);
            LOGGER.error("Failed to save Build Mode state to {}: {}", target, e.getMessage());
        }
    }

    private static Map<String, String> writeHotbar(UUID player, ItemStack[] hotbar) {
        Map<String, String> out = new HashMap<>();
        for (int slot = 0; slot < hotbar.length; slot++) {
            ItemStack item = hotbar[slot];
            if (item == null || item.isAir()) {
                continue;
            }
            try {
                out.put(Integer.toString(slot), TagStringIO.tagStringIO().asString(item.toItemNBT()));
            } catch (IOException | RuntimeException e) {
            AtomicWrite.failIfStrict(e);
                LOGGER.warn("Could not serialise build hotbar slot {} for {}", slot, player);
            }
        }
        return out;
    }

    private static ItemStack[] readHotbar(UUID player, Map<String, String> stored) {
        if (stored == null || stored.isEmpty()) {
            return null;
        }
        int size = 0;
        Map<Integer, ItemStack> items = new HashMap<>();
        for (Map.Entry<String, String> entry : stored.entrySet()) {
            try {
                int slot = Integer.parseInt(entry.getKey());
                if (slot < 0) {
                    continue;
                }
                ItemStack item = ItemStack.fromItemNBT(TagStringIO.tagStringIO().asCompound(entry.getValue()));
                ItemSanitizer.Result result = ItemSanitizer.sanitize(item);
                if (result.changed()) {
                    LOGGER.warn("Cleaned illegal saved build hotbar item in slot {} for {}: stripped {}",
                            slot, player, result.removed());
                }
                items.put(slot, result.item());
                size = Math.max(size, slot + 1);
            } catch (IOException | RuntimeException e) {
            AtomicWrite.failIfStrict(e);
                LOGGER.warn("Skipping unreadable build hotbar slot {} for {}", entry.getKey(), player);
            }
        }
        if (items.isEmpty()) {
            return null;
        }
        ItemStack[] hotbar = new ItemStack[size];
        items.forEach((slot, item) -> hotbar[slot] = item);
        return hotbar;
    }

    private static UUID parseUuid(String key) {
        try {
            return UUID.fromString(key);
        } catch (IllegalArgumentException e) {
            AtomicWrite.failIfStrict(e);
            LOGGER.warn("Skipping unreadable Build Mode key '{}'", key);
            return null;
        }
    }
}
