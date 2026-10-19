package com.mythicmc.sandboxmc.worldgen;

import net.kyori.adventure.nbt.CompoundBinaryTag;
import net.minestom.server.MinecraftServer;
import net.minestom.server.instance.block.Block;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class WorldDiffStoreTest {

    @BeforeAll
    static void init() {
        try {
            MinecraftServer.init();
        } catch (IllegalStateException ignored) {
            // already initialised by another test in this JVM
        }
    }

    @Test
    void signTextAndHandlerSurviveASaveAndReload(@TempDir Path dir) {
        Path file = dir.resolve("w.diffs.json");
        CompoundBinaryTag text = CompoundBinaryTag.builder().putString("probe", "hello sign").build();
        Block sign = Block.OAK_SIGN
                .withHandler(MinecraftServer.getBlockManager().getHandlerOrDummy("minecraft:sign"))
                .withNbt(text);
        WorldDiffStore store = new WorldDiffStore(file);
        store.record(3, 70, -5, sign, UUID.randomUUID());
        store.save();

        Map<String, Block> placed = new HashMap<>();
        new WorldDiffStore(file).applyTo((x, y, z, block) -> placed.put(x + "," + y + "," + z, block), 0, -1);

        Block back = placed.get("3,70,-5");
        assertNotNull(back);
        assertEquals(sign.state(), back.state());
        assertEquals(text, back.nbt());
        assertNotNull(back.handler());
        assertEquals("minecraft:sign", back.handler().getKey().asString());
    }

    @Test
    void capHoldsUnderConcurrentEdits(@TempDir Path dir) throws InterruptedException {
        WorldDiffStore store = new WorldDiffStore(dir.resolve("cap.diffs.json"));
        int threads = 8;
        int perThread = WorldDiffStore.MAX_EDITS / threads + 10_000;
        List<Thread> workers = new ArrayList<>();
        for (int t = 0; t < threads; t++) {
            int lane = t;
            workers.add(Thread.startVirtualThread(() -> {
                for (int i = 0; i < perThread; i++) {
                    store.record(lane * 1000 + i % 1000, i / 1000, 0, Block.STONE, null);
                }
            }));
        }
        for (Thread worker : workers) {
            worker.join();
        }
        assertEquals(WorldDiffStore.MAX_EDITS, store.size());
    }
}
