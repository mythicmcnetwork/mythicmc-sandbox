package com.mythicmc.sandboxmc.perf;

import com.mythicmc.sandboxmc.core.config.Env;
import net.minestom.server.MinecraftServer;
import net.minestom.server.instance.Chunk;
import net.minestom.server.instance.Instance;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Unloads chunks with no viewers and no entities for UNSEEN_FOR (Minestom never unloads on its own,
 * and a shared world grows about 40 KB per chunk anyone has stood near). Do NOT saveChunkToStorage per
 * chunk: PolarLoader.saveChunk re-serialises the WHOLE world, up to 128 full writes per sweep. It is
 * also unnecessary: unloadChunk calls ChunkLoader.unloadChunk, where the indexed house loader buffers
 * the blocks for the next ordinary save, and shared worlds keep player edits in a separate diff store.
 * A loader whose unloadChunk drops writes would break this. Empty houses are
 * HouseManager#startIdleEviction's job.
 */
public final class ChunkSweeper {

    private static final Logger LOGGER = LoggerFactory.getLogger(ChunkSweeper.class);

    /** No I/O unless something is released. */
    private static final Duration SWEEP =
            Duration.ofSeconds(Env.getInt("SANDBOX_CHUNK_SWEEP_SECONDS", 30));

    private static final Duration UNSEEN_FOR =
            Duration.ofSeconds(Env.getInt("SANDBOX_CHUNK_UNSEEN_SECONDS", 120));

    /**
     * A world that just emptied has thousands eligible; releasing all in one tick would stall the
     * server.
     */
    private static final int MAX_PER_SWEEP = 128;

    private record ChunkKey(UUID instance, int x, int z) {
    }

    private static final Map<ChunkKey, Long> unseenSince = new ConcurrentHashMap<>();

    private static boolean started;

    private ChunkSweeper() {
    }

    public static void start() {
        if (started) {
            return;
        }
        started = true;
        MinecraftServer.getSchedulerManager()
                .buildTask(ChunkSweeper::sweep)
                .delay(SWEEP)
                .repeat(SWEEP)
                .schedule();
        LOGGER.info("Chunk sweep on: chunks with no viewers and no entities for {} are saved and unloaded.",
                UNSEEN_FOR);
    }

    private static void sweep() {
        long now = System.currentTimeMillis();
        long threshold = UNSEEN_FOR.toMillis();
        Set<ChunkKey> stillEligible = ConcurrentHashMap.newKeySet();
        int released = 0;
        int eligible = 0;

        for (Instance instance : MinecraftServer.getInstanceManager().getInstances()) {
            for (Chunk chunk : List.copyOf(instance.getChunks())) {
                ChunkKey key = new ChunkKey(instance.getUuid(), chunk.getChunkX(), chunk.getChunkZ());
                if (!chunk.getViewers().isEmpty() || !instance.getChunkEntities(chunk).isEmpty()) {
                    unseenSince.remove(key);
                    continue;
                }
                stillEligible.add(key);
                Long since = unseenSince.putIfAbsent(key, now);
                if (since == null || now - since < threshold) {
                    continue;
                }
                eligible++;
                if (released < MAX_PER_SWEEP) {
                    release(instance, chunk, key);
                    released++;
                }
            }
        }

        // Chunks no longer eligible must not linger, or the sweeper becomes the leak.
        unseenSince.keySet().retainAll(stillEligible);

        if (eligible > released) {
            LOGGER.info("Chunk sweep released {} chunk(s); {} more were eligible and wait for the next pass.",
                    released, eligible - released);
        }
    }

    /** Runs inline on the tick. One failure must not end the pass, so this logs instead of throwing. */
    private static void release(Instance instance, Chunk chunk, ChunkKey key) {
        try {
            instance.unloadChunk(chunk);
        } catch (RuntimeException e) {
            LOGGER.warn("Unloading chunk {},{} failed; it stays loaded.", key.x(), key.z(), e);
        } finally {
            unseenSince.remove(key);
        }
    }
}
