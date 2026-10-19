package com.mythicmc.sandboxmc.container;

import com.mythicmc.sandboxmc.util.AtomicWrite;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.kyori.adventure.nbt.TagStringIO;
import net.kyori.adventure.text.Component;
import net.minestom.server.inventory.Inventory;
import net.minestom.server.inventory.InventoryType;
import net.minestom.server.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * One house's container storage keyed by block position ("x,y,z"): a {@link ChestMode} plus slot contents (SNBT per slot) in a {@code containers.json} sidecar.
 * A double chest is the key "right+left": each half keeps its own 27 slots on disk, opened as one 54-slot view.
 * An OPEN container's live {@link Inventory} is shared by all viewers and {@link #save} flushes open inventories first, so an unclean stop never loses an open chest. REPLICATE hands each opener a throwaway {@link #snapshot}.
 */
public final class ContainerStore {

    private static final Logger LOGGER = LoggerFactory.getLogger(ContainerStore.class);
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type SHAPE = new TypeToken<Map<String, Entry>>() {
    }.getType();

    private static final class Entry {
        String mode;                                  // ChestMode name; null => CLOSED
        Map<String, String> items = new HashMap<>();
        int[] furnace;                                // furnace family only, see recipe.Furnaces
    }

    private final Path file;
    private final Map<String, Entry> data = new ConcurrentHashMap<>();
    private final Map<String, Inventory> open = new ConcurrentHashMap<>();

    public ContainerStore(Path dir) {
        this.file = dir.resolve("containers.json");
        load();
    }

    static final int HALF = 27;

    static String pairKey(String right, String left) {
        return right + "+" + left;
    }

    private static List<String> halves(String key) {
        return List.of(key.split("\\+"));
    }

    /** A double chest takes its most restrictive half (CLOSED, then REPLICATE, then OPEN). */
    public ChestMode mode(String key) {
        ChestMode result = null;
        for (String half : halves(key)) {
            Entry entry = data.get(half);
            ChestMode mode = entry == null ? ChestMode.CLOSED : ChestMode.fromName(entry.mode);
            if (result == null || restriction(mode) > restriction(result)) result = mode;
        }
        return result;
    }

    private static int restriction(ChestMode mode) {
        return switch (mode) {
            case OPEN -> 0;
            case REPLICATE -> 1;
            case CLOSED -> 2;
        };
    }

    public void setMode(String key, ChestMode mode) {
        for (String half : halves(key)) data.computeIfAbsent(half, k -> new Entry()).mode = mode.name();
    }

    /**
     * Shared across viewers: reuses the open one, else fills a fresh one from saved contents.
     */
    public Inventory open(String posKey, InventoryType type, Component title) {
        return open.computeIfAbsent(posKey, key -> fill(new Inventory(type, title), key));
    }

    /**
     * A throwaway copy for REPLICATE mode, never tracked or written back.
     */
    public Inventory snapshot(String posKey, InventoryType type, Component title) {
        return fill(new Inventory(type, title), posKey);
    }

    private Inventory fill(Inventory inventory, String key) {
        List<String> halves = halves(key);
        for (int half = 0; half < halves.size(); half++) {
            String posKey = halves.get(half);
            int offset = half * HALF;
            int limit = halves.size() == 1 ? inventory.getSize() : HALF;
            Entry entry = data.get(posKey);
            if (entry == null) continue;
            entry.items.forEach((slotKey, snbt) -> {
                try {
                    int slot = Integer.parseInt(slotKey);
                    if (slot >= 0 && slot < limit) {
                        inventory.setItemStack(offset + slot, decode(snbt));
                    }
                } catch (RuntimeException e) {
                    LOGGER.warn("Skipping unreadable item in container {} slot {}", posKey, slotKey);
                }
            });
        }
        return inventory;
    }

