package com.mythicmc.sandboxmc.house.storage;

import module java.base;
import java.util.concurrent.*;
import net.minestom.server.coordinate.Point;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.InstanceContainer;

public final class HouseChunkStreaming {
    private static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger(HouseChunkStreaming.class);
    private static final ThreadFactory THREADS = Thread.ofPlatform().daemon(true).name("house-prefetch-", 0).factory();
    private static final ExecutorService RANGES = Executors.newFixedThreadPool(4, THREADS);
    private static final ThreadPoolExecutor LOOK_AHEAD = new ThreadPoolExecutor(2, 2, 0, TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(16), THREADS, new ThreadPoolExecutor.AbortPolicy());
    private static final Set<IndexedHouseLoader> BUSY = ConcurrentHashMap.newKeySet();
    private static final Semaphore LOGIN_READS = new Semaphore(2);
    // Queue cold admissions instead of competing with occupied-world ticks for the CPU quota.
    // One world prepares at a time; at most two chunk decoders run in its load batch. The permit
    // remains held through packet/light preparation, and queued work still participates in drain.
    private static final Semaphore COLD_PREPARATIONS = new Semaphore(1, true);
    private static final int COLD_LOAD_BATCH = 2;

    /** Thread-owned admission held until all started cold work and cleanup have settled. */
    public static final class ColdAdmission implements AutoCloseable {
        private final Thread owner = Thread.currentThread();
        private boolean closed;
        private ColdAdmission() { }
        public void requireHeld() {
            if (closed || Thread.currentThread() != owner)
                throw new IllegalStateException("Cold admission is not held by this thread");
        }
        @Override public void close() {
            if (Thread.currentThread() != owner)
                throw new IllegalStateException("Cold admission must close on its owning thread");
            if (!closed) { closed = true; COLD_PREPARATIONS.release(); }
        }
    }

    /** Cancellation is safe here: no world creation or ownership acquisition has started yet. */
    public static ColdAdmission acquireCold(java.util.function.BooleanSupplier demand) {
        requireAsyncColdCaller();
        Objects.requireNonNull(demand);
        try {
            while (true) {
                if (!demand.getAsBoolean()) throw new CancellationException("Cold admission no longer requested");
                if (!COLD_PREPARATIONS.tryAcquire(100, TimeUnit.MILLISECONDS)) continue;
                var admission = new ColdAdmission();
                try {
                    if (!demand.getAsBoolean()) throw new CancellationException("Cold admission no longer requested");
                    return admission;
                } catch (RuntimeException | Error failure) { admission.close(); throw failure; }
            }
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            var cancelled = new CancellationException("Cold admission interrupted");
            cancelled.initCause(interrupted);
            throw cancelled;
        }
    }

    private HouseChunkStreaming() { }
    private static IndexedHouseLoader loader(Instance instance) {
        return instance instanceof InstanceContainer container
                && container.getChunkLoader() instanceof IndexedHouseLoader indexed ? indexed : null;
    }
    static List<Long> neighborhood(int x, int z, int radius) {
        if (radius < 0 || radius > 10) throw new IllegalArgumentException("Unbounded prefetch");
        List<Long> result = new ArrayList<>();
        for (int ring = 0; ring <= radius; ring++)
            for (int dx = -ring; dx <= ring; dx++) for (int dz = -ring; dz <= ring; dz++)
                if (Math.max(Math.abs(dx), Math.abs(dz)) == ring)
                    result.add(IndexedWorldFile.key(Math.addExact(x, dx), Math.addExact(z, dz)));
        return result;
    }
    private static List<Long> missing(Instance instance, Point destination, int radius) {
        List<Long> coordinates = neighborhood(destination.chunkX(), destination.chunkZ(), Math.clamp(radius, 0, 10));
        coordinates.removeIf(key -> instance.getChunk(IndexedWorldFile.x(key), IndexedWorldFile.z(key)) != null);
        return coordinates;
    }
    /** Async configuration thread only. Batch spawn reads before Minestom requests individual chunks. */
    public static void prepareLogin(Instance instance, Point destination, int radius) {
        IndexedHouseLoader loader = loader(instance);
        if (loader == null) return;
        boolean acquired = false;
        try {
            LOGIN_READS.acquire(); acquired = true;
            loader.prefetch(missing(instance, destination, radius), RANGES);
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt(); throw new IllegalStateException("Spawn preparation interrupted", error);
        } catch (IOException error) { throw new UncheckedIOException("Spawn preparation failed", error); }
        finally { if (acquired) LOGIN_READS.release(); }
    }

