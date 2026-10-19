package com.mythicmc.sandboxmc.house;

import com.mythicmc.sandboxmc.house.storage.IndexedHouseLoader;
import net.minestom.server.MinecraftServer;
import net.minestom.server.instance.ChunkLoader;
import net.minestom.server.instance.InstanceContainer;
import net.minestom.server.instance.LightingChunk;
import net.minestom.server.instance.anvil.AnvilLoader;
import net.minestom.server.instance.block.Block;
import net.minestom.server.world.DimensionType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HouseWorldTest {

    @BeforeAll
    static void init() {
        try {
            MinecraftServer.init();
        } catch (IllegalStateException ignored) {
        }
    }

    @Test
    void newHouseOpensIndexedStorageAndGenerates(@TempDir Path dir) throws Exception {
        ChunkLoader loader = HouseWorld.loader(dir, 32);
        assertTrue(loader instanceof IndexedHouseLoader, "a new house should open indexed storage");
        assertFalse(Files.exists(dir.resolve("region")), "a new house must not create an Anvil region dir");

        InstanceContainer instance = new InstanceContainer(UUID.randomUUID(), DimensionType.OVERWORLD, loader);
        instance.setChunkSupplier(LightingChunk::new);
        instance.setGenerator(unit -> {
            var start = unit.absoluteStart();
            unit.modifier().fill(
                    new net.minestom.server.coordinate.Vec(start.blockX(), 0, start.blockZ()),
                    new net.minestom.server.coordinate.Vec(start.blockX() + 16, 1, start.blockZ() + 16),
                    Block.GRASS_BLOCK);
        });
        instance.loadChunk(0, 0).get(30, TimeUnit.SECONDS);
        assertEquals(Block.GRASS_BLOCK.stateId(), instance.getBlock(1, 0, 1).stateId(),
                "the generator must run for ungenerated chunks");

        instance.setBlock(2, 1, 2, Block.GOLD_BLOCK);
        // The chunk sweeper unload path must retain unsaved edits for later load and commit.
        instance.unloadChunk(0, 0);
        instance.loadChunk(0, 0).get(30, TimeUnit.SECONDS);
        assertEquals(Block.GOLD_BLOCK.stateId(), instance.getBlock(2, 1, 2).stateId());
        instance.saveChunksToStorage().get(30, TimeUnit.SECONDS);
        assertTrue(Files.exists(dir.resolve("world.myworld")), "saving creates indexed world storage");
        InstanceContainer reopened = new InstanceContainer(UUID.randomUUID(), DimensionType.OVERWORLD,
                IndexedHouseLoader.open(dir));
        reopened.loadChunk(0, 0).get(30, TimeUnit.SECONDS);
        assertEquals(Block.GOLD_BLOCK.stateId(), reopened.getBlock(2, 1, 2).stateId());
    }

    @Test
    void prefetchedDataFeedsRealChunkLoaderAndKeepsEdits(@TempDir Path dir) throws Exception {
        var original = new InstanceContainer(UUID.randomUUID(), DimensionType.OVERWORLD, IndexedHouseLoader.open(dir));
        original.loadChunk(0, 0).get(30, TimeUnit.SECONDS);
        original.setBlock(1, 2, 3, Block.DIAMOND_BLOCK);
        original.saveChunksToStorage().get(30, TimeUnit.SECONDS);
        var local = com.mythicmc.sandboxmc.house.storage.IndexedWorldFile.local(dir.resolve(IndexedHouseLoader.FILE_NAME));
        var reads = new java.util.concurrent.atomic.AtomicInteger();
        var source = new com.mythicmc.sandboxmc.house.storage.IndexedWorldFile.Source() {
            public long size() throws java.io.IOException { return local.size(); }
            public byte[] read(long offset, int length) throws java.io.IOException {
                reads.incrementAndGet(); return local.read(offset, length);
            }
        };
        var loader = new IndexedHouseLoader(new com.mythicmc.sandboxmc.house.storage.IndexedWorldFile(source));
        try (var ranges = java.util.concurrent.Executors.newFixedThreadPool(2)) {
            loader.prefetch(java.util.List.of(0L), ranges);
            int before = reads.get();
            var instance = new InstanceContainer(UUID.randomUUID(), DimensionType.OVERWORLD, loader);
            instance.loadChunk(0, 0).get(30, TimeUnit.SECONDS);
            assertEquals(before, reads.get(), "Real loader must reuse prefetched bytes");
            assertEquals(Block.DIAMOND_BLOCK.stateId(), instance.getBlock(1, 2, 3).stateId());
            instance.setBlock(1, 2, 3, Block.GOLD_BLOCK);
            instance.unloadChunk(0, 0);
            loader.prefetch(java.util.List.of(0L), ranges);
            instance.loadChunk(0, 0).get(30, TimeUnit.SECONDS);
            assertEquals(Block.GOLD_BLOCK.stateId(), instance.getBlock(1, 2, 3).stateId(),
                    "Cached persisted chunks must never override pending edits");
        }
    }

    @Test
    void legacyAnvilHouseMigratesToIndexedStorage(@TempDir Path dir) throws Exception {
        InstanceContainer anvil = new InstanceContainer(
                UUID.randomUUID(), DimensionType.OVERWORLD, new AnvilLoader(dir));
        anvil.setChunkSupplier(LightingChunk::new);
        anvil.loadChunk(0, 0).get(30, TimeUnit.SECONDS);
        anvil.setBlock(3, 5, 7, Block.GOLD_BLOCK);
        anvil.setBlock(4, 6, 8, Block.OAK_STAIRS.withProperties(java.util.Map.of("facing", "east")));
        anvil.saveChunksToStorage().get(30, TimeUnit.SECONDS);
        MinecraftServer.getInstanceManager().unregisterInstance(anvil);
        assertTrue(Files.isDirectory(dir.resolve("region")), "arrange: the Anvil house should have a region dir");
        assertFalse(Files.exists(dir.resolve("world.polar")), "arrange: no polar file yet");

        ChunkLoader loader = HouseWorld.loader(dir, 32);

        assertTrue(loader instanceof IndexedHouseLoader, "after migration the house opens indexed storage");
        assertTrue(Files.exists(dir.resolve("world.polar")), "migration writes world.polar");
        assertTrue(Files.isDirectory(dir.resolve("region")), "migration keeps region/ as a backup");

        InstanceContainer migrated = new InstanceContainer(
                UUID.randomUUID(), DimensionType.OVERWORLD, IndexedHouseLoader.open(dir));
        migrated.loadChunk(0, 0).get(30, TimeUnit.SECONDS);
        migrated.loadChunk(1, 0).get(30, TimeUnit.SECONDS);
        assertEquals(Block.GOLD_BLOCK.stateId(), migrated.getBlock(3, 5, 7).stateId(),
                "the gold block should survive migration");
        Block stairs = migrated.getBlock(4, 6, 8);
        assertEquals(Block.OAK_STAIRS.id(), stairs.id(), "the stairs should survive migration");
        assertEquals("east", stairs.getProperty("facing"), "the stairs' state should survive migration");
        assertEquals(Block.GRASS_BLOCK.stateId(), migrated.getBlock(20, 0, 1).stateId(),
                "an Anvil-missing plot chunk must keep the generated grass platform after migration");
    }
}
