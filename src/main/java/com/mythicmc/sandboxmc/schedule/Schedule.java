package com.mythicmc.sandboxmc.schedule;

/**
 * Fired house-wide by HouseScheduler with no acting player. interval runs every intervalSeconds; daily runs
 * once per in-game day at dayTime.
 */
public final class Schedule {

    public String function;
    public String mode = "interval";
    public int intervalSeconds = 60;
    /** Plot day-time 0..23999, 0 = dawn, 6000 = noon, 18000 = midnight. */
    public int dayTime = 6000;
    /** Kept but never run, so the owner can pause without deleting. */
    public boolean enabled = true;

    public Schedule() {
    }

    public Schedule(String function) {
        this.function = function;
    }

    public boolean isDaily() {
        return "daily".equalsIgnoreCase(mode);
    }

    /** Floored at 1 so a bad value can't busy-loop the scheduler. */
    public int intervalSecondsSafe() {
        return Math.max(1, intervalSeconds);
    }

    public int dayTimeSafe() {
        int t = dayTime % 24000;
        return t < 0 ? t + 24000 : t;
    }
}
