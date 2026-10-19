package com.mythicmc.sandboxmc.house;

import com.mythicmc.sandboxmc.util.AtomicWrite;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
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

/**
 * One house's entities as a JSON sidecar next to its block data. Display rows (SNBT under display) are legacy Axiom
 * data: nothing creates or rebuilds them, but they are player data, so every loaded row is written back unchanged and
 * never becomes a live entity. A plot may carry tens of thousands, hence: a palette (distinct NBT written once,
 * entities hold a #index reference; real SNBT starts with a brace so it is unambiguous), a fingerprint of the live
 * entities that skips building the payload, and a payload hash that skips rewriting identical bytes.
 */
final class HouseEntityStore {

    private static final Logger LOGGER = LoggerFactory.getLogger(HouseEntityStore.class);
    private static final Gson GSON = new Gson();
    private static final Type LIST_TYPE = new TypeToken<List<EntitySnapshot>>() {}.getType();

    /** Bumped when the on-disk shape changes. v1 is a bare array with inline display NBT. */
    private static final int FORMAT = 2;

    private static final char REF = '#';

    /**
     * Gzipped only above this size so normal plots stay hand-readable JSON; plots with thousands of displays compress
     * about 40:1.
     */
    private static final int COMPRESS_ABOVE = 256 * 1024;

    private static final int GZIP_MAGIC_0 = 0x1f;
    private static final int GZIP_MAGIC_1 = 0x8b;

    private final Path file;

    // Not persisted: after a restart the first save writes once and settles.
    private int lastWrittenHash;
    private long lastFingerprint;
    private boolean everWritten;

    // Test-only counter: an unwanted re-capture writes the same file and looks healthy from disk.
    private int captures;

    private List<EntitySnapshot> keptDisplays = List.of();

    HouseEntityStore(Path houseDir) {
        this.file = houseDir.resolve("entities.json");
    }

    List<EntitySnapshot> load() {
        if (!Files.exists(file)) {
            return List.of();
        }
        try {
            JsonElement root = JsonParser.parseString(readText());
            // v1 files hold no displays, so there is nothing to resolve; they are rewritten in the new shape on the
            // next save.
            if (root.isJsonArray()) {
                List<EntitySnapshot> snapshots = GSON.fromJson(root, LIST_TYPE);
                return keep(snapshots == null ? List.of() : snapshots);
            }
            var object = root.getAsJsonObject();
            List<EntitySnapshot> snapshots = GSON.fromJson(object.get("entities"), LIST_TYPE);
            if (snapshots == null) {
                return List.of();
            }
            List<String> palette = object.has("palette")
                    ? GSON.fromJson(object.get("palette"), new TypeToken<List<String>>() {}.getType())
                    : List.of();
            return keep(resolve(snapshots, palette));
        } catch (IOException | RuntimeException e) {
            LOGGER.warn("Failed to read entities from {}: {}", file, e.getMessage());
            return List.of();
        }
    }

    private List<EntitySnapshot> keep(List<EntitySnapshot> snapshots) {
        keptDisplays = snapshots.stream().filter(s -> s.display() != null).toList();
        return snapshots;
    }

    private List<EntitySnapshot> resolve(List<EntitySnapshot> snapshots, List<String> palette) {
        List<EntitySnapshot> out = new ArrayList<>(snapshots.size());
        for (EntitySnapshot snapshot : snapshots) {
            String display = snapshot.display();
            if (display == null || display.isEmpty() || display.charAt(0) != REF) {
                out.add(snapshot);
                continue;
            }
            int index;
            try {
                index = Integer.parseInt(display.substring(1));
            } catch (NumberFormatException malformed) {
                index = -1;
            }
            if (index < 0 || index >= palette.size()) {
                // A dangling reference would restore a bare entity in the build; drop the row.
                LOGGER.warn("Dropping a display in {} with an unresolvable palette reference {}", file, display);
                continue;
            }
            out.add(withDisplay(snapshot, palette.get(index)));
        }
        return out;
    }

