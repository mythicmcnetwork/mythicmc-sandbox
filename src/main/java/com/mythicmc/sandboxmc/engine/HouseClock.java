package com.mythicmc.sandboxmc.engine;

/**
 * Wall-clock engine time per house, shared by all triggers, schedules and delayed runs, counted in 50 ms
 * windows. Fires are never skipped; a running fire stops only after STRIKES consecutive over-budget
 * windows.
 */
public final class HouseClock {

    static final long WINDOW_NANOS = 50_000_000L;
    public static final long BUDGET_NANOS = 5_000_000L;
    private static final long WARN_EVERY_NANOS = 60_000_000_000L;
    /** One slow tick is not abuse. */
    static final int STRIKES = 3;

    // nanoTime has an arbitrary origin, so the first call seeds both clocks.
    private boolean started;
    private long windowStart;
    private long used;
    private int strikes;
    private boolean warned;
    private long lastWarn;

    /** True once the fire has pushed this window over budget and STRIKES windows in a row were over. */
    public synchronized boolean over(long fireStart, long now) {
        chargeTo(fireStart, now);
        return strikes + 1 >= STRIKES && used > BUDGET_NANOS;
    }

    public synchronized void charge(long fireStart, long now) {
        chargeTo(fireStart, now);
    }

    // The fire charged so far and up to when, so over() and charge() never count the same time twice.
    private long chargedFire;
    private long chargedUntil;
    private boolean charging;

    /** Charges the fire's time not yet counted, window by window, so one long fire builds its own strikes. */
    private void chargeTo(long fireStart, long now) {
        long from = charging && chargedFire == fireStart ? chargedUntil : fireStart;
        roll(from);
        while (from < now) {
            long until = Math.min(now, windowStart + WINDOW_NANOS);
            used += until - Math.max(from, windowStart);
            from = until;
            if (from < now) {
                roll(from);
            }
        }
        charging = true;
        chargedFire = fireStart;
        chargedUntil = Math.max(from, now);
    }

    /** At most once a minute, so a house stuck over budget doesn't flood the log. */
    public synchronized boolean shouldWarn(long now) {
        if (warned && now - lastWarn < WARN_EVERY_NANOS) {
            return false;
        }
        warned = true;
        lastWarn = now;
        return true;
    }

    private void roll(long now) {
        if (!started || now - windowStart >= WINDOW_NANOS) {
            // Only back-to-back windows count as a streak.
            boolean adjacent = started && now - windowStart < 2 * WINDOW_NANOS;
            strikes = adjacent && used > BUDGET_NANOS ? strikes + 1 : 0;
            // Windows stay on a fixed grid once seeded.
            windowStart = started ? now - (now - windowStart) % WINDOW_NANOS : now;
            started = true;
            used = 0;
        }
    }
}
