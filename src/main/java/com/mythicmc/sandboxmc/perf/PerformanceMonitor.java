package com.mythicmc.sandboxmc.perf;

import net.minestom.server.event.GlobalEventHandler;
import net.minestom.server.event.server.ServerTickMonitorEvent;
import net.minestom.server.monitoring.TickMonitor;

import java.time.Duration;
import java.util.Arrays;
import java.util.Map;

/**
 * Rolling sampler behind /performance: keeps the last WINDOW ServerTickMonitorEvent samples in a ring
 * buffer for avg/p95/peak MSPT and TPS. Writes happen on the tick thread and reads on the command
 * thread, so both take the instance lock.
 */
public final class PerformanceMonitor {

    /** About 30s of ticks at 20 TPS. */
    private static final int WINDOW = 600;

    private static final Duration CPU_SAMPLE_INTERVAL = Duration.ofSeconds(2);

    private static PerformanceMonitor instance;

    private final ThreadSampler threadSampler = new ThreadSampler();
    private final double[] tickTimes = new double[WINDOW];
    private double lastAcquisitionMs;
    private int count;
    private int head;

    private PerformanceMonitor() {
    }

    /** Idempotent; call once at startup. */
    public static void init(GlobalEventHandler events) {
        if (instance != null) {
            return;
        }
        PerformanceMonitor monitor = new PerformanceMonitor();
        instance = monitor;
        events.addListener(ServerTickMonitorEvent.class, event -> monitor.record(event.getTickMonitor()));
        monitor.threadSampler.start(CPU_SAMPLE_INTERVAL);
    }

    public static PerformanceMonitor get() {
        return instance;
    }

    public Map<String, ThreadSampler.Sample> threads() {
        return threadSampler.results();
    }

    private synchronized void record(TickMonitor tick) {
        tickTimes[head] = tick.getTickTime();
        head = (head + 1) % WINDOW;
        if (count < WINDOW) {
            count++;
        }
        lastAcquisitionMs = tick.getAcquisitionTime();
    }

    public synchronized Stats snapshot() {
        if (count == 0) {
            return null;
        }
        double[] sorted = new double[count];
        double sum = 0;
        for (int i = 0; i < count; i++) {
            sorted[i] = tickTimes[i];
            sum += tickTimes[i];
        }
        Arrays.sort(sorted);
        double avg = sum / count;
        double max = sorted[count - 1];
        double p95 = sorted[Math.min(count - 1, (int) (count * 0.95))];
        // Below the 50 ms tick budget the server still runs at a full 20 TPS.
        double tps = Math.min(20.0, 1000.0 / Math.max(avg, 0.0001));
        return new Stats(avg, p95, max, tps, lastAcquisitionMs, count);
    }

    /** Times are in milliseconds. */
    public record Stats(double avgMspt, double p95Mspt, double maxMspt, double tps,
                        double acquisitionMs, int samples) {
    }
}
