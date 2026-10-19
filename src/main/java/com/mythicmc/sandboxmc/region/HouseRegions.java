package com.mythicmc.sandboxmc.region;

import com.mythicmc.sandboxmc.util.AtomicWrite;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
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
import java.util.Locale;
import java.util.Map;

/**
 * A house's regions, persisted as {@code regions.json}. Keyed by lowercase name for case-insensitive lookup; the
 * display name is {@link Region#name}. Rewritten on every edit, with House.save as a backstop. Loading folds the old
 * flag format into properties ({@link Region#afterLoad}); the next save writes the new form.
 */
public final class HouseRegions {

    private static final Logger LOGGER = LoggerFactory.getLogger(HouseRegions.class);
    private static final Gson GSON = new Gson();
    private static final Type MAP_TYPE = new TypeToken<LinkedHashMap<String, Region>>() {}.getType();

    public static final int MAX_REGIONS = 30;
    public static final int MAX_BOXES = 8;

    private final Path file;
    private final Map<String, Region> regions;
    private List<Region> ordered;
    private List<OrderEntry> orderEntries = List.of();
    private record OrderEntry(Region region, String name, int priority) {
        boolean unchanged() {
            return priority == region.priority && java.util.Objects.equals(name, region.name);
        }
    }

    /** Cache sorting, while also detecting edits to the region's public name/priority fields. */
    public synchronized List<Region> ordered() {
        if (ordered == null || ordered.size() != regions.size()
                || orderEntries.stream().anyMatch(entry -> !entry.unchanged())) {
            List<Region> sorted = snapshot();
            sorted.sort(java.util.Comparator.comparingInt((Region r) -> r.priority).reversed()
                    .thenComparing(r -> r.name == null ? "" : r.name));
            ordered = List.copyOf(sorted);
            orderEntries = sorted.stream().map(r -> new OrderEntry(r, r.name, r.priority)).toList();
        }
        return ordered;
    }

    public HouseRegions(Path houseDir) {
        this.file = houseDir.resolve("regions.json");
        this.regions = load();
    }

    private Map<String, Region> load() {
        Map<String, Region> out = new LinkedHashMap<>();
        if (Files.exists(file)) {
            try {
                Map<String, Region> loaded = GSON.fromJson(Files.readString(file), MAP_TYPE);
                if (loaded != null) {
                    loaded.forEach((k, v) -> {
                        if (k != null && v != null && v.name != null) {
                            v.afterLoad();
                            out.put(k.toLowerCase(Locale.ROOT), v);
                        }
                    });
                }
            } catch (IOException | RuntimeException e) {
                LOGGER.warn("Failed to read regions from {}: {}", file, e.getMessage());
            }
        }
        return out;
    }

    private static String key(String name) {
        return name == null ? "" : name.toLowerCase(Locale.ROOT);
    }

    public Collection<Region> all() {
        return regions.values();
    }

    /** Snapshot copy, safe to iterate while the live map changes. */
    public List<Region> snapshot() {
        return new ArrayList<>(regions.values());
    }

    public int count() {
        return regions.size();
    }

    public Region get(String name) {
        return regions.get(key(name));
    }

    public boolean contains(String name) {
        return regions.containsKey(key(name));
    }

    public boolean atMax() {
        return regions.size() >= MAX_REGIONS;
    }

    public Region create(String name) {
        if (name == null || name.isBlank() || contains(name) || atMax()) {
            return null;
        }
        Region region = new Region(name);
        region.priority = regions.values().stream().mapToInt(r -> r.priority).max().orElse(-1) + 1;
        regions.put(key(name), region);
        save();
        return region;
    }

    public boolean remove(String name) {
        boolean removed = regions.remove(key(name)) != null;
        if (removed) {
            save();
        }
        return removed;
    }

    public boolean rename(String from, String to) {
        if (to == null || to.isBlank() || contains(to) || !contains(from)) {
            return false;
        }
        Map<String, Region> rebuilt = new LinkedHashMap<>();
        regions.forEach((k, v) -> {
            if (k.equals(key(from))) {
                v.name = to;
                rebuilt.put(key(to), v);
            } else {
                rebuilt.put(k, v);
            }
        });
        regions.clear();
        regions.putAll(rebuilt);
        save();
        return true;
    }

    /**
     * Moves {@code region} one place up ({@code -1}, wins more overlaps) or down ({@code +1}) in {@link #ordered()},
     * then renumbers every priority to its place so the order stays strict. False at either end.
     */
    public synchronized boolean move(Region region, int dir) {
        List<Region> order = new ArrayList<>(ordered());
        int index = order.indexOf(region);
        int target = index + dir;
        if (index < 0 || target < 0 || target >= order.size()) {
            return false;
        }
        java.util.Collections.swap(order, index, target);
        for (int i = 0; i < order.size(); i++) {
            order.get(i).priority = order.size() - 1 - i;
        }
        save();
        return true;
    }

    public synchronized boolean save() {
        ordered = null;
        try {
            Files.createDirectories(file.getParent());
            AtomicWrite.writeString(file, GSON.toJson(regions, MAP_TYPE));
            return true;
        } catch (IOException e) {
            LOGGER.warn("Failed to write regions to {}: {}", file, e.getMessage());
            return false;
        }
    }
}
