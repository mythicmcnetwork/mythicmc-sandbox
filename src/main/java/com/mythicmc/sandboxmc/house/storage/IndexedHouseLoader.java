package com.mythicmc.sandboxmc.house.storage;

import module java.base;
import net.hollowcube.polar.PolarChunk;
import net.hollowcube.polar.PolarLoader;
import net.hollowcube.polar.PolarReader;
import net.hollowcube.polar.PolarWorld;
import net.hollowcube.polar.PolarWriter;
import net.minestom.server.instance.Chunk;
import net.minestom.server.instance.ChunkLoader;
import net.minestom.server.instance.Instance;

/**
 * Uses Polar only as an independently compressed per-chunk codec, not as a whole-world container.
 * No decoded distant chunks are retained. Unloads capture edits until the next save barrier.
 */
public final class IndexedHouseLoader implements ChunkLoader {
    public static final String FILE_NAME = "world.myworld";
    private final IndexedWorldFile file;
    private final PolarWorld metadata;
    private final Map<Long, PolarChunk> pending = new HashMap<>();

    public IndexedHouseLoader(IndexedWorldFile file) {
        this.file = file;
        file.enableReadCache();
        this.metadata = PolarReader.read(file.metadata());
        if (!metadata.chunks().isEmpty()) throw new IllegalArgumentException("World metadata contains chunks");
    }

    /** Pin the committed generation in constant time; unsaved and pending chunks are not included. */
    public IndexedWorldFile.Snapshot snapshot() {
        return file.snapshot();
    }

    public static IndexedHouseLoader open(Path directory) throws IOException {
        Files.createDirectories(directory);
        try (var channel = java.nio.channels.FileChannel.open(directory.resolve(".world-migration.lock"),
                StandardOpenOption.CREATE, StandardOpenOption.WRITE); var lock = channel.tryLock()) {
            if (lock == null) throw new IOException("World migration already running");
            return openLocked(directory);
        } catch (java.nio.channels.OverlappingFileLockException error) {
            throw new IOException("World migration already running", error);
        }
    }

    private static IndexedHouseLoader openLocked(Path directory) throws IOException {
        Path target = directory.resolve(FILE_NAME);
        if (Files.exists(target)) return new IndexedHouseLoader(new IndexedWorldFile(target));
        Files.createDirectories(directory);
        Path legacy = directory.resolve("world.polar");
        Path staging = Files.createTempFile(directory, "world-import-", ".myworld");
        Files.delete(staging);
        try {
            PolarWorld source = Files.exists(legacy) ? PolarReader.read(Files.readAllBytes(legacy)) : new PolarWorld();
            IndexedWorldFile converted = IndexedWorldFile.create(staging, metadataBytes(source));
            Map<Long, byte[]> batch = new HashMap<>();
            for (PolarChunk chunk : source.chunks()) {
                batch.put(IndexedWorldFile.key(chunk.x(), chunk.z()), encode(source, chunk));
                if (batch.size() == 32) { converted.save(batch); batch.clear(); }
            }
            converted.save(batch);
            // Verify every record before publishing a migration. Legacy files are retained untouched.
            for (PolarChunk chunk : source.chunks()) {
                byte[] expected = encode(source, chunk);
                if (!Arrays.equals(expected, converted.readChunk(chunk.x(), chunk.z())))
                    throw new IOException("World migration verification failed");
            }
            if (Files.exists(target)) throw new IOException("Another world migration published first");
            Files.move(staging, target, StandardCopyOption.ATOMIC_MOVE);
            return new IndexedHouseLoader(new IndexedWorldFile(target));
        } finally { Files.deleteIfExists(staging); }
    }

    public static byte[] metadataBytes(PolarWorld source) {
        return PolarWriter.write(copy(source, List.of(), source.userData()));
    }
    public static byte[] encode(PolarWorld metadata, PolarChunk chunk) {
        return PolarWriter.write(copy(metadata, List.of(chunk), new byte[0]));
    }
    private static PolarWorld copy(PolarWorld source, List<PolarChunk> chunks, byte[] userData) {
        return new PolarWorld(source.version(), source.dataVersion(), source.compression(),
                source.minSection(), source.maxSection(), userData, chunks);
    }
    private PolarLoader codec(PolarChunk chunk) {
        return new PolarLoader(copy(metadata, chunk == null ? List.of() : List.of(chunk), metadata.userData()));
    }

    @Override public boolean supportsParallelLoading() { return true; }
    @Override public boolean supportsParallelSaving() { return true; }
    @Override public void loadInstance(Instance instance) { codec(null).loadInstance(instance); }

    @Override public Chunk loadChunk(Instance instance, int x, int z) {
        try {
            PolarChunk dirty;
            synchronized (this) { dirty = pending.get(IndexedWorldFile.key(x, z)); }
            if (dirty != null) return codec(dirty).loadChunk(instance, x, z);
            byte[] bytes = file.readChunk(x, z);
            if (bytes == null) return null;
            PolarWorld world = PolarReader.read(bytes);
            if (world.chunks().size() != 1 || world.chunkAt(x, z) == null
                    || world.minSection() != metadata.minSection() || world.maxSection() != metadata.maxSection())
                throw new IOException("World chunk does not match its index");
            return new PolarLoader(world).loadChunk(instance, x, z);
        } catch (IOException error) { throw new UncheckedIOException(error); }
    }

    /** Called off the tick by the bounded look-ahead worker or async login configuration. */
    public void prefetch(Collection<Long> coordinates, java.util.concurrent.Executor ranges) throws IOException {
        List<Long> clean = new ArrayList<>(coordinates);
        synchronized (this) { clean.removeIf(pending::containsKey); }
        file.prefetchChunks(clean, ranges, 16L * 1024 * 1024);
    }

    private PolarChunk capture(Chunk chunk) {
        PolarLoader codec = codec(null);
        codec.saveChunk(chunk); // No save path: capture only, no Polar whole-world file write.
        return Objects.requireNonNull(codec.world().chunkAt(chunk.getChunkX(), chunk.getChunkZ()));
    }
    @Override public synchronized void unloadChunk(Chunk chunk) {
        pending.put(IndexedWorldFile.key(chunk.getChunkX(), chunk.getChunkZ()), capture(chunk));
    }
    @Override public void saveChunk(Chunk chunk) { saveChunks(List.of(chunk)); }
    @Override public void saveInstance(Instance instance) { saveChunks(instance.getChunks()); }
    @Override public synchronized void saveChunks(Collection<Chunk> chunks) {
        for (Chunk chunk : chunks)
            pending.put(IndexedWorldFile.key(chunk.getChunkX(), chunk.getChunkZ()), capture(chunk));
        Map<Long, byte[]> changes = new HashMap<>();
        pending.forEach((key, chunk) -> changes.put(key, encode(metadata, chunk)));
        try {
            file.save(changes);
            pending.clear(); // Keep captured edits after any failed commit, for retry.
        } catch (IOException error) { throw new UncheckedIOException(error); }
    }
}
