package com.mythicmc.sandboxmc.block;

import net.kyori.adventure.nbt.CompoundBinaryTag;
import net.minestom.server.MinecraftServer;
import net.minestom.server.instance.Chunk;
import net.minestom.server.instance.DynamicChunk;
import net.minestom.server.instance.InstanceContainer;
import net.minestom.server.instance.block.Block;
import net.minestom.server.world.DimensionType;
import org.junit.jupiter.api.*;

import static org.junit.jupiter.api.Assertions.*;

class BlockEntityRepairTest {
    private InstanceContainer world;
    private Chunk chunk;

    @BeforeAll static void initialize() {
        try { MinecraftServer.init(); } catch (IllegalStateException alreadyInitialized) { }
        BlockEntityVisibility.register();
    }
    @BeforeEach void createWorld() {
        world = MinecraftServer.getInstanceManager().createInstanceContainer(DimensionType.OVERWORLD);
        world.setChunkSupplier(DynamicChunk::new);
        chunk = world.loadChunk(0, 0).join();
    }
    @AfterEach void cleanup() {
        MinecraftServer.getInstanceManager().unregisterInstance(world);
    }

    // What an old save leaves behind: the state in the palette and no entry in the chunk.
    private void paletteOnly(int x, int y, int z, Block block) {
        chunk.getSectionAt(y).blockPalette().set(x, y & 15, z, block.stateId());
    }
    private Block cached(int x, int y, int z) {
        chunk.lockReadLock();
        try { return chunk.getBlock(x, y, z, Block.Getter.Condition.CACHED); }
        finally { chunk.unlockReadLock(); }
    }

    @Test void paletteOnlySignGetsAnEntryWithItsRegisteredHandler() {
        Block sign = Block.OAK_SIGN.withProperty("rotation", "4");
        paletteOnly(3, 70, 5, sign);
        assertNull(cached(3, 70, 5));
        assertEquals(1, BlockEntityRepair.repair(world, chunk));
        Block repaired = cached(3, 70, 5);
        assertNotNull(repaired, "the chunk packet now carries the block entity");
        assertEquals(sign.stateId(), repaired.stateId());
        assertSame(MinecraftServer.getBlockManager().getHandler(sign.key().asString()).getClass(),
                repaired.handler().getClass());
        assertEquals(0, BlockEntityRepair.repair(world, chunk), "a second load finds nothing");
    }

    @Test void blocksWithAnEntryKeepTheirData() {
        CompoundBinaryTag text = CompoundBinaryTag.builder().putString("marker", "kept").build();
        world.setBlock(1, 66, 1, Block.CHEST.withNbt(text));
        assertEquals(0, BlockEntityRepair.repair(world, chunk));
        assertEquals(text, cached(1, 66, 1).nbt());
    }

    @Test void plainBlocksAreIgnored() {
        paletteOnly(0, 64, 0, Block.STONE);
        assertEquals(0, BlockEntityRepair.repair(world, chunk));
        assertNull(cached(0, 64, 0));
    }
}
