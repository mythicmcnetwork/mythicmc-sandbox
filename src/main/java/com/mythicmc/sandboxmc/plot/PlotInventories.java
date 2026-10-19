package com.mythicmc.sandboxmc.plot;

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
 * One inventory per player per plot, on disk at {@code data/players/plot-inventories/<uuid>.json} ({@link PlotId#key()} to a slot-to-SNBT map). {@link PlotBoundary} does the swapping; this only stores.
 * Items are read back through {@link ItemSanitizer}, since older files may hold items a creative client smuggled in. Reads are cached for the session and flushed on disconnect, so a crossing costs no tick disk I/O.
 */
public final class PlotInventories {

    private static final Logger LOGGER = LoggerFactory.getLogger(PlotInventories.class);
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type SHAPE = new TypeToken<HashMap<String, HashMap<String, String>>>() { }.getType();

    private final Path dir;
    private final Map<UUID, Map<String, Map<String, String>>> cache = new ConcurrentHashMap<>();

    public PlotInventories(Path dir) {
        this.dir = dir;
    }

    /** Read a player's plot inventories into the cache. Call off-tick, at login. */
    public void load(UUID player) {
        Path file = dir.resolve(player + ".json");
        if (!Files.isRegularFile(file)) {
            cache.put(player, new ConcurrentHashMap<>());
            return;
        }
        try {
            Map<String, HashMap<String, String>> loaded = GSON.fromJson(Files.readString(file), SHAPE);
            Map<String, Map<String, String>> plots = new ConcurrentHashMap<>();
            if (loaded != null) {
                loaded.forEach((plotKey, items) -> plots.put(plotKey, new ConcurrentHashMap<>(items)));
            }
            cache.put(player, plots);
        } catch (IOException | RuntimeException e) {
            LOGGER.error("Failed to load plot inventories for {}: {}", player, e.getMessage());
            cache.put(player, new ConcurrentHashMap<>());
        }
    }

    public void flush(UUID player) {
        Map<String, Map<String, String>> plots = cache.remove(player);
        if (plots == null) {
            return;
        }
        write(player, plots);
    }

    public void flushAll() {
        cache.forEach(this::write);
    }

    /**
     * Slot-indexed array sized to {@code size}; all-air if they have never been there (a first visit starts empty).
     */
    public ItemStack[] read(UUID player, PlotId plot, int size) {
        ItemStack[] items = new ItemStack[size];
        java.util.Arrays.fill(items, ItemStack.AIR);
        Map<String, String> saved = plotsOf(player).get(plot.key());
        if (saved == null) {
            return items;
        }
        saved.forEach((slotKey, snbt) -> {
            try {
                int slot = Integer.parseInt(slotKey);
                if (slot < 0 || slot >= size) {
                    return;
                }
                ItemStack item = ItemStack.fromItemNBT(TagStringIO.tagStringIO().asCompound(snbt));
                ItemSanitizer.Result result = ItemSanitizer.sanitize(item);
                if (result.changed()) {
                    LOGGER.warn("Cleaned illegal item in slot {} of {} for {}: stripped {}",
                            slot, plot.key(), player, result.removed());
                }
                items[slot] = result.item();
            } catch (IOException | RuntimeException e) {
                LOGGER.warn("Skipping unreadable item in slot {} of {} for {}", slotKey, plot.key(), player);
            }
        });
        return items;
    }

    public void write(UUID player, PlotId plot, ItemStack[] items) {
        Map<String, String> saved = new ConcurrentHashMap<>();
        for (int slot = 0; slot < items.length; slot++) {
            ItemStack item = items[slot];
            if (item == null || item.isAir()) {
                continue;
            }
            try {
                saved.put(Integer.toString(slot), TagStringIO.tagStringIO().asString(item.toItemNBT()));
            } catch (IOException | RuntimeException e) {
                LOGGER.warn("Could not serialise item in slot {} of {} for {}", slot, plot.key(), player);
            }
        }
        plotsOf(player).put(plot.key(), saved);
    }

    private Map<String, Map<String, String>> plotsOf(UUID player) {
        return cache.computeIfAbsent(player, ignored -> new ConcurrentHashMap<>());
    }

    private void write(UUID player, Map<String, Map<String, String>> plots) {
        try {
            Files.createDirectories(dir);
            AtomicWrite.writeString(dir.resolve(player + ".json"), GSON.toJson(plots));
        } catch (IOException | RuntimeException e) {
            LOGGER.error("Failed to save plot inventories for {}: {}", player, e.getMessage());
        }
    }
}
