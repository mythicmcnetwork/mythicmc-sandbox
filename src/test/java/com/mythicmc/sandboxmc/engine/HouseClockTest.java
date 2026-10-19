package com.mythicmc.sandboxmc.engine;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HouseClockTest {
    private static final long MS = 1_000_000L;
    private static final long W = HouseClock.WINDOW_NANOS;

    @Test
    void oneSlowWindowDoesNotStopAFire() {
        HouseClock clock = new HouseClock();
        long t = 1_000 * MS;
        assertFalse(clock.over(t, t + 20 * MS), "first over-budget window is tolerated");
    }

    @Test
    void consecutiveOverBudgetWindowsStopTheFire() {
        HouseClock clock = new HouseClock();
        long t = 1_000 * MS;
        for (int i = 0; i < HouseClock.STRIKES - 1; i++) {
            long start = t + i * W;
            assertFalse(clock.over(start, start + 10 * MS));
            clock.charge(start, start + 10 * MS);
        }
        long start = t + (HouseClock.STRIKES - 1) * W;
        assertTrue(clock.over(start, start + 10 * MS), "over budget " + HouseClock.STRIKES + " windows running");
    }

    @Test
    void aQuietWindowResetsTheStreak() {
        HouseClock clock = new HouseClock();
        long t = 1_000 * MS;
        clock.over(t, t);
        clock.charge(t, t + 10 * MS);
        clock.over(t + W, t + W);
        clock.charge(t + W, t + W + MS);
        long start = t + 2 * W;
        assertFalse(clock.over(start, start + 10 * MS));
    }

    @Test
    void oneLongFireStopsAfterStrikesWindows() {
        HouseClock clock = new HouseClock();
        long t = 1_000 * MS;
        assertFalse(clock.over(t, t + 10 * MS));
        assertTrue(clock.over(t, t + HouseClock.STRIKES * W), "a fire running " + HouseClock.STRIKES + " windows stops");
    }

    @Test
    void overThenChargeDoesNotCountTwice() {
        HouseClock clock = new HouseClock();
        long t = 1_000 * MS;
        clock.over(t, t + 3 * MS);
        clock.charge(t, t + 3 * MS);
        clock.over(t + W, t + W);
        clock.charge(t + W, t + W);
        assertFalse(clock.over(t + 2 * W, t + 2 * W + 10 * MS), "3 ms is under budget, so no streak");
    }
}
