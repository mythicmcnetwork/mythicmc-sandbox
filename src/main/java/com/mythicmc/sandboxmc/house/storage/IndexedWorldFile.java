package com.mythicmc.sandboxmc.house.storage;

import module java.base;

/**
 * Append-only, range-readable world container. Two checksummed commit slots point to a paged index.
 * A save writes changed records and index pages, forces them, then publishes the alternate slot.
 * Readers pin a generation. Records never change beneath an existing reader.
 */
public final class IndexedWorldFile {
    public static final int HEADER_BYTES = 192;
    private static final long MAGIC = 0x4d59544857524c44L; // MYTHWRLD
    private static final int SLOT_BYTES = 96;
    private static final int MAX_RECORD = 64 * 1024 * 1024;
    private static final int MAX_PAGES = 65_536;
    private static final int PAGE_EDGE = 32;

    /** Implementations must return exactly the requested bytes from one pinned object version. */
    public interface Source {
        long size() throws IOException;
        byte[] read(long offset, int length) throws IOException;
    }
    private record Ref(long offset, int length, byte[] hash) { }
    private record State(long generation, byte[] metadata, Map<Long, Ref> pages) { }
    private record Commit(long generation, Ref root) { }

    private static final ChunkRecordCache SHARED_RECORDS = new ChunkRecordCache(128L * 1024 * 1024, 8192);
    private static final java.util.concurrent.atomic.AtomicLong READER_IDS = new java.util.concurrent.atomic.AtomicLong();
    private final long readerId = READER_IDS.incrementAndGet();
    private volatile ChunkRecordCache records;

    public void enableReadCache() { records = SHARED_RECORDS; }
    private ChunkRecordCache.Key cacheKey(Ref ref) {
        return new ChunkRecordCache.Key(readerId, ref.offset, ref.length);
    }

