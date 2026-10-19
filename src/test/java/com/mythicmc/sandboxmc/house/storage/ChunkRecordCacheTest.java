package com.mythicmc.sandboxmc.house.storage;

import module java.base;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ChunkRecordCacheTest {
    @Test void byteAndEntryBudgetsEvictLeastRecentlyUsed() {
        var cache = new ChunkRecordCache(6, 2);
        var a = new ChunkRecordCache.Key(1, 1, 3);
        var b = new ChunkRecordCache.Key(1, 2, 3);
        var c = new ChunkRecordCache.Key(1, 3, 3);
        cache.put(a, new byte[]{1, 1, 1}); cache.put(b, new byte[3]);
        assertNotNull(cache.get(a)); cache.put(c, new byte[3]);
        assertNull(cache.get(b)); assertNotNull(cache.get(a)); assertEquals(6, cache.bytes());
        cache.put(new ChunkRecordCache.Key(1, 4, 7), new byte[7]);
        assertEquals(6, cache.bytes());
    }
    @Test void arraysCannotMutateCachedData() throws Exception {
        var cache = new ChunkRecordCache(10, 2); var key = new ChunkRecordCache.Key(1, 0, 1);
        byte[] original = {4}; cache.put(key, original); original[0] = 9;
        cache.get(key)[0] = 8;
        cache.read(key, () -> { throw new AssertionError(); })[0] = 7;
        assertArrayEquals(new byte[]{4}, cache.get(key));
    }
    @Test void concurrentDemandSharesReadAndFailureCanRetry() throws Exception {
        var cache = new ChunkRecordCache(100, 10); var key = new ChunkRecordCache.Key(1, 0, 1);
        var entered = new CountDownLatch(1); var release = new CountDownLatch(1);
        var reads = new AtomicInteger();
        try (var executor = Executors.newFixedThreadPool(8)) {
            List<Future<byte[]>> futures = new ArrayList<>();
            for (int i = 0; i < 8; i++) futures.add(executor.submit(() -> cache.read(key, () -> {
                reads.incrementAndGet(); entered.countDown();
                try { if (!release.await(5, TimeUnit.SECONDS)) throw new IOException("Timeout"); }
                catch (InterruptedException e) { throw new IOException(e); }
                return new byte[]{3};
            })));
            assertTrue(entered.await(5, TimeUnit.SECONDS)); release.countDown();
            for (var future : futures) assertArrayEquals(new byte[]{3}, future.get(5, TimeUnit.SECONDS));
            assertEquals(1, reads.get());
        }
        var other = new ChunkRecordCache.Key(2, 0, 1);
        assertThrows(IOException.class, () -> cache.read(other, () -> { throw new IOException("failed"); }));
        assertArrayEquals(new byte[]{5}, cache.read(other, () -> new byte[]{5}));
    }
}