    /**
     * Living entities, paintings and frames are captured every pass and their JSON is the fingerprint; a hand-made
     * stand-in would be a list to keep updated. Kept display rows never change after load.
     */
    boolean save(Collection<Entity> entities) {
        List<EntitySnapshot> live = new ArrayList<>();
        for (Entity entity : entities) {
            // Null drops that one entity rather than every hologram beside it.
            EntitySnapshot snapshot = EntitySnapshot.capture(entity);
            if (snapshot != null) {
                live.add(snapshot);
            }
        }
        long fingerprint = GSON.toJson(live).hashCode();
        // Files.exists: a sidecar deleted or restored under us must be rewritten.
        if (everWritten && fingerprint == lastFingerprint && AtomicWrite.isCurrent(file)) {
            return true;
        }
        captures++;
        List<EntitySnapshot> all = new ArrayList<>(live.size() + keptDisplays.size());
        all.addAll(live);
        all.addAll(keptDisplays);
        if (!write(all)) {
            return false;
        }
        lastFingerprint = fingerprint;
        return true;
    }

    int captures() {
        return captures;
    }

    boolean write(List<EntitySnapshot> snapshots) {
        try {
            String json = GSON.toJson(encode(snapshots));
            int hash = json.hashCode();
            // Hash the JSON, not the disk bytes, so the answer is independent of the gzip threshold and output.
            if (everWritten && hash == lastWrittenHash && AtomicWrite.isCurrent(file)) {
                return true;
            }
            Files.createDirectories(file.getParent());
            AtomicWrite.write(file, encodeBytes(json));
            lastWrittenHash = hash;
            everWritten = true;
            return true;
        } catch (IOException e) {
            LOGGER.error("Failed to write entities to {}: {}", file, e.getMessage());
            return false;
        }
    }

    private static byte[] encodeBytes(String json) throws IOException {
        byte[] plain = json.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        if (plain.length <= COMPRESS_ABOVE) {
            return plain;
        }
        var out = new java.io.ByteArrayOutputStream(plain.length / 8);
        try (var gzip = new java.util.zip.GZIPOutputStream(out)) {
            gzip.write(plain);
        }
        return out.toByteArray();
    }

    private String readText() throws IOException {
        byte[] raw = Files.readAllBytes(file);
        if (raw.length < 2 || (raw[0] & 0xff) != GZIP_MAGIC_0 || (raw[1] & 0xff) != GZIP_MAGIC_1) {
            return new String(raw, java.nio.charset.StandardCharsets.UTF_8);
        }
        try (var gzip = new java.util.zip.GZIPInputStream(new java.io.ByteArrayInputStream(raw))) {
            return new String(gzip.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        }
    }

    private Map<String, Object> encode(List<EntitySnapshot> snapshots) {
        Map<String, Integer> indices = new LinkedHashMap<>();
        List<EntitySnapshot> rows = new ArrayList<>(snapshots.size());
        for (EntitySnapshot snapshot : snapshots) {
            String display = snapshot.display();
            if (display == null) {
                rows.add(snapshot);
                continue;
            }
            int index = indices.computeIfAbsent(display, _ -> indices.size());
            rows.add(withDisplay(snapshot, REF + Integer.toString(index)));
        }
        // LinkedHashMap keeps insertion order, so key order is index order.
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("v", FORMAT);
        out.put("palette", List.copyOf(indices.keySet()));
        out.put("entities", rows);
        return out;
    }

    private static EntitySnapshot withDisplay(EntitySnapshot s, String display) {
        return new EntitySnapshot(s.type(), s.x(), s.y(), s.z(), s.yaw(), s.pitch(),
                s.health(), s.npc(), s.hologram(), display, s.hologramStyle(), s.hanging(),
                s.hologramLink());
    }
}
