package com.mythicmc.sandboxmc.block;

import com.mythicmc.sandboxmc.bounds.BoundedInstanceContainer;
import com.mythicmc.sandboxmc.bounds.FencedLightingChunk;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.event.EventFilter;
import net.minestom.server.event.EventNode;
import net.minestom.server.event.instance.InstanceTickEvent;
import net.minestom.server.event.trait.InstanceEvent;
import net.minestom.server.instance.Chunk;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;
import org.everbuild.blocksandstuff.blocks.randomticking.RandomTickHandler;
import org.everbuild.blocksandstuff.common.InstanceOptionsProvider;

import java.util.function.LongSupplier;

final class SelectiveRandomTicks {
    private SelectiveRandomTicks() { }

    static EventNode<InstanceEvent> node(LongSupplier random) {
        return EventNode.type("random-ticking-gate", EventFilter.INSTANCE,
                (event, instance) -> !(instance instanceof BoundedInstanceContainer bounded)
                        || bounded.isBlockUpdatesEnabled())
                .addListener(InstanceTickEvent.class, event -> tick(event.getInstance(), random));
    }

    private static void tick(Instance instance, LongSupplier random) {
        int speed = 0;
        boolean speedResolved = false;
        for (Chunk chunk : instance.getChunks()) {
            // AIR may carry a cached random-tick handler, so recheck each chunk when reached.
            if (chunk instanceof FencedLightingChunk fenced && !fenced.hasCachedBlocks()) continue;
            if (!inner(instance, chunk)) continue;
            if (!speedResolved) {
                speed = InstanceOptionsProvider.getForInstance(instance).getRandomTickSpeed();
                speedResolved = true;
            }
            int originX = chunk.getChunkX() * 16, originZ = chunk.getChunkZ() * 16;
            for (int section = 0; section < chunk.getSections().size(); section++) {
                int originY = (chunk.getMinSection() + section) * 16;
                for (int sample = 0; sample < speed; sample++) {
                    long bits = random.getAsLong();
                    int x = (int) (bits & 15), y = originY + (int) ((bits >> 4) & 15);
                    int z = (int) ((bits >> 8) & 15);
                    Block block;
                    chunk.lockReadLock();
                    try { block = chunk.getBlock(x, y, z, Block.Getter.Condition.CACHED); }
                    finally { chunk.unlockReadLock(); }
                    if (block == null || !(block.handler() instanceof RandomTickHandler handler)) continue;
                    BlockVec position = new BlockVec(originX + x, y, originZ + z);
                    // Release the read lock before callbacks: handlers may write reentrantly.
                    Block changed = handler.onRandomTick(new RandomTickHandler.RandomTick(block, instance, position));
                    if (changed != null) instance.setBlock(position, changed);
                }
            }
        }
    }

    private static boolean inner(Instance instance, Chunk chunk) {
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            if (dx == 0 && dz == 0) continue;
            if (instance.getChunk(chunk.getChunkX() + dx, chunk.getChunkZ() + dz) == null) return false;
        }
        return true;
    }
}
