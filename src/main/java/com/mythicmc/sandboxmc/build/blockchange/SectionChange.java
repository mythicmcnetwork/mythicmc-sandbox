package com.mythicmc.sandboxmc.build.blockchange;

import it.unimi.dsi.fastutil.shorts.Short2IntMap;
import it.unimi.dsi.fastutil.shorts.Short2IntOpenHashMap;
import it.unimi.dsi.fastutil.shorts.Short2ObjectOpenHashMap;
import net.kyori.adventure.nbt.CompoundBinaryTag;
import net.minestom.server.MinecraftServer;
import net.minestom.server.instance.Chunk;
import net.minestom.server.instance.LightingChunk;
import net.minestom.server.instance.block.Block;
import net.minestom.server.instance.block.BlockHandler;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


public class SectionChange {
    private static final Logger LOG = LoggerFactory.getLogger(SectionChange.class);

    private final Short2IntOpenHashMap stateIds = new Short2IntOpenHashMap(64, Short2IntOpenHashMap.FAST_LOAD_FACTOR);
    private final Short2ObjectOpenHashMap<BlockEntity> blockEntities = new Short2ObjectOpenHashMap<>(16);

    public void set(int sectionX, int sectionY, int sectionZ, Block block) {
        int index = sectionX << 8 | sectionZ << 4 | sectionY;
        short indexShort = (short) index;
        block = withRegisteredHandler(block);
        stateIds.put(indexShort, block.stateId());

        BlockEntity blockEntity = BlockEntity.fromBlock(block);
        if (blockEntity == null) {
            blockEntities.remove(indexShort);
        } else {
            blockEntities.put(indexShort, blockEntity);
        }
    }

    public void applyToServer(Chunk chunk, int section) {
        if (chunk instanceof LightingChunk lighting) {
            lighting.setFreezeInvalidation(true);
        }

        chunk.lockWriteLock();
        try {
            for (Short2IntMap.Entry e : stateIds.short2IntEntrySet()) {
                short position = e.getShortKey();
                int state = e.getIntValue();

                int sectionX = position >> 8;
                int sectionZ = (position >> 4) & 0xF;
                int sectionY = position & 0xF;

                int worldX = chunk.getChunkX() * 16 + sectionX;
                int worldY = section * 16 + sectionY;
                int worldZ = chunk.getChunkZ() * 16 + sectionZ;

                Block block = Block.fromStateId(state);

                BlockEntity blockEntity = blockEntities.get(position);
                if (blockEntity == null) {
                    block = withRegisteredHandler(block);
                } else {
                    block = blockEntity.inject(block);
                }

                chunk.setBlock(worldX, worldY, worldZ, block);
            }
        } finally {
            chunk.unlockWriteLock();
            if (chunk instanceof LightingChunk lighting) {
                lighting.setFreezeInvalidation(false);

                lighting.invalidate();
                lighting.invalidateNeighborsSection(section);
                lighting.invalidateResendDelay();
            }
        }
    }

    /** Reattach the server handler that a state-id-only block cannot carry through the change buffer. */
    private static Block withRegisteredHandler(Block block) {
        if (block.handler() != null || !block.registry().isBlockEntity()) {
            return block;
        }
        BlockHandler handler = MinecraftServer.getBlockManager().getHandler(block.name());
        return handler == null ? block : block.withHandler(handler);
    }

    private record BlockEntity(@Nullable CompoundBinaryTag nbt, @Nullable BlockHandler handler) {
        public Block inject(Block block) {
            if (nbt != null) {
                block = block.withNbt(nbt);
            } if (handler != null) {
                block = block.withHandler(handler);
            }
            return block;
        }

        @Nullable
        public static SectionChange.BlockEntity fromBlock(Block block) {
            if (block.nbt() == null && block.handler() == null) {
                return null;
            }
            return new BlockEntity(block.nbt(), block.handler());
        }
    }
}
