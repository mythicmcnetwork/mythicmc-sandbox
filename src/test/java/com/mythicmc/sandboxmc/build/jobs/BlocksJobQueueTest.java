package com.mythicmc.sandboxmc.build.jobs;

import com.mythicmc.sandboxmc.build.blockvolume.BlockVolume;
import com.mythicmc.sandboxmc.build.blockvolume.BlockVolumeBuilder;
import com.mythicmc.sandboxmc.build.history.Change;
import com.mythicmc.sandboxmc.build.history.ChangeType;
import com.mythicmc.sandboxmc.build.jobs.work.pasting.Pasting;
import com.mythicmc.sandboxmc.build.jobs.work.pasting.PastingWork;
import com.mythicmc.sandboxmc.build.masks.lookup.MaskLookup;
import com.mythicmc.sandboxmc.build.masks.lookup.MaskWorkCache;
import com.mythicmc.sandboxmc.build.jobs.work.cuboid.ReplaceWork;
import com.mythicmc.sandboxmc.build.jobs.work.cuboid.SetCuboidWork;
import com.mythicmc.sandboxmc.build.tools.CreativeToolType;
import net.minestom.server.MinecraftServer;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.instance.ChunkLoader;
import net.minestom.server.instance.InstanceContainer;
import net.minestom.server.instance.LightingChunk;
import net.minestom.server.instance.block.Block;
import net.minestom.server.world.DimensionType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.UUID;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BlocksJobQueueTest {
    @BeforeAll
    static void init() {
        try {
            MinecraftServer.init();
        } catch (IllegalStateException ignored) {
        }
    }

    @Test
    void queuedCuboidFillDrainsAndProducesUndoChange() throws Exception {
        InstanceContainer instance = new InstanceContainer(UUID.randomUUID(), DimensionType.OVERWORLD, (ChunkLoader) null);
        instance.setChunkSupplier(LightingChunk::new);
        instance.loadChunk(0, 0).get(30, TimeUnit.SECONDS);

        BlocksJobQueue queue = new BlocksJobQueue(instance, 4);
        BoundingBox cuboid = new BoundingBox(3, 2, 2, new Vec(1, 1, 1));
        SetCuboidWork work = new SetCuboidWork(instance, cuboid, Block.GOLD_BLOCK);

        BlocksJob job = queue.trySubmit(
                "fill",
                CreativeToolType.UNKNOWN,
                new JobOwner(UUID.randomUUID(), "builder"),
                work
        );
        assertNotNull(job);

        for (int i = 0; i < 20 && !job.future().isDone(); i++) {
            queue.tick();
        }

        assertTrue(job.future().isDone(), "job should finish after queue ticks");
        JobCompletion completion = job.future().get(5, TimeUnit.SECONDS);
        Change change = completion.change();
        assertNotNull(change, "job completion should include an undo change");
        assertEquals(ChangeType.SET_CUBOID, change.getType());

        for (int y = 1; y < 3; y++) {
            for (int z = 1; z < 3; z++) {
                for (int x = 1; x < 4; x++) {
                    assertEquals(Block.GOLD_BLOCK, instance.getBlock(x, y, z));
                }
            }
        }

        MinecraftServer.getInstanceManager().unregisterInstance(instance);
    }

    @Test
    void queuedReplaceOnlyChangesMatchingBlocks() throws Exception {
        InstanceContainer instance = new InstanceContainer(UUID.randomUUID(), DimensionType.OVERWORLD, (ChunkLoader) null);
        instance.setChunkSupplier(LightingChunk::new);
        instance.loadChunk(0, 0).get(30, TimeUnit.SECONDS);

        instance.setBlock(1, 1, 1, Block.STONE);
        instance.setBlock(2, 1, 1, Block.DIRT);
        instance.setBlock(3, 1, 1, Block.STONE);

        BlocksJobQueue queue = new BlocksJobQueue(instance, 4);
        BoundingBox cuboid = new BoundingBox(3, 1, 1, new Vec(1, 1, 1));
        ReplaceWork work = new ReplaceWork(instance, cuboid, (_instance, _blockPos, existing) ->
                existing.compare(Block.STONE) ? Block.DIAMOND_BLOCK : null);

        BlocksJob job = queue.trySubmit(
                "replace",
                CreativeToolType.REPLACE,
                new JobOwner(UUID.randomUUID(), "builder"),
                work
        );
        assertNotNull(job);

        for (int i = 0; i < 20 && !job.future().isDone(); i++) {
            queue.tick();
        }

        assertTrue(job.future().isDone(), "replace job should finish after queue ticks");
        JobCompletion completion = job.future().get(5, TimeUnit.SECONDS);
        assertEquals(ChangeType.APPLY_VOLUME, completion.change().getType());
        assertEquals(Block.DIAMOND_BLOCK, instance.getBlock(1, 1, 1));
        assertEquals(Block.DIRT, instance.getBlock(2, 1, 1));
        assertEquals(Block.DIAMOND_BLOCK, instance.getBlock(3, 1, 1));

        MinecraftServer.getInstanceManager().unregisterInstance(instance);
    }

    // Move reads a selection and then pastes it one block over, so the follow up job covers the blocks the
    // finished job just read. The queue has to drop a job before completing it, or that submit is rejected
    // as a collision with a job that is already done.
    @Test
    void completionCanQueueWorkOverTheFinishedJobsBlocks() throws Exception {
        InstanceContainer instance = new InstanceContainer(UUID.randomUUID(), DimensionType.OVERWORLD, (ChunkLoader) null);
        instance.setChunkSupplier(LightingChunk::new);
        instance.loadChunk(0, 0).get(30, TimeUnit.SECONDS);

        BlocksJobQueue queue = new BlocksJobQueue(instance, 4);
        JobOwner owner = new JobOwner(UUID.randomUUID(), "builder");
        BoundingBox cuboid = new BoundingBox(3, 1, 1, new Vec(1, 1, 1));

        BlocksJob first = queue.trySubmit("fill", CreativeToolType.UNKNOWN, owner,
                new SetCuboidWork(instance, cuboid, Block.GOLD_BLOCK));
        assertNotNull(first);

        AtomicReference<BlocksJob> second = new AtomicReference<>();
        first.future().thenAccept(_completion -> second.set(queue.trySubmit("overlapping fill",
                CreativeToolType.UNKNOWN, owner, new SetCuboidWork(instance, cuboid, Block.DIAMOND_BLOCK))));

        for (int i = 0; i < 20 && !first.future().isDone(); i++) {
            queue.tick();
        }
        assertNotNull(second.get(), "a completion should be able to queue work over the finished job's blocks");

        for (int i = 0; i < 20 && !second.get().future().isDone(); i++) {
            queue.tick();
        }
        assertEquals(Block.DIAMOND_BLOCK, instance.getBlock(1, 1, 1));
        assertEquals(Block.DIAMOND_BLOCK, instance.getBlock(3, 1, 1));

        MinecraftServer.getInstanceManager().unregisterInstance(instance);
    }

    // An unloading instance never ticks again, so its jobs must be cancelled or the drain waits forever.
    @Test
    void cancelAllReturnsActiveToZeroAndRefusesLateWork() throws Exception {
        InstanceContainer instance = new InstanceContainer(UUID.randomUUID(), DimensionType.OVERWORLD, (ChunkLoader) null);
        instance.setChunkSupplier(LightingChunk::new);
        instance.loadChunk(0, 0).get(30, TimeUnit.SECONDS);

        int before = BlocksJobQueue.activeJobs();
        BlocksJobQueue queue = new BlocksJobQueue(instance, 4);
        JobOwner owner = new JobOwner(UUID.randomUUID(), "builder");
        BlocksJob job = queue.trySubmit("fill", CreativeToolType.UNKNOWN, owner,
                new SetCuboidWork(instance, new BoundingBox(3, 1, 1, new Vec(1, 1, 1)), Block.GOLD_BLOCK));
        assertNotNull(job);
        assertEquals(before + 1, BlocksJobQueue.activeJobs());

        queue.cancelAll();
        assertEquals(before, BlocksJobQueue.activeJobs());
        assertTrue(job.future().get(5, TimeUnit.SECONDS).cancelled());
        assertNull(queue.trySubmit("late", CreativeToolType.UNKNOWN, owner,
                new SetCuboidWork(instance, new BoundingBox(1, 1, 1, new Vec(8, 1, 8)), Block.STONE)));
        assertEquals(before, BlocksJobQueue.activeJobs());

        MinecraftServer.getInstanceManager().unregisterInstance(instance);
    }

    // Undo and redo replay a recorded volume through ApplyBlockVolumeWork; nothing may land past the wall.
    @Test
    void replayedVolumeSkipsCellsOutsideThePlot() throws Exception {
        InstanceContainer instance = new InstanceContainer(UUID.randomUUID(), DimensionType.OVERWORLD, (ChunkLoader) null);
        instance.setChunkSupplier(LightingChunk::new);
        instance.loadChunk(0, 0).get(30, TimeUnit.SECONDS);
        com.mythicmc.sandboxmc.bounds.WorldBoundsService.set(instance,
                com.mythicmc.sandboxmc.bounds.WorldBounds.box(0, 4, 0, 64));
        try {
            BlockVolume volume = new BlockVolumeBuilder()
                    .set(3, 1, 1, Block.GOLD_BLOCK)
                    .set(4, 1, 1, Block.GOLD_BLOCK)
                    .build();
            BlocksJobQueue queue = new BlocksJobQueue(instance, 4);
            BlocksJob job = queue.trySubmit("redo", CreativeToolType.UNKNOWN,
                    new JobOwner(UUID.randomUUID(), "builder"),
                    new com.mythicmc.sandboxmc.build.jobs.work.ApplyBlockVolumeWork(instance, volume));
            assertNotNull(job);
            for (int i = 0; i < 20 && !job.future().isDone(); i++) {
                queue.tick();
            }
            assertTrue(job.future().isDone(), "a volume half outside the plot still finishes");
            assertEquals(Block.GOLD_BLOCK, instance.getBlock(3, 1, 1));
            assertEquals(Block.AIR, instance.getBlock(4, 1, 1), "x == maxXZ is past the wall");
        } finally {
            com.mythicmc.sandboxmc.bounds.WorldBoundsService.clear(instance);
            MinecraftServer.getInstanceManager().unregisterInstance(instance);
        }
    }

    @Test
    void queuedPasteAppliesVolumeAtStart() throws Exception {
        InstanceContainer instance = new InstanceContainer(UUID.randomUUID(), DimensionType.OVERWORLD, (ChunkLoader) null);
        instance.setChunkSupplier(LightingChunk::new);
        instance.loadChunk(0, 0).get(30, TimeUnit.SECONDS);

        BlockVolume volume = new BlockVolumeBuilder()
                .set(0, 0, 0, Block.EMERALD_BLOCK)
                .set(1, 0, 0, Block.GOLD_BLOCK)
                .build();
        Pasting pasting = new Pasting(
                volume,
                new MaskLookup(List.of(), MaskWorkCache.empty()),
                new Vec(5, 2, 5),
                Vec.ZERO,
                com.mythicmc.sandboxmc.build.tools.impl.copypaste.settings.ClipRotation.ZERO,
                new com.mythicmc.sandboxmc.build.tools.impl.copypaste.settings.ClipFlip(false, false, false),
                true,
                true,
                false
        );

        BlocksJobQueue queue = new BlocksJobQueue(instance, 4);
        BlocksJob job = queue.trySubmit(
                "paste",
                CreativeToolType.COPY_PASTE,
                new JobOwner(UUID.randomUUID(), "builder"),
                new PastingWork(instance, pasting)
        );
        assertNotNull(job);

        for (int i = 0; i < 20 && !job.future().isDone(); i++) {
            queue.tick();
        }

        assertTrue(job.future().isDone(), "paste job should finish after queue ticks");
        assertEquals(ChangeType.APPLY_VOLUME, job.future().get(5, TimeUnit.SECONDS).change().getType());
        assertEquals(Block.EMERALD_BLOCK, instance.getBlock(5, 2, 5));
        assertEquals(Block.GOLD_BLOCK, instance.getBlock(6, 2, 5));

        MinecraftServer.getInstanceManager().unregisterInstance(instance);
    }
}
