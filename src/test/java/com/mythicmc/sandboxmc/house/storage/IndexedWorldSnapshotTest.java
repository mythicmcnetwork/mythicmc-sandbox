package com.mythicmc.sandboxmc.house.storage;

import module java.base;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class IndexedWorldSnapshotTest {
    @TempDir Path dir;

    @Test void exportsPinnedGenerationIncludingUnloadedChunksAfterLaterSaves() throws Exception {
        Path source = dir.resolve("source");
        var file = IndexedWorldFile.create(source, new byte[]{7});
        long distant = IndexedWorldFile.key(-624, 624);
        file.save(Map.of(0L, new byte[]{1}, distant, new byte[]{2}));
        var snapshot = file.snapshot();
        long generation = snapshot.generation();
        snapshot.metadata()[0] = 99;
        file.save(Map.of(0L, new byte[]{3}, 1L, new byte[]{4}));
        byte[] unchanged = Files.readAllBytes(source);
        Path exported = dir.resolve("snapshot");
        snapshot.writeTo(exported, 1024 * 1024);
        var restored = new IndexedWorldFile(exported);
        assertEquals(generation, restored.generation());
        assertArrayEquals(new byte[]{7}, restored.metadata());
        assertArrayEquals(new byte[]{1}, restored.readChunk(0, 0));
        assertArrayEquals(new byte[]{2}, restored.readChunk(-624, 624));
        assertNull(restored.readChunk(0, 1), "A post-capture chunk must not leak into the snapshot");
        assertArrayEquals(unchanged, Files.readAllBytes(source));
        assertArrayEquals(new byte[]{3}, file.readChunk(0, 0));
    }

    @Test void blockedVisitorDoesNotHoldSaveMonitorOrIncludeNewGeneration() throws Exception {
        var file = IndexedWorldFile.create(dir.resolve("source"), new byte[0]);
        file.save(Map.of(0L, new byte[]{1}, IndexedWorldFile.key(32, 0), new byte[]{2}));
        var snapshot = file.snapshot();
        var entered = new java.util.concurrent.CountDownLatch(1);
        var resume = new java.util.concurrent.CountDownLatch(1);
        Map<Long, byte[]> visited = new TreeMap<>();
        try (var executor = java.util.concurrent.Executors.newVirtualThreadPerTaskExecutor()) {
            var capture = executor.submit(() -> {
                snapshot.forEachChunk((x, z, bytes) -> {
                    entered.countDown();
                    try {
                        if (!resume.await(5, java.util.concurrent.TimeUnit.SECONDS)) throw new IOException("Test barrier timeout");
                    } catch (InterruptedException error) { Thread.currentThread().interrupt(); throw new IOException(error); }
                    visited.put(IndexedWorldFile.key(x, z), bytes);
                });
                return null;
            });
            try {
                assertTrue(entered.await(5, java.util.concurrent.TimeUnit.SECONDS));
                executor.submit(() -> { file.save(Map.of(0L, new byte[]{8}, 1L, new byte[]{9})); return null; })
                        .get(2, java.util.concurrent.TimeUnit.SECONDS);
            } finally { resume.countDown(); }
            capture.get(5, java.util.concurrent.TimeUnit.SECONDS);
        }
        assertEquals(2, visited.size());
        assertArrayEquals(new byte[]{1}, visited.get(0L));
        assertArrayEquals(new byte[]{2}, visited.get(IndexedWorldFile.key(32, 0)));
    }

    @Test void corruptionIsDetectedEvenWhenDemandReadCacheHasTheOldBytes() throws Exception {
        Path source = dir.resolve("source");
        var file = IndexedWorldFile.create(source, new byte[0]);
        long chunkOffset = Files.size(source);
        file.save(Map.of(0L, new byte[]{1}));
        file.enableReadCache();
        assertArrayEquals(new byte[]{1}, file.readChunk(0, 0));
        var snapshot = file.snapshot();
        try (var raw = new RandomAccessFile(source.toFile(), "rw")) { raw.seek(chunkOffset); raw.write(2); }
        Path exported = dir.resolve("snapshot");
        assertThrows(IOException.class, () -> snapshot.writeTo(exported, 1024));
        assertFalse(Files.exists(exported));
        assertThrows(IOException.class, () -> snapshot.forEachChunk((x, z, bytes) -> fail("Corrupt record was delivered")));
    }

    @Test void budgetExistingDestinationAndInterruptionCannotPublishIncompleteCopies() throws Exception {
        var file = IndexedWorldFile.create(dir.resolve("source"), new byte[0]);
        file.save(Map.of(0L, new byte[256]));
        var snapshot = file.snapshot();
        Path small = dir.resolve("small");
        assertThrows(IOException.class, () -> snapshot.writeTo(small, IndexedWorldFile.HEADER_BYTES + 1));
        assertFalse(Files.exists(small));
        Path existing = dir.resolve("existing");
        Files.write(existing, new byte[]{42});
        assertThrows(IOException.class, () -> snapshot.writeTo(existing, 1024));
        assertArrayEquals(new byte[]{42}, Files.readAllBytes(existing));
        Path interrupted = dir.resolve("interrupted");
        Thread.currentThread().interrupt();
        try {
            assertThrows(IOException.class, () -> snapshot.writeTo(interrupted, 1024));
            assertTrue(Thread.currentThread().isInterrupted());
        } finally { Thread.interrupted(); }
        assertFalse(Files.exists(interrupted));
    }
}
