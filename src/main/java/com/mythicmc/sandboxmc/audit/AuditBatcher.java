package com.mythicmc.sandboxmc.audit;

import net.minestom.server.MinecraftServer;
import net.minestom.server.timer.TaskSchedule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * One audit row per burst of repeated actions: written once the player stops for quietMs or the burst
 * reaches maxSize. Keyed by whatever the caller keeps separate.
 */
public final class AuditBatcher<K, B extends AuditBatcher.Burst> {

    private static final Logger LOGGER = LoggerFactory.getLogger(AuditBatcher.class);

    private static final int SWEEP_TICKS = 20;

    public interface Burst {
        int size();

        long lastTouched();

        void write();
    }

    private final Map<K, B> bursts = new ConcurrentHashMap<>();
    private final String name;
    private final long quietMs;
    private final int maxSize;

    public AuditBatcher(String name, long quietMs, int maxSize) {
        this.name = name;
        this.quietMs = quietMs;
        this.maxSize = maxSize;
    }

    /** Add to it, then call settle so a full burst is written without waiting. */
    public B open(K key, Supplier<B> factory) {
        return bursts.computeIfAbsent(key, k -> factory.get());
    }

    public void settle(K key) {
        B burst = bursts.get(key);
        if (burst != null && burst.size() >= maxSize) {
            flush(key);
        }
    }

    /** Removing first means it can never be written twice. */
    public void flush(K key) {
        B burst = bursts.remove(key);
        if (burst == null || burst.size() == 0) {
            return;
        }
        try {
            burst.write();
        } catch (Throwable t) {
            // A lost row is a gap in a log; it must never propagate into whatever the player was
            // doing.
            LOGGER.warn("Audit batch '{}' failed to write one burst: {}", name, t.toString());
        }
    }

    public void discard(K key) {
        bursts.remove(key);
    }

    private void sweep() {
        long now = System.currentTimeMillis();
        for (Map.Entry<K, B> entry : bursts.entrySet()) {
            if (now - entry.getValue().lastTouched() >= quietMs) {
                flush(entry.getKey());
            }
        }
    }

    /** One task drives every batcher. */
    static void startSweeper(Iterable<AuditBatcher<?, ?>> batchers) {
        MinecraftServer.getSchedulerManager().scheduleTask(() -> {
            for (AuditBatcher<?, ?> batcher : batchers) {
                batcher.sweep();
            }
        }, TaskSchedule.tick(SWEEP_TICKS), TaskSchedule.tick(SWEEP_TICKS));
    }
}
