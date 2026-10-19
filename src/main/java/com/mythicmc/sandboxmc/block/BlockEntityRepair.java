package com.mythicmc.sandboxmc.block;

import net.minestom.server.MinecraftServer;
import net.minestom.server.event.instance.InstanceChunkLoadEvent;
import net.minestom.server.instance.Chunk;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.Section;
import net.minestom.server.instance.block.Block;
import net.minestom.server.instance.block.BlockHandler;
import net.minestom.server.instance.palette.Palette;

import java.util.ArrayList;
import java.util.List;

/**
 * Re-files block-entity blocks a chunk loaded as plain palette states, so the chunk packet lists them and the client
 * draws them. Saves from before {@link BlockEntityVisibility} hold blank signs, empty chests and plain banners with no
 * entry. Runs per chunk on load (ported from Duels {@code BlockEntities}).
 */
public final class BlockEntityRepair {

    private BlockEntityRepair() {
    }

    public static void register() {
        MinecraftServer.getGlobalEventHandler().addListener(InstanceChunkLoadEvent.class,
                event -> repair(event.getInstance(), event.getChunk()));
    }

    private record Placement(int x, int y, int z, Block block) {
    }

    /** Returns how many blocks were re-filed. The rewrite marks the chunk dirty, so the next save keeps the fix. */
    static int repair(Instance instance, Chunk chunk) {
        List<Placement> missing = unregistered(chunk);
        for (Placement placement : missing) {
            instance.setBlock(placement.x(), placement.y(), placement.z(), placement.block(), false);
        }
        return missing.size();
    }

    // Scan first, write after: setBlock reshapes the palettes being walked.
    private static List<Placement> unregistered(Chunk chunk) {
        List<Placement> found = new ArrayList<>();
        int baseX = chunk.getChunkX() * Chunk.CHUNK_SIZE_X;
        int baseZ = chunk.getChunkZ() * Chunk.CHUNK_SIZE_Z;
        chunk.lockReadLock();
        try {
            int section = chunk.getMinSection();
            for (Section s : chunk.getSections()) {
                Palette palette = s.blockPalette();
                int baseY = section * Chunk.CHUNK_SECTION_SIZE;
                if (palette.count() > 0) {
                    palette.getAllPresent((x, y, z, stateId) -> {
                        Block block = Block.fromStateId(stateId);
                        if (block == null || !block.registry().isBlockEntity()) {
                            return;
                        }
                        // CACHED is null exactly when the chunk has no entry, so the packet omits the block entity.
                        if (chunk.getBlock(x, baseY + y, z, Block.Getter.Condition.CACHED) == null) {
                            found.add(new Placement(baseX + x, baseY + y, baseZ + z, withRegisteredHandler(block)));
                        }
                    });
                }
                section++;
            }
        } finally {
            chunk.unlockReadLock();
        }
        return found;
    }

    // The registered handler, not a bare one, so skulls, banners and jukeboxes keep their own behaviour.
    private static Block withRegisteredHandler(Block block) {
        BlockHandler handler = MinecraftServer.getBlockManager().getHandler(block.key().asString());
        return handler == null ? block : block.withHandler(handler);
    }
}
