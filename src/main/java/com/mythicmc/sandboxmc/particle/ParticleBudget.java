package com.mythicmc.sandboxmc.particle;

/** Shared by all emitters seen by a viewer; monotonic time also works for off-tick effects. */
final class ParticleBudget {
    static final int PACKETS_PER_SECOND = 1200;
    static final int BURST = 120;
    private double tokens = BURST;
    private long updated;

    ParticleBudget(long now) { updated = now; }

    synchronized int take(int requested, long now) {
        long elapsed = Math.max(0, now - updated);
        tokens = Math.min(BURST, tokens + elapsed / 1_000_000_000.0 * PACKETS_PER_SECOND);
        updated = Math.max(updated, now);
        int granted = Math.min(Math.max(0, requested), (int) tokens);
        tokens -= granted;
        return granted;
    }
}
