package com.mythicmc.sandboxmc.build.blockchange;

import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.CoordConversion;
import net.minestom.server.instance.Chunk;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.LightingChunk;
import net.minestom.server.timer.ExecutionType;
import net.minestom.server.timer.TaskSchedule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Throttle in front of {@link Chunk#sendChunk()} for bulk block edits. {@code sendChunk()} only pushes onto the player's
 * un-deduplicated, rate-limited chunk queue (shared with terrain streaming), so resending per block batch flooded it and
 * clients rendered stale or missing chunks. Callers {@link #mark} chunks; once per tick at TICK_END a bounded batch of
 * distinct dirty chunks is relit once and sent once. Whatever is still dirty waits for the next flush.
 */
public final class ChunkResends {
    private static final Logger LOG = LoggerFactory.getLogger(ChunkResends.class);

    /** Mute time after a resend; five resends a second still reads as live progress. */
    private static final int MIN_TICKS_BETWEEN_RESENDS = 4;

    /**
     * Distinct chunks flushed per instance per tick, near the client's initial chunk budget so bursts drain
     * without starving terrain streaming.
     */
    private static final int MAX_CHUNKS_PER_FLUSH = 8;

    private static final int IDLE_FORGET_TICKS = 100;

    /** "Never resent". Not Long.MIN_VALUE: {@code now - lastSent} would overflow negative and read as muted forever. */
    private static final long NEVER_SENT = Long.MIN_VALUE / 2;

    private static final Map<Instance, Pending> PENDING = new ConcurrentHashMap<>();
    private static volatile boolean started;
    private static volatile long tick;

    private ChunkResends() {
    }

    public static void markBlock(Instance instance, int blockX, int blockZ) {
        mark(instance, CoordConversion.globalToChunk(blockX), CoordConversion.globalToChunk(blockZ));
    }

    public static void mark(Instance instance, int chunkX, int chunkZ) {
        ensureStarted();
        PENDING.computeIfAbsent(instance, i -> new Pending())
                .mark(CoordConversion.chunkIndex(chunkX, chunkZ));
    }

    private static synchronized void ensureStarted() {
        if (started) {
            return;
        }
        started = true;
        MinecraftServer.getSchedulerManager().scheduleTask(
                ChunkResends::flush, TaskSchedule.tick(1), TaskSchedule.tick(1), ExecutionType.TICK_END);
    }

    static int flush() {
        tick++;
        int sent = 0;
        for (Map.Entry<Instance, Pending> entry : PENDING.entrySet()) {
            Instance instance = entry.getKey();
            Pending pending = entry.getValue();
            if (!instance.isRegistered()) {
                PENDING.remove(instance);
                continue;
            }
            int instanceSent = flushInstance(instance, pending);
            sent += instanceSent;
            if (instanceSent == 0 && pending.isIdle(tick)) {
                PENDING.remove(instance);
            }
        }
        return sent;
    }

    private static int flushInstance(Instance instance, Pending pending) {
        List<Chunk> batch = pending.take(instance, tick);
        if (batch.isEmpty()) {
            return 0;
        }

        // Relight once per batch. Light crosses chunk borders, so relight also returns neighbours with no change of their own;
        // those are sent inline and recorded as sent, not re-marked, so this does not feed itself a fresh border every tick.
        Set<Chunk> toResend = new LinkedHashSet<>(batch);
        if (batch.stream().anyMatch(chunk -> chunk instanceof LightingChunk)) {
            try {
                toResend.addAll(LightingChunk.relight(instance, batch));
            } catch (RuntimeException e) {
                LOG.warn("Relight after a bulk change failed, resending touched chunks only: {}", e.getMessage());
            }
        }

        for (Chunk chunk : toResend) {
            chunk.sendChunk();
            pending.markSent(CoordConversion.chunkIndex(chunk.getChunkX(), chunk.getChunkZ()), tick);
        }
        return toResend.size();
    }

    private static final class Pending {
        private final LongLinkedOpenHashSet dirty = new LongLinkedOpenHashSet();
        private final Long2LongOpenHashMap lastSentTick = new Long2LongOpenHashMap();

        Pending() {
            lastSentTick.defaultReturnValue(NEVER_SENT);
        }

        synchronized void mark(long chunkIndex) {
            dirty.add(chunkIndex);
        }

        synchronized void markSent(long chunkIndex, long now) {
            dirty.remove(chunkIndex);
            lastSentTick.put(chunkIndex, now);
        }

        synchronized boolean isIdle(long now) {
            if (!dirty.isEmpty()) {
                return false;
            }
            lastSentTick.long2LongEntrySet().removeIf(e -> now - e.getLongValue() > IDLE_FORGET_TICKS);
            return lastSentTick.isEmpty();
        }

        synchronized List<Chunk> take(Instance instance, long now) {
            if (dirty.isEmpty()) {
                return List.of();
            }
            List<Chunk> batch = new ArrayList<>(Math.min(dirty.size(), MAX_CHUNKS_PER_FLUSH));
            LongIterator it = dirty.iterator();
            while (it.hasNext() && batch.size() < MAX_CHUNKS_PER_FLUSH) {
                long index = it.nextLong();
                if (now - lastSentTick.get(index) < MIN_TICKS_BETWEEN_RESENDS) {
                    continue; // still muted; leave it dirty for a later flush
                }
                it.remove();
                Chunk chunk = instance.getChunk(
                        CoordConversion.chunkIndexGetX(index), CoordConversion.chunkIndexGetZ(index));
                if (chunk == null || !chunk.isLoaded()) {
                    lastSentTick.remove(index);
                    continue; // unloaded since it was marked: nothing to resend
                }
                batch.add(chunk);
            }
            return batch;
        }
    }
}
