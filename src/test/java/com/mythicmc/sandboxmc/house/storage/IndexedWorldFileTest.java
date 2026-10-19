package com.mythicmc.sandboxmc.house.storage;

import module java.base;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class IndexedWorldFileTest {
    @TempDir Path dir;
    @Test void denseCoordinateIndexesRemainImmutableAndGenerationPinned() throws Exception {
        Path path = dir.resolve("dense");
        var writer = IndexedWorldFile.create(path, new byte[]{42});
        Map<Long, byte[]> chunks = new TreeMap<>();
        for (int x = -32; x < 32; x++) for (int z = -32; z < 32; z++)
            chunks.put(IndexedWorldFile.key(x, z), new byte[]{(byte)x, (byte)z});
        writer.save(chunks);
        var pinned = new IndexedWorldFile(path);
        try (var executor = java.util.concurrent.Executors.newFixedThreadPool(2)) {
            Map<Long, byte[]> fetched = pinned.readChunks(chunks.keySet(), executor);
            assertEquals(4096, fetched.size());
            chunks.forEach((key, bytes) -> assertArrayEquals(bytes, fetched.get(key)));
            assertThrows(UnsupportedOperationException.class, () -> fetched.clear());
            assertThrows(UnsupportedOperationException.class,
                    () -> fetched.entrySet().iterator().next().setValue(new byte[]{99}));
            writer.save(Map.of(IndexedWorldFile.key(-1, -1), new byte[]{99}));
            assertArrayEquals(new byte[]{-1, -1}, fetched.get(IndexedWorldFile.key(-1, -1)));
            assertArrayEquals(new byte[]{-1, -1}, pinned.readChunk(-1, -1));
            var reopened = new IndexedWorldFile(path);
            assertArrayEquals(new byte[]{99}, reopened.readChunk(-1, -1));
            assertArrayEquals(new byte[]{31, 31}, reopened.readChunk(31, 31));
        }
    }
    @Test void prefetchFeedsDemandWithoutMoreReadsAndSavesDoNotReturnStaleChunks() throws Exception {
        Path path = dir.resolve("cached");
        var writer = IndexedWorldFile.create(path, new byte[0]);
        writer.save(Map.of(0L, new byte[]{12}, 1L, new byte[]{13}));
        var source = new CountingSource(IndexedWorldFile.local(path));
        var reader = new IndexedWorldFile(source); reader.enableReadCache();
        try (var executor = java.util.concurrent.Executors.newFixedThreadPool(2)) {
            reader.readChunks(List.of(0L, 1L), executor);
            int before = source.bytes;
            assertArrayEquals(new byte[]{12}, reader.readChunk(0, 0));
            reader.readChunks(List.of(0L, 1L), executor);
            assertEquals(before, source.bytes, "Prefetched records must satisfy demand and repeated hints");
        }
        writer.enableReadCache();
        assertArrayEquals(new byte[]{12}, writer.readChunk(0, 0));
        writer.save(Map.of(0L, new byte[]{99}));
        assertArrayEquals(new byte[]{99}, writer.readChunk(0, 0));
        assertArrayEquals(new byte[]{12}, reader.readChunk(0, 0), "Pinned readers retain their old snapshot");
    }
    @Test void lookAheadRespectsByteBudgetAndRetriesCorruptRecords() throws Exception {
        Path path = dir.resolve("prefetch-budget");
        var file = IndexedWorldFile.create(path, new byte[0]);
        long offset = Files.size(path);
        file.save(Map.of(0L, new byte[]{10, 20, 30}));
        var source = new CountingSource(IndexedWorldFile.local(path));
        var reader = new IndexedWorldFile(source); reader.enableReadCache();
        try (var executor = java.util.concurrent.Executors.newSingleThreadExecutor()) {
            reader.prefetchChunks(List.of(0L), executor, 2);
            int before = source.bytes;
            assertArrayEquals(new byte[]{10, 20, 30}, reader.readChunk(0, 0));
            assertEquals(3, source.bytes - before, "Oversize speculation must be skipped, not truncate data");
            var corrupt = new IndexedWorldFile(IndexedWorldFile.local(path)); corrupt.enableReadCache();
            try (var raw = new RandomAccessFile(path.toFile(), "rw")) { raw.seek(offset); raw.write(99); }
            assertThrows(IOException.class, () -> corrupt.prefetchChunks(List.of(0L), executor, 3));
            try (var raw = new RandomAccessFile(path.toFile(), "rw")) { raw.seek(offset); raw.write(10); }
            corrupt.prefetchChunks(List.of(0L), executor, 3);
            assertArrayEquals(new byte[]{10, 20, 30}, corrupt.readChunk(0, 0));
        }
    }
    @Test void unloadedChunksSurvivePartialSaveAndReopen() throws Exception {
        Path path = dir.resolve("world");
        var file = IndexedWorldFile.create(path, new byte[]{42});
        file.save(Map.of(IndexedWorldFile.key(0, 0), new byte[]{1},
                IndexedWorldFile.key(624, 624), new byte[]{2}, IndexedWorldFile.key(-33, -1), new byte[]{3}));
        file.save(Map.of(IndexedWorldFile.key(0, 0), new byte[]{4}));
        var reopened = new IndexedWorldFile(path);
        assertArrayEquals(new byte[]{42}, reopened.metadata());
        assertArrayEquals(new byte[]{4}, reopened.readChunk(0, 0));
        assertArrayEquals(new byte[]{2}, reopened.readChunk(624, 624));
        assertArrayEquals(new byte[]{3}, reopened.readChunk(-33, -1));
        assertNull(reopened.readChunk(623, 624));
    }
    @Test void staleWriterCannotOverwriteNewCommit() throws Exception {
        Path path = dir.resolve("world");
        var first = IndexedWorldFile.create(path, new byte[0]);
        var stale = new IndexedWorldFile(path);
        first.save(Map.of(0L, new byte[]{1}));
        assertThrows(IOException.class, () -> stale.save(Map.of(1L, new byte[]{2})));
        assertArrayEquals(new byte[]{1}, new IndexedWorldFile(path).readChunk(0, 0));
    }
    @Test void tornHeaderFallsBackButPublishedDataCorruptionFails() throws Exception {
        Path path = dir.resolve("world");
        var file = IndexedWorldFile.create(path, new byte[0]);
        file.save(Map.of(0L, new byte[]{9})); // generation 2 uses slot 0
        byte[] committed = Files.readAllBytes(path);
        try (var raw = new RandomAccessFile(path.toFile(), "rw")) { raw.seek(40); raw.write(0xff); }
        assertEquals(1, new IndexedWorldFile(path).generation());
        Files.write(path, committed);
        try (var raw = new RandomAccessFile(path.toFile(), "rw")) {
            raw.seek(raw.length() - 1); raw.write(0xff);
        }
        assertThrows(IOException.class, () -> new IndexedWorldFile(path));
    }
    @Test void interruptedAppendDoesNotChangeCommittedState() throws Exception {
        Path path = dir.resolve("world");
        var file = IndexedWorldFile.create(path, new byte[0]);
        file.save(Map.of(0L, new byte[]{8}));
        Files.write(path, new byte[1234], StandardOpenOption.APPEND);
        assertArrayEquals(new byte[]{8}, new IndexedWorldFile(path).readChunk(0, 0));
    }
    @Test void corruptChunkIsNeverTreatedAsUngenerated() throws Exception {
        Path path = dir.resolve("world");
        var file = IndexedWorldFile.create(path, new byte[0]);
        long recordOffset = Files.size(path);
        file.save(Map.of(0L, new byte[]{9}));
        try (var raw = new RandomAccessFile(path.toFile(), "rw")) { raw.seek(recordOffset); raw.write(5); }
        assertThrows(IOException.class, () -> new IndexedWorldFile(path).readChunk(0, 0));
    }
    @Test void tenThousandBlockPlotReadsOnlyRequestedData() throws Exception {
        Path path = dir.resolve("world");
        var file = IndexedWorldFile.create(path, new byte[]{1});
        var changes = new HashMap<Long, byte[]>();
        for (int x = 0; x < 625; x += 32) for (int z = 0; z < 625; z += 32)
            changes.put(IndexedWorldFile.key(x, z), new byte[4096]);
        file.save(changes);
        var count = new CountingSource(IndexedWorldFile.local(path));
        var reader = new IndexedWorldFile(count);
        assertArrayEquals(new byte[4096], reader.readChunk(0, 0));
        assertTrue(count.bytes < 30_000, "Root, one index page and one chunk only: " + count.bytes);
        assertTrue(count.bytes < Files.size(path) / 20);
        int before = count.bytes;
        reader.readChunk(0, 0);
        assertEquals(4096, count.bytes - before, "Index page should be cached");
        assertThrows(IOException.class, () -> reader.save(Map.of(0L, new byte[0])));
    }
    @Test void compactionPreservesCurrentContentsAndSource() throws Exception {
        Path path = dir.resolve("world");
        var file = IndexedWorldFile.create(path, new byte[]{7});
        for (int i = 0; i < 8; i++) file.save(Map.of(0L, new byte[]{(byte)i}));
        byte[] original = Files.readAllBytes(path);
        Path compact = dir.resolve("compact");
        file.compactTo(compact);
        assertArrayEquals(original, Files.readAllBytes(path));
        assertArrayEquals(new byte[]{7}, new IndexedWorldFile(compact).readChunk(0, 0));
        assertTrue(Files.size(compact) < Files.size(path));
        assertThrows(IOException.class, () -> file.compactTo(compact));
    }
    @Test void neighborhoodReadsCoalesceAndVerifyEveryChunk() throws Exception {
        Path path = dir.resolve("world");
        var file = IndexedWorldFile.create(path, new byte[0]);
        Map<Long, byte[]> changes = new LinkedHashMap<>();
        for (int i = 0; i < 81; i++) changes.put(IndexedWorldFile.key(i % 9, i / 9), new byte[100]);
        long recordOffset = Files.size(path);
        file.save(changes);
        var source = new CountingSource(IndexedWorldFile.local(path));
        var reader = new IndexedWorldFile(source);
        try (var executor = java.util.concurrent.Executors.newFixedThreadPool(2)) {
            var result = reader.readChunks(changes.keySet(), executor);
            assertEquals(81, result.size());
            changes.forEach((key, bytes) -> assertArrayEquals(bytes, result.get(key)));
            assertEquals(4, source.requests, "Header, root, page and one batched chunk range");
            try (var raw = new RandomAccessFile(path.toFile(), "rw")) { raw.seek(recordOffset); raw.write(1); }
            assertThrows(IOException.class, () -> reader.readChunks(changes.keySet(), executor));
        }
    }
    @Test void concurrentChunkReadsShareIndexFetch() throws Exception {
        Path path = dir.resolve("world");
        var file = IndexedWorldFile.create(path, new byte[0]);
        file.save(Map.of(0L, new byte[]{6}));
        var delegate = IndexedWorldFile.local(path);
        var pageReads = new java.util.concurrent.atomic.AtomicInteger();
        var gate = new java.util.concurrent.CyclicBarrier(8);
        var reader = new IndexedWorldFile(new IndexedWorldFile.Source() {
            public long size() throws IOException { return delegate.size(); }
            public byte[] read(long offset, int length) throws IOException {
                if (length == 56) pageReads.incrementAndGet(); // one-entry page
                return delegate.read(offset, length);
            }
        });
        try (var executor = java.util.concurrent.Executors.newVirtualThreadPerTaskExecutor()) {
            var results = new ArrayList<java.util.concurrent.Future<byte[]>>();
            for (int i = 0; i < 8; i++) results.add(executor.submit(() -> {
                gate.await(5, java.util.concurrent.TimeUnit.SECONDS);
                return reader.readChunk(0, 0);
            }));
            for (var result : results) assertArrayEquals(new byte[]{6}, result.get(5, java.util.concurrent.TimeUnit.SECONDS));
        }
        assertEquals(1, pageReads.get());
    }
    @Test void unchangedSaveDoesNotGrowFileOrAdvanceGeneration() throws Exception {
        Path path = dir.resolve("world");
        var file = IndexedWorldFile.create(path, new byte[0]);
        var changes = Map.of(0L, new byte[]{1, 2, 3});
        file.save(changes);
        long size = Files.size(path), generation = file.generation();
        file.save(changes);
        assertEquals(size, Files.size(path));
        assertEquals(generation, file.generation());
    }
    @Test void truncatedAndEmptyExistingFilesFailClosed() throws Exception {
        Path path = dir.resolve("bad");
        Files.write(path, new byte[10]);
        assertThrows(IOException.class, () -> new IndexedWorldFile(path));
        assertThrows(IOException.class, () -> IndexedWorldFile.create(path, new byte[0]));
    }
    static final class CountingSource implements IndexedWorldFile.Source {
        final IndexedWorldFile.Source delegate;
        int bytes;
        int requests;
        CountingSource(IndexedWorldFile.Source delegate) { this.delegate = delegate; }
        public long size() throws IOException { return delegate.size(); }
        public byte[] read(long offset, int length) throws IOException {
            bytes += length; requests++;
            return delegate.read(offset, length);
        }
    }
}
