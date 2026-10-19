package com.mythicmc.sandboxmc.build.blockchange;

import com.mythicmc.sandboxmc.bounds.WorldBounds;
import com.mythicmc.sandboxmc.bounds.WorldBoundsService;
import net.minestom.server.coordinate.CoordConversion;
import net.minestom.server.coordinate.Point;
import net.minestom.server.instance.Chunk;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;
import net.minestom.server.world.DimensionType;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;

public class MultiBlockChange {
    private static final Logger LOG = LoggerFactory.getLogger(MultiBlockChange.class);

    private final Instance instance;
    // Every build job writes through here (undo and redo included), so this is the last bounds check:
    // a cell outside the plot is dropped, and its chunk is never loaded. Null for unbounded worlds.
    private final WorldBounds bounds;
    private final Map<ChunkCoord, ChunkChange> changesByChunk = new HashMap<>();

    private boolean sparse = true;

    public MultiBlockChange(Instance instance) {
        this.instance = instance;
        this.bounds = WorldBoundsService.boundsOf(instance);
    }

    public MultiBlockChange contiguous() {
        this.sparse = false;
        return this;
    }

    public boolean sparse() {
        return sparse;
    }

    public DimensionType getDimension() {
        return instance.getCachedDimensionType();
    }

    public MultiBlockChange set(Point point, Block block) {
        return set(point.blockX(), point.blockY(), point.blockZ(), block);
    }

    public MultiBlockChange set(int x, int y, int z, Block block) {
        if (bounds != null && !bounds.containsBlock(x, y, z)) {
            return this;
        }
        int chunkX = CoordConversion.globalToChunk(x);
        int chunkZ = CoordConversion.globalToChunk(z);
        ChunkCoord coord = new ChunkCoord(chunkX, chunkZ);
        ChunkChange chunkChange = changesByChunk.computeIfAbsent(coord, c -> new ChunkChange(this, c.chunkX, c.chunkZ));
        chunkChange.set(x, y, z, block);
        return this;
    }

    @Nullable
    private Chunk getAndLoadChunkFromServer(ChunkCoord coords) {
        Chunk chunk = instance.getChunk(coords.chunkX, coords.chunkZ);
        if (chunk == null) {
            chunk = instance.loadChunk(coords.chunkX, coords.chunkZ).join();
        }
        if (chunk == null || !chunk.isLoaded()) {
            LOG.warn("Could not load chunk at " + coords + " in MultiBlockChange");
            return null;
        }
        return chunk;
    }

    public MultiBlockChange applyToServer() {
        changesByChunk.forEach((coords, changes) -> {
            Chunk chunk = getAndLoadChunkFromServer(coords);
            if (chunk == null) return;
            changes.applyToServer(chunk);
        });
        return this;
    }

    public void broadcastToViewers() {
        // Mark for ChunkResends instead of relighting here: chunk.sendChunk() only enqueues onto an un-deduplicated queue and flooded it.
        for (ChunkCoord coords : changesByChunk.keySet()) {
            ChunkResends.mark(instance, coords.chunkX, coords.chunkZ);
        }
    }

    public void applyAndBroadcast() {
        applyToServer();
        broadcastToViewers();
    }

    private record ChunkCoord(int chunkX, int chunkZ) {}
}
