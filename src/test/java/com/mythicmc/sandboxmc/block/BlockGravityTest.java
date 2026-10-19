package com.mythicmc.sandboxmc.block;

import com.mythicmc.sandboxmc.bounds.BoundedInstanceContainer;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.EntityType;
import net.minestom.server.event.EventNode;
import net.minestom.server.event.instance.InstanceBlockUpdateEvent;
import net.minestom.server.event.trait.InstanceEvent;
import net.minestom.server.instance.DynamicChunk;
import net.minestom.server.instance.block.Block;
import net.minestom.server.world.DimensionType;
import org.junit.jupiter.api.*;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class BlockGravityTest {
    private final EventNode<InstanceEvent> node = BlockGravity.node();
    private BoundedInstanceContainer world;

    @BeforeAll static void initialize() {
        try { MinecraftServer.init(); } catch (IllegalStateException alreadyInitialized) { }
    }
    @BeforeEach void createWorld() {
        world = new BoundedInstanceContainer(DimensionType.OVERWORLD, null);
        world.setChunkSupplier(DynamicChunk::new);
        MinecraftServer.getInstanceManager().registerInstance(world);
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) world.loadChunk(x, z).join();
    }
    @AfterEach void cleanup() {
        world.getEntities().forEach(Entity::remove);
        MinecraftServer.getInstanceManager().unregisterInstance(world);
    }

    private void place(int x, int y, int z, Block block) {
        world.setBlock(x, y, z, block);
        node.call(new InstanceBlockUpdateEvent(world, new BlockVec(x, y, z), block));
    }
    private void ticks(int count) {
        for (int i = 0; i < count; i++) {
            world.scheduler().processTick();
            for (Entity entity : List.copyOf(world.getEntities())) entity.tick(i * 50L);
        }
    }
    private long falling() {
        return world.getEntities().stream().filter(e -> e.getEntityType() == EntityType.FALLING_BLOCK).count();
    }

    @Test void unsupportedAnvilFallsAndLandsWithItsExactState() {
        Block anvil = Block.CHIPPED_ANVIL.withProperty("facing", "west");
        world.setBlock(0, 64, 0, Block.STONE);
        place(0, 69, 0, anvil);
        ticks(3);
        assertEquals(Block.AIR, world.getBlock(0, 69, 0));
        assertEquals(1, falling());
        assertEquals(1, BlockGravity.falling(world));
        ticks(60);
        assertEquals(anvil, world.getBlock(0, 65, 0));
        assertEquals(0, falling());
        assertEquals(0, BlockGravity.falling(world), "landing frees the plot's falling slot");
    }

    @Test void supportedBlocksStayPut() {
        world.setBlock(0, 64, 0, Block.STONE);
        place(0, 65, 0, Block.GRAVEL);
        ticks(5);
        assertEquals(Block.GRAVEL, world.getBlock(0, 65, 0));
        assertEquals(0, falling());
    }

    @Test void frozenPlotKeepsFloatingSand() {
        world.setBlockUpdatesEnabled(false);
        place(0, 69, 0, Block.SAND);
        ticks(5);
        assertEquals(Block.SAND, world.getBlock(0, 69, 0));
        assertEquals(0, falling());
    }

    @Test void blockedLandingLosesTheBlockWithoutADrop() {
        world.setBlock(0, 64, 0, Block.STONE_SLAB);
        place(0, 69, 0, Block.SAND);
        ticks(80);
        assertEquals(Block.STONE_SLAB, world.getBlock(0, 64, 0), "partial supports are not overwritten");
        assertTrue(world.getEntities().isEmpty(), "no falling block left and no dropped item");
    }

    @Test void overThePlotCapTheBlockStaysUntilASlotFrees() {
        world.setTag(BlockGravity.FALLING, new AtomicInteger(BlockGravity.MAX_FALLING_PER_PLOT));
        place(0, 69, 0, Block.SAND);
        ticks(5);
        assertEquals(Block.SAND, world.getBlock(0, 69, 0));
        world.getTag(BlockGravity.FALLING).set(0);
        node.call(new InstanceBlockUpdateEvent(world, new BlockVec(0, 69, 0), Block.SAND));
        ticks(3);
        assertEquals(Block.AIR, world.getBlock(0, 69, 0), "the next update retries");
    }
}