    /**
     * Complete the first view's lazy lighting before the new world can tick or accept entities.
     * Async house construction only. The permit bounds CPU/memory across simultaneous cold joins;
     * batches also avoid creating a virtual loader thread for every chunk at once.
     */
    public static void prepareCold(com.mythicmc.sandboxmc.build.CreativeInstance instance,
                                   Point destination, int radius) {
        prepareCold(instance, destination, radius, null);
    }

    public static void prepareCold(com.mythicmc.sandboxmc.build.CreativeInstance instance,
                                   Point destination, int radius, InitialLightTemplates.FlatTerrain terrain) {
        try (var admission = acquireCold(() -> true)) {
            prepareCold(instance, destination, radius, terrain, admission);
        }
    }

    public static void prepareCold(com.mythicmc.sandboxmc.build.CreativeInstance instance,
                                   Point destination, int radius, InitialLightTemplates.FlatTerrain terrain,
                                   ColdAdmission admission) {
        requireAsyncColdCaller();
        admission.requireHeld();
        if (!instance.isInitiallyPreparing() || !instance.getPlayers().isEmpty())
            throw new IllegalStateException("Cold preparation requires an unpublished initial world");
        if (radius < 0 || radius > 33) throw new IllegalArgumentException("Invalid initial view radius");
        List<CompletableFuture<?>> batch = new ArrayList<>(COLD_LOAD_BATCH);
        List<net.minestom.server.instance.Chunk> chunks = new ArrayList<>();
        // Load the whole view before preparing packets: later generated neighbors invalidate light.
        for (int x = destination.chunkX() - radius; x <= destination.chunkX() + radius; x++) {
            for (int z = destination.chunkZ() - radius; z <= destination.chunkZ() + radius; z++) {
                try {
                    requireColdAuthority(instance);
                    batch.add(instance.loadChunk(x, z));
                } catch (RuntimeException failure) {
                    batch.add(CompletableFuture.failedFuture(failure));
                }
                if (batch.size() == COLD_LOAD_BATCH) collectColdBatch(batch, chunks);
            }
        }
        collectColdBatch(batch, chunks);
        InitialLightTemplates.SHARED.prepare(instance, destination, radius, terrain, chunks, () -> {
            for (var chunk : chunks) {
                requireColdAuthority(instance);
                net.minestom.server.network.packet.server.SendablePacket.extractServerPacket(
                        net.minestom.server.network.ConnectionState.PLAY, chunk.getFullDataPacket());
            }
        });
        requireColdAuthority(instance);
    }

    public static void requireAsyncColdCaller() {
        if (Thread.currentThread() instanceof net.minestom.server.thread.TickThread
                || Thread.currentThread() instanceof net.minestom.server.thread.TickSchedulerThread)
            throw new IllegalStateException("Cold preparation cannot block a tick thread");
    }

    private static void collectColdBatch(List<CompletableFuture<?>> batch,
                                         List<net.minestom.server.instance.Chunk> chunks) {
        // allOf settles every started load even if one fails, before creation cleanup unregisters.
        CompletableFuture.allOf(batch.toArray(CompletableFuture[]::new)).join();
        for (var future : batch) chunks.add((net.minestom.server.instance.Chunk) future.join());
        batch.clear();
    }

    private static void requireColdAuthority(com.mythicmc.sandboxmc.build.CreativeInstance instance) {
        if (!instance.isInitiallyPreparing() || !instance.isWritable())
            throw new IllegalStateException("Initial world preparation lost ownership");
    }
    public static CompletableFuture<Void> prepareInitial(Instance instance, Point destination) {
        prepareLogin(instance, destination, 1);
        List<CompletableFuture<?>> loads = new ArrayList<>();
        try {
            for (long key : neighborhood(destination.chunkX(), destination.chunkZ(), 1))
                loads.add(instance.loadChunk(IndexedWorldFile.x(key), IndexedWorldFile.z(key)));
        } catch (RuntimeException failure) { loads.add(CompletableFuture.failedFuture(failure)); }
        // Await every started loader even when one fails, so lifecycle drain cannot seal too early.
        return CompletableFuture.allOf(loads.toArray(CompletableFuture[]::new));
    }

    /** Best effort: bounded globally, at most one speculative request per plot, no tick-thread I/O. */
    public static void hint(Instance instance, Point destination, int radius) {
        IndexedHouseLoader loader = loader(instance);
        if (loader == null || !BUSY.add(loader)) return;
        try {
            LOOK_AHEAD.execute(() -> {
                try { loader.prefetch(missing(instance, destination, radius), RANGES); }
                catch (IOException | RuntimeException error) {
                    // Demand reads retain normal failure semantics; a hint never changes the world.
                    LOGGER.debug("House look-ahead failed; demand loading will retry", error);
                } finally { BUSY.remove(loader); }
            });
        } catch (RejectedExecutionException full) { BUSY.remove(loader); }
    }
}
