package com.mythicmc.sandboxmc.build.support;

import com.mythicmc.sandboxmc.bounds.WorldBounds;
import com.mythicmc.sandboxmc.bounds.WorldBoundsService;
import net.minestom.server.coordinate.CoordConversion;
import net.minestom.server.coordinate.Point;
import net.minestom.server.instance.Chunk;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.UnknownNullability;

/**
 * Block reads for build jobs. Instance.getBlock throws on an unloaded chunk, which aborted a fill or undo halfway with
 * no history; this loads the chunk first, the same way MultiBlockChange loads it to write. Outside the plot nothing
 * is built, so an unloaded chunk there reads as air instead of being created.
 */
public final class ChunkReads {
    private ChunkReads() {
    }

    public static Block block(Instance instance, Point point) {
        return block(instance, point.blockX(), point.blockY(), point.blockZ());
    }

    public static Block block(Instance instance, int x, int y, int z) {
        int chunkX = CoordConversion.globalToChunk(x);
        int chunkZ = CoordConversion.globalToChunk(z);
        Chunk chunk = instance.getChunk(chunkX, chunkZ);
        if (chunk == null) {
            WorldBounds bounds = WorldBoundsService.boundsOf(instance);
            if (bounds != null && !bounds.containsBlock(x, y, z)) {
                return Block.AIR;
            }
            chunk = instance.loadChunk(chunkX, chunkZ).join();
            if (chunk == null || !chunk.isLoaded()) {
                throw new IllegalStateException("Could not load chunk " + chunkX + "," + chunkZ
                        + " to read block " + x + "," + y + "," + z + " in instance " + instance.getUuid());
            }
        }
        return instance.getBlock(x, y, z);
    }

    public static Block.Getter getter(Instance instance) {
        return new Block.Getter() {
            @Override
            public @UnknownNullability Block getBlock(int x, int y, int z, @NotNull Condition condition) {
                return block(instance, x, y, z);
            }
        };
    }
}