    private final Source source;
    private final Path path;
    private volatile State state;
    // Index pages only, never chunk payloads. Bound memory independently of total plot size.
    private final Map<Long, Map<Long, Ref>> pageCache = new LinkedHashMap<>(16, .75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<Long, Map<Long, Ref>> entry) {
            return size() > 32;
        }
    };

    private final Map<Long, java.util.concurrent.CompletableFuture<Map<Long, Ref>>> pageLoads = new HashMap<>();

    public IndexedWorldFile(Source source) throws IOException {
        this.source = Objects.requireNonNull(source);
        this.path = null;
        this.state = readState(source);
    }

    public IndexedWorldFile(Path path) throws IOException {
        this.path = path.toAbsolutePath();
        this.source = local(this.path);
        this.state = readState(source);
    }

    public static IndexedWorldFile create(Path path, byte[] metadata) throws IOException {
        Files.createDirectories(path.toAbsolutePath().getParent());
        try (var channel = java.nio.channels.FileChannel.open(path, StandardOpenOption.CREATE_NEW,
                StandardOpenOption.READ, StandardOpenOption.WRITE)) {
            write(channel, 0, new byte[HEADER_BYTES]);
            Ref root = append(channel, rootBytes(metadata, Map.of()));
            channel.force(true);
            publish(channel, 1, root);
        }
        return new IndexedWorldFile(path);
    }

    public static Source local(Path path) {
        return new Source() {
            public long size() throws IOException { return Files.size(path); }
            public byte[] read(long offset, int length) throws IOException {
                byte[] bytes = new byte[length];
                try (var file = new RandomAccessFile(path.toFile(), "r")) {
                    file.seek(offset);
                    file.readFully(bytes);
                }
                return bytes;
            }
        };
    }

    public byte[] metadata() { return state.metadata.clone(); }
    public long generation() { return state.generation; }

    @FunctionalInterface public interface ChunkVisitor {
        void accept(int x, int z, byte[] encoded) throws IOException;
    }

    /**
     * Pin committed chunk references in constant time. Does not capture unsaved live chunks, entities or engine
     * stores; the caller must establish that barrier. Keep the underlying object/file available until export
     * finishes.
     */
    public Snapshot snapshot() { return new Snapshot(state); }

    public final class Snapshot {
        private final State pinned;
        private Snapshot(State pinned) { this.pinned = pinned; }
        public long generation() { return pinned.generation; }
        public byte[] metadata() { return pinned.metadata.clone(); }

        public void forEachChunk(ChunkVisitor visitor) throws IOException {
            Objects.requireNonNull(visitor);
            for (long pageKey : pinned.pages.keySet()) {
                for (var entry : page(pinned, pageKey).entrySet()) {
                    checkInterrupted();
                    visitor.accept(x(entry.getKey()), z(entry.getKey()), readRecord(source, entry.getValue()));
                }
            }
        }

        /**
         * Write a compact, verified copy of exactly this generation, bounded by reserved output
         * bytes. The new destination appears only after every record and the commit are forced.
         * An error retains named staging for diagnosis and never replaces an existing destination.
         * Memory is bounded by one encoded record (64 MiB), one index page, and format-bounded
         * metadata/root indexes; it does not grow with the total encoded chunk payload.
         */
        public void writeTo(Path destination, long maxBytes) throws IOException {
            if (maxBytes < HEADER_BYTES) throw new IllegalArgumentException("Insufficient snapshot byte budget");
            Path absolute = destination.toAbsolutePath().normalize();
            if (Files.exists(absolute, LinkOption.NOFOLLOW_LINKS))
                throw new IOException("World snapshot destination already exists");
            Files.createDirectories(absolute.getParent());
            Path staging = Files.createTempFile(absolute.getParent(), absolute.getFileName() + ".snapshot-", ".tmp");
            try (var channel = java.nio.channels.FileChannel.open(staging, StandardOpenOption.WRITE)) {
                write(channel, 0, new byte[HEADER_BYTES]);
                Map<Long, Ref> pages = new TreeMap<>();
                for (long pageKey : pinned.pages.keySet()) {
                    Map<Long, Ref> chunks = new TreeMap<>();
                    for (var entry : page(pinned, pageKey).entrySet()) {
                        checkInterrupted();
                        byte[] bytes = readRecord(source, entry.getValue());
                        chunks.put(entry.getKey(), appendBounded(channel, bytes, maxBytes));
                    }
                    pages.put(pageKey, appendBounded(channel, indexBytes(chunks), maxBytes));
                }
                Ref root = appendBounded(channel, rootBytes(pinned.metadata, pages), maxBytes);
                channel.force(true);
                publish(channel, pinned.generation, root);
            }
            checkInterrupted();
            Files.move(staging, absolute);
        }
    }

    private static void checkInterrupted() throws java.io.InterruptedIOException {
        if (Thread.currentThread().isInterrupted()) throw new java.io.InterruptedIOException("World snapshot interrupted");
    }

    private static Ref appendBounded(java.nio.channels.FileChannel channel, byte[] bytes, long maximum) throws IOException {
        if (bytes.length > maximum - channel.size()) throw new IOException("World snapshot exceeds reserved byte budget");
        return append(channel, bytes);
    }

    /** Only an absent index entry means ungenerated terrain. Missing/corrupt bytes are errors. */
    public byte[] readChunk(int x, int z) throws IOException {
        State snapshot = state;
        Ref ref = page(snapshot, pageKey(x, z)).get(key(x, z));
        if (ref == null) return null;
        ChunkRecordCache cache = records;
        return cache == null ? readRecord(source, ref) : cache.read(cacheKey(ref), () -> readRecord(source, ref));
    }

    public void prefetchChunks(Collection<Long> coordinates, java.util.concurrent.Executor executor,
            long byteBudget) throws IOException {
        if (byteBudget < 0) throw new IllegalArgumentException("Negative prefetch budget");
        State snapshot = state;
        ChunkRecordCache cache = records;
        if (cache == null) throw new IllegalStateException("Prefetch requires a record cache");
        List<Long> selected = new ArrayList<>();
        long bytes = 0;
        for (long key : new LinkedHashSet<>(coordinates)) {
            Ref ref = page(snapshot, pageKey(x(key), z(key))).get(key);
            if (ref == null || cache.contains(cacheKey(ref))) continue;
            if (ref.length > byteBudget - bytes) continue;
            selected.add(key); bytes += ref.length;
        }
        // Pin the selected generation without holding the save monitor across the reads.
        readChunks(snapshot, selected, executor);
    }

    private record Located(long key, Ref ref) { }

    /**
     * Prefetch a neighborhood with bounded coalesced reads instead of one read per chunk.
     * The coordinating caller must not occupy the supplied executor's only thread. Missing entries
     * are omitted; corrupt or incomplete ranges fail the entire prefetch. Decoding stays with caller.
     */
    public Map<Long, byte[]> readChunks(Collection<Long> coordinates,
            java.util.concurrent.Executor executor) throws IOException {
        return readChunks(state, coordinates, executor);
    }

    private Map<Long, byte[]> readChunks(State snapshot, Collection<Long> coordinates,
            java.util.concurrent.Executor executor) throws IOException {
        ChunkRecordCache cache = this.records;
        Map<Long, byte[]> result = new HashMap<>();
        List<Located> records = new ArrayList<>();
        for (long key : new HashSet<>(coordinates)) {
            Ref ref = page(snapshot, pageKey(x(key), z(key))).get(key);
            if (ref != null) {
                validateBounds(source, ref);
                byte[] hit = cache == null ? null : cache.get(cacheKey(ref));
                if (hit != null) result.put(key, hit);
                else records.add(new Located(key, ref));
            }
        }
        records.sort(Comparator.comparingLong(record -> record.ref.offset));
        List<List<Located>> groups = new ArrayList<>();
        List<Located> group = new ArrayList<>();
        long start = 0, end = 0;
        for (Located record : records) {
            long nextEnd = record.ref.offset + record.ref.length;
            if (!group.isEmpty() && (record.ref.offset - end > 64 * 1024
                    || nextEnd - start > 8 * 1024 * 1024)) {
                groups.add(List.copyOf(group)); group.clear();
            }
            if (group.isEmpty()) start = record.ref.offset;
            group.add(record); end = nextEnd;
        }
        if (!group.isEmpty()) groups.add(List.copyOf(group));
        var futures = new ArrayList<java.util.concurrent.CompletableFuture<Map<Long, byte[]>>>();
        for (List<Located> range : groups) futures.add(java.util.concurrent.CompletableFuture.supplyAsync(() -> {
            try {
                long offset = range.getFirst().ref.offset;
                Ref last = range.getLast().ref;
                int length = Math.toIntExact(last.offset + last.length - offset);
                byte[] bytes = source.read(offset, length);
                if (bytes.length != length) throw new EOFException("Short world range");
                Map<Long, byte[]> fetched = new HashMap<>();
                for (Located record : range) {
                    int from = Math.toIntExact(record.ref.offset - offset);
                    byte[] chunk = Arrays.copyOfRange(bytes, from, from + record.ref.length);
                    if (!MessageDigest.isEqual(digest(chunk), record.ref.hash))
                        throw new IOException("World chunk checksum mismatch");
                    if (cache != null) cache.put(cacheKey(record.ref), chunk);
                    fetched.put(record.key, chunk);
                }
                return fetched;
            } catch (IOException error) { throw new UncheckedIOException(error); }
        }, executor));
        try {
            for (var future : futures) result.putAll(future.get());
        } catch (InterruptedException error) {
            futures.forEach(future -> future.cancel(true));
            Thread.currentThread().interrupt();
            throw new IOException("World prefetch interrupted", error);
        } catch (java.util.concurrent.ExecutionException error) {
            futures.forEach(future -> future.cancel(true));
            throw new IOException("World prefetch failed", error.getCause());
        }
        // Defensively freeze an ordered copy. Packed coordinate
        // Long hashes collide on dense grids; Map.copyOf uses linear probing for those keys.
        return Collections.unmodifiableMap(new TreeMap<>(result));
    }

    public synchronized void save(Map<Long, byte[]> changes) throws IOException {
        if (path == null) throw new IOException("Read-only world snapshot");
        if (changes.isEmpty()) return;
        try (var channel = java.nio.channels.FileChannel.open(path, StandardOpenOption.READ,
                StandardOpenOption.WRITE); var lock = channel.tryLock()) {
            if (lock == null) throw new IOException("World file already has a writer");
            if (readState(source).generation != state.generation)
                throw new IOException("Stale world writer; reopen the committed generation");
            Map<Long, Map<Long, Ref>> changedPages = new TreeMap<>();
            Set<Long> dirtyPages = new HashSet<>();
            for (var entry : changes.entrySet()) {
                int x = x(entry.getKey()), z = z(entry.getKey());
                long pageKey = pageKey(x, z);
                Map<Long, Ref> page = changedPages.get(pageKey);
                if (page == null) {
                    page = new TreeMap<>(page(state, pageKey));
                    changedPages.put(pageKey, page);
                }
                byte[] bytes = entry.getValue();
                Ref previous = page.get(entry.getKey());
                if (previous != null && previous.length == bytes.length
                        && MessageDigest.isEqual(previous.hash, digest(bytes))) continue;
                page.put(entry.getKey(), append(channel, bytes));
                dirtyPages.add(pageKey);
            }
            if (dirtyPages.isEmpty()) return;
            Map<Long, Ref> pages = new TreeMap<>(state.pages);
            for (long key : dirtyPages)
                pages.put(key, append(channel, indexBytes(changedPages.get(key))));
            Ref root = append(channel, rootBytes(state.metadata, pages));
            channel.force(true);
            long generation = Math.addExact(state.generation, 1);
            publish(channel, generation, root);
            state = new State(generation, state.metadata, Collections.unmodifiableMap(new TreeMap<>(pages)));
            synchronized (pageCache) { pageCache.clear(); }
        } catch (java.nio.channels.OverlappingFileLockException error) {
            throw new IOException("World file already has a writer", error);
        }
    }

    public synchronized void compactTo(Path destination) throws IOException {
        IndexedWorldFile target = create(destination, state.metadata);
        for (long pageKey : new TreeSet<>(state.pages.keySet())) {
            Map<Long, byte[]> batch = new TreeMap<>();
            for (var entry : page(state, pageKey).entrySet())
                batch.put(entry.getKey(), readRecord(source, entry.getValue()));
            target.save(batch);
        }
    }

    private Map<Long, Ref> page(State snapshot, long pageKey) throws IOException {
        Ref ref = snapshot.pages.get(pageKey);
        if (ref == null) return Map.of();
        java.util.concurrent.CompletableFuture<Map<Long, Ref>> loading;
        boolean owner;
        synchronized (pageCache) {
            Map<Long, Ref> cached = pageCache.get(ref.offset);
            if (cached != null) return cached;
            loading = pageLoads.get(ref.offset);
            owner = loading == null;
            if (owner) {
                loading = new java.util.concurrent.CompletableFuture<>();
                pageLoads.put(ref.offset, loading);
            }
        }
        if (!owner) {
            try { return loading.get(); }
            catch (InterruptedException error) {
                Thread.currentThread().interrupt();
                throw new IOException("Index load interrupted", error);
            } catch (java.util.concurrent.ExecutionException error) {
                throw new IOException("Index load failed", error.getCause());
            }
        }
        try (var input = new DataInputStream(new ByteArrayInputStream(readRecord(source, ref)))) {
            Map<Long, Ref> result = readIndex(input, PAGE_EDGE * PAGE_EDGE);
            if (input.available() != 0) throw new IOException("Trailing page bytes");
            for (long chunk : result.keySet())
                if (pageKey(x(chunk), z(chunk)) != pageKey) throw new IOException("Chunk in wrong index page");
            synchronized (pageCache) { pageCache.put(ref.offset, result); }
            loading.complete(result);
            return result;
        } catch (Throwable error) {
            loading.completeExceptionally(error);
            throw error;
        } finally {
            synchronized (pageCache) { pageLoads.remove(ref.offset); }
        }
    }

    private static State readState(Source source) throws IOException {
        if (source.size() < HEADER_BYTES) throw new IOException("Truncated world header");
        byte[] header = source.read(0, HEADER_BYTES);
        if (header.length != HEADER_BYTES) throw new EOFException("Short world header");
        List<Commit> commits = new ArrayList<>();
        for (int slot = 0; slot < 2; slot++) {
            byte[] bytes = Arrays.copyOfRange(header, slot * SLOT_BYTES, (slot + 1) * SLOT_BYTES);
            if (bytes.length != SLOT_BYTES) throw new EOFException("Short world header");
            if (!MessageDigest.isEqual(digest(Arrays.copyOf(bytes, 64)), Arrays.copyOfRange(bytes, 64, 96)))
                continue; // An interrupted slot publication leaves the other committed slot intact.
            try (var input = new DataInputStream(new ByteArrayInputStream(bytes))) {
                if (input.readLong() != MAGIC || input.readInt() != 1) continue;
                long generation = input.readLong();
                if (generation > 0) commits.add(new Commit(generation, readRef(input)));
            }
        }
        Commit commit = commits.stream().max(Comparator.comparingLong(Commit::generation))
                .orElseThrow(() -> new IOException("No valid world commit"));
        // A valid published header with corrupt data is a hard failure, never silent rollback.
        try (var input = new DataInputStream(new ByteArrayInputStream(readRecord(source, commit.root)))) {
            int length = input.readInt();
            if (length < 0 || length > input.available()) throw new IOException("Invalid metadata length");
            byte[] metadata = input.readNBytes(length);
            Map<Long, Ref> pages = readIndex(input, MAX_PAGES);
            if (input.available() != 0) throw new IOException("Trailing root bytes");
            return new State(commit.generation, metadata, pages);
        }
    }

    private static Map<Long, Ref> readIndex(DataInputStream input, int max) throws IOException {
        int count = input.readInt();
        if (count < 0 || count > max) throw new IOException("Invalid index size");
        Map<Long, Ref> result = new TreeMap<>();
        for (int i = 0; i < count; i++) {
            long key = input.readLong();
            if (result.put(key, readRef(input)) != null) throw new IOException("Duplicate index entry");
        }
        // Defensively freeze an ordered copy. Packed coordinate
        // Long hashes collide on dense grids; Map.copyOf uses linear probing for those keys.
        return Collections.unmodifiableMap(new TreeMap<>(result));
    }
    private static Ref readRef(DataInputStream input) throws IOException {
        long offset = input.readLong();
        int length = input.readInt();
        byte[] hash = input.readNBytes(32);
        if (hash.length != 32) throw new EOFException("Truncated reference");
        return new Ref(offset, length, hash);
    }
    private static void writeIndex(DataOutputStream output, Map<Long, Ref> refs) throws IOException {
        output.writeInt(refs.size());
        for (var entry : new TreeMap<>(refs).entrySet()) {
            output.writeLong(entry.getKey());
            writeRef(output, entry.getValue());
        }
    }
    private static void writeRef(DataOutputStream output, Ref ref) throws IOException {
        output.writeLong(ref.offset);
        output.writeInt(ref.length);
        output.write(ref.hash);
    }
    private static byte[] indexBytes(Map<Long, Ref> refs) throws IOException {
        var bytes = new ByteArrayOutputStream();
        try (var output = new DataOutputStream(bytes)) { writeIndex(output, refs); }
        return bytes.toByteArray();
    }
    private static byte[] rootBytes(byte[] metadata, Map<Long, Ref> pages) throws IOException {
        if (pages.size() > MAX_PAGES) throw new IOException("World index exceeds format limit");
        var bytes = new ByteArrayOutputStream();
        try (var output = new DataOutputStream(bytes)) {
            output.writeInt(metadata.length);
            output.write(metadata);
            writeIndex(output, pages);
        }
        return bytes.toByteArray();
    }
    private static byte[] readRecord(Source source, Ref ref) throws IOException {
        validateBounds(source, ref);
        byte[] bytes = source.read(ref.offset, ref.length);
        if (bytes.length != ref.length || !MessageDigest.isEqual(digest(bytes), ref.hash))
            throw new IOException("World record checksum mismatch");
        return bytes;
    }
    private static void validateBounds(Source source, Ref ref) throws IOException {
        if (ref.offset < HEADER_BYTES || ref.length < 0 || ref.length > MAX_RECORD
                || ref.offset > source.size() - ref.length) throw new IOException("Invalid record bounds");
    }
    private static Ref append(java.nio.channels.FileChannel channel, byte[] bytes) throws IOException {
        if (bytes.length > MAX_RECORD) throw new IOException("World record exceeds format limit");
        long offset = channel.size();
        write(channel, offset, bytes);
        return new Ref(offset, bytes.length, digest(bytes));
    }
    private static void publish(java.nio.channels.FileChannel channel, long generation, Ref root) throws IOException {
        var bytes = new ByteArrayOutputStream();
        try (var output = new DataOutputStream(bytes)) {
            output.writeLong(MAGIC);
            output.writeInt(1);
            output.writeLong(generation);
            writeRef(output, root);
            output.write(digest(bytes.toByteArray()));
        }
        write(channel, (generation % 2) * SLOT_BYTES, bytes.toByteArray());
        channel.force(true);
    }
    private static void write(java.nio.channels.FileChannel channel, long offset, byte[] bytes) throws IOException {
        var buffer = java.nio.ByteBuffer.wrap(bytes);
        while (buffer.hasRemaining()) offset += channel.write(buffer, offset);
    }
    private static byte[] digest(byte[] bytes) {
        try { return MessageDigest.getInstance("SHA-256").digest(bytes); }
        catch (NoSuchAlgorithmException impossible) { throw new AssertionError(impossible); }
    }
    public static long key(int x, int z) { return ((long) x << 32) | (z & 0xffffffffL); }
    public static int x(long key) { return (int) (key >> 32); }
    public static int z(long key) { return (int) key; }
    private static long pageKey(int x, int z) { return key(Math.floorDiv(x, PAGE_EDGE), Math.floorDiv(z, PAGE_EDGE)); }
}
