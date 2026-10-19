package com.mythicmc.sandboxmc.worldgen;

import com.mythicmc.sandboxmc.util.AtomicWrite;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.kyori.adventure.nbt.CompoundBinaryTag;
import net.kyori.adventure.nbt.TagStringIO;
import net.minestom.server.MinecraftServer;
import net.minestom.server.instance.block.Block;
import net.minestom.server.instance.block.BlockHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Only player edits are stored, never the regenerable base. Each edit is attributed (state, author, timestamp), so
 * the store doubles as a rollback ledger. Packed keys assume x/z within roughly +/-33M and the vanilla y range.
 */
public final class WorldDiffStore {

    private static final Logger LOGGER = LoggerFactory.getLogger(WorldDiffStore.class);
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type LIST_TYPE = new TypeToken<List<Edit>>() {}.getType();

    public static final int MAX_EDITS = 300_000;

    /** nbt (SNBT) and handler carry a block entity's data; both null for a plain block. */
    public record Edit(int x, int y, int z, String state, String nbt, String handler, String author, long timestamp) {
    }

    private final Path file;
    private final Map<Long, Map<Long, Edit>> byChunk = new ConcurrentHashMap<>();
    // Live count of distinct stored positions, so the cap check is O(1).
    private final java.util.concurrent.atomic.AtomicInteger count = new java.util.concurrent.atomic.AtomicInteger();
    private volatile boolean warnedFull;

    public WorldDiffStore(Path file) {
        this.file = file;
        load();
    }

    /** Synchronized so the cap check and the insert are one step: edits arrive from several instance threads. */
    public synchronized void record(int x, int y, int z, Block block, UUID author) {
        Map<Long, Edit> chunk = byChunk.computeIfAbsent(chunkKey(x >> 4, z >> 4), k -> new ConcurrentHashMap<>());
        long pk = posKey(x, y, z);
        // At the cap, edits to existing positions still overwrite so an active build keeps working. Warn once.
        if (!chunk.containsKey(pk) && count.get() >= MAX_EDITS) {
            if (!warnedFull) {
                warnedFull = true;
                LOGGER.warn("World diff store {} hit the {}-edit cap; further new edits are dropped",
                        file.getFileName(), MAX_EDITS);
            }
            return;
        }
        CompoundBinaryTag nbt = block.nbt();
        BlockHandler handler = block.handler();
        Edit edit = new Edit(x, y, z, block.state(), nbt == null ? null : snbt(nbt, x, y, z),
                handler == null ? null : handler.getKey().asString(),
                author == null ? null : author.toString(), System.currentTimeMillis());
        if (chunk.put(pk, edit) == null) {
            count.incrementAndGet();
        }
    }

    public void applyTo(Block.Setter target, int chunkX, int chunkZ) {
        Map<Long, Edit> edits = byChunk.get(chunkKey(chunkX, chunkZ));
        if (edits == null) {
            return;
        }
        for (Edit edit : edits.values()) {
            target.setBlock(edit.x(), edit.y(), edit.z(), toBlock(edit));
        }
    }

    static Block toBlock(Edit edit) {
        Block block = Block.fromState(edit.state());
        if (block == null) {
            return Block.AIR;
        }
        if (edit.handler() != null) {
            block = block.withHandler(MinecraftServer.getBlockManager().getHandlerOrDummy(edit.handler()));
        }
        if (edit.nbt() != null) {
            try {
                block = block.withNbt(TagStringIO.tagStringIO().asCompound(edit.nbt()));
            } catch (IOException e) {
                throw new IllegalStateException("Unreadable block data in world diff at "
                        + edit.x() + "," + edit.y() + "," + edit.z(), e);
            }
        }
        return block;
    }

    private static String snbt(CompoundBinaryTag nbt, int x, int y, int z) {
        try {
            return TagStringIO.tagStringIO().asString(nbt);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot encode block data for world diff at " + x + "," + y + "," + z, e);
        }
    }

    public int size() {
        int total = 0;
        for (Map<Long, Edit> chunk : byChunk.values()) {
            total += chunk.size();
        }
        return total;
    }

    public void save() {
        List<Edit> all = new ArrayList<>();
        for (Map<Long, Edit> chunk : byChunk.values()) {
            all.addAll(chunk.values());
        }
        try {
            Path parent = file.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            AtomicWrite.writeString(file, GSON.toJson(all, LIST_TYPE));
        } catch (IOException e) {
            throw new java.io.UncheckedIOException("Failed to save world diffs to " + file, e);
        }
    }

    private void load() {
        if (!Files.isRegularFile(file)) {
            return;
        }
        try {
            List<Edit> all = GSON.fromJson(Files.readString(file), LIST_TYPE);
            if (all != null) {
                for (Edit edit : all) {
                    if (byChunk.computeIfAbsent(chunkKey(edit.x() >> 4, edit.z() >> 4), k -> new ConcurrentHashMap<>())
                            .put(posKey(edit.x(), edit.y(), edit.z()), edit) == null) {
                        count.incrementAndGet();
                    }
                }
            }
        } catch (IOException | RuntimeException e) {
            LOGGER.error("Failed to load world diffs from {}: {}", file, e.getMessage());
        }
    }

    private static long chunkKey(int chunkX, int chunkZ) {
        return ((long) chunkX << 32) | (chunkZ & 0xFFFFFFFFL);
    }

    private static long posKey(int x, int y, int z) {
        // Keys sit in a per-chunk map, so only local x/z (0-15) plus the full signed y must be unique. A 12-bit y
        // mask collided y=-64 and y=4032 in custom dimensions.
        return ((long) (x & 15) << 40) | ((long) (z & 15) << 36) | (y & 0xFFFFFFFFL);
    }
}
