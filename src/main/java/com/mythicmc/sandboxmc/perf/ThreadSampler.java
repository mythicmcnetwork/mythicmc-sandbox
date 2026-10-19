package com.mythicmc.sandboxmc.perf;

import java.lang.management.ManagementFactory;
import java.lang.management.ThreadInfo;
import java.lang.management.ThreadMXBean;
import java.time.Duration;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Per-thread CPU/wait/block percentages for /performance threads. Minestom's BenchmarkManager went
 * with 26.2 (JFR events replaced it). A daemon thread diffs ThreadMXBean counters per interval;
 * percentages are of one core. Covers every live thread, not just Minestom-prefixed ones. The volatile
 * snapshot gives readers one whole interval.
 */
public final class ThreadSampler {

    private final ThreadMXBean threads = ManagementFactory.getThreadMXBean();

    private Map<Long, Counters> previous = Map.of();
    private long previousNanos;
    private volatile Map<String, Sample> results = Map.of();

    /** The scheduler is a daemon, so it never holds up shutdown. */
    void start(Duration interval) {
        if (threads.isThreadCpuTimeSupported() && !threads.isThreadCpuTimeEnabled()) {
            threads.setThreadCpuTimeEnabled(true);
        }
        // Off by default and the source of the wait/block columns; without it both read -1.
        if (threads.isThreadContentionMonitoringSupported() && !threads.isThreadContentionMonitoringEnabled()) {
            threads.setThreadContentionMonitoringEnabled(true);
        }
        sample();
        ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "mythic-thread-sampler");
            thread.setDaemon(true);
            return thread;
        });
        long millis = interval.toMillis();
        scheduler.scheduleAtFixedRate(this::sample, millis, millis, TimeUnit.MILLISECONDS);
    }

    /** Empty until the second sample lands. */
    public Map<String, Sample> results() {
        return results;
    }

    private void sample() {
        long now = System.nanoTime();
        long elapsed = now - previousNanos;
        Map<Long, Counters> current = new HashMap<>();
        Map<String, Sample> next = new LinkedHashMap<>();
        for (ThreadInfo info : threads.getThreadInfo(threads.getAllThreadIds())) {
            // Null when the thread died between listing the ids and reading it back.
            if (info == null) {
                continue;
            }
            long id = info.getThreadId();
            Counters counters = new Counters(threads.getThreadCpuTime(id), info.getWaitedTime(), info.getBlockedTime());
            current.put(id, counters);
            Counters before = previous.get(id);
            if (before == null || elapsed <= 0) {
                continue;
            }
            // Names are not unique (pools reuse one), so a repeat gets its id appended.
            String name = info.getThreadName();
            String key = next.containsKey(name) ? name + "#" + id : name;
            next.put(key, new Sample(name,
                    percent(counters.cpuNanos() - before.cpuNanos(), elapsed),
                    percent(millisToNanos(counters.waitedMs() - before.waitedMs()), elapsed),
                    percent(millisToNanos(counters.blockedMs() - before.blockedMs()), elapsed)));
        }
        previous = current;
        previousNanos = now;
        results = next;
    }

    /** A counter the JVM declined to measure reads -1; floor it at zero. */
    private static double percent(long deltaNanos, long elapsedNanos) {
        if (deltaNanos <= 0) {
            return 0;
        }
        return Math.min(100.0, deltaNanos * 100.0 / elapsedNanos);
    }

    private static long millisToNanos(long millis) {
        return millis * 1_000_000L;
    }

    /** Percent of a single core. */
    public record Sample(String name, double cpuPercent, double waitedPercent, double blockedPercent) {
    }

    private record Counters(long cpuNanos, long waitedMs, long blockedMs) {
    }
}