    /** A furnace's live cooking state, saved with its items; null when it has none and {@code create} is false. */
    public int[] furnaceState(String posKey, int size, boolean create) {
        Entry entry = create ? data.computeIfAbsent(posKey, k -> new Entry()) : data.get(posKey);
        if (entry == null) return null;
        if (entry.furnace == null || entry.furnace.length != size) {
            if (!create) return null;
            entry.furnace = new int[size];
        }
        return entry.furnace;
    }

    /** Forget an idle furnace's state; the entry goes too when nothing else is left in it. */
    public void clearFurnace(String posKey) {
        data.computeIfPresent(posKey, (k, entry) -> {
            entry.furnace = null;
            return entry.items.isEmpty() && ChestMode.fromName(entry.mode) == ChestMode.CLOSED ? null : entry;
        });
    }

    public Inventory openInventory(String posKey) {
        return open.get(posKey);
    }

    public void writeBack(String key) {
        Inventory inventory = open.get(key);
        if (inventory == null) {
            return;
        }
        List<String> halves = halves(key);
        for (int half = 0; half < halves.size(); half++) {
            int from = half * HALF;
            int to = halves.size() == 1 ? inventory.getSize() : from + HALF;
            writeHalf(halves.get(half), inventory, from, to);
        }
    }

    private void writeHalf(String posKey, Inventory inventory, int from, int to) {
        Map<String, String> slots = new HashMap<>();
        for (int slot = from; slot < to; slot++) {
            ItemStack item = inventory.getItemStack(slot);
            if (item.isAir()) {
                continue;
            }
            try {
                slots.put(Integer.toString(slot - from), encode(item));
            } catch (RuntimeException e) {
                LOGGER.warn("Could not serialise container {} slot {}", posKey, slot - from);
            }
        }
        Entry entry = data.get(posKey);
        if (entry == null) {
            entry = new Entry();
            data.put(posKey, entry);
        }
        // Slots past this window survive: a furnace stash saved while furnaces were 27-slot storage.
        int window = to - from;
        entry.items.forEach((slotKey, snbt) -> {
            if (Integer.parseInt(slotKey) >= window) slots.putIfAbsent(slotKey, snbt);
        });
        entry.items = slots;
        // Drop an entry with no items and default mode so emptied chests do not accumulate.
        if (slots.isEmpty() && ChestMode.fromName(entry.mode) == ChestMode.CLOSED && entry.furnace == null) {
            data.remove(posKey);
        }
    }

    public void dropOpen(String posKey) {
        open.remove(posKey);
    }

    /**
     * Forget a container because its block was broken; returns the live shared inventory (or null) so the caller can close its viewers.
     */
    public Inventory remove(String posKey) {
        data.remove(posKey);
        return open.remove(posKey);
    }

    private void load() {
        if (!Files.isRegularFile(file)) {
            return;
        }
        try {
            Map<String, Entry> loaded = GSON.fromJson(Files.readString(file), SHAPE);
            if (loaded != null) {
                loaded.forEach((k, v) -> {
                    if (v != null) {
                        if (v.items == null) {
                            v.items = new HashMap<>();
                        }
                        data.put(k, v);
                    }
                });
            }
        } catch (IOException | RuntimeException e) {
            LOGGER.error("Failed to load containers from {}: {}", file, e.getMessage());
        }
    }

    /**
     * Flushes open inventories into the map, then writes via {@link AtomicWrite}.
     */
    public boolean save() {
        open.keySet().forEach(this::writeBack);
        try {
            AtomicWrite.writeString(file, GSON.toJson(data, SHAPE));
            return true;
        } catch (IOException e) {
            LOGGER.error("Failed to save containers to {}: {}", file, e.getMessage());
            return false;
        }
    }

    private static String encode(ItemStack item) {
        try {
            return TagStringIO.tagStringIO().asString(item.toItemNBT());
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private static ItemStack decode(String snbt) {
        try {
            return ItemStack.fromItemNBT(TagStringIO.tagStringIO().asCompound(snbt));
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
