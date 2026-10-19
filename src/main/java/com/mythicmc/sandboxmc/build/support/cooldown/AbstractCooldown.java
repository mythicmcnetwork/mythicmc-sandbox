package com.mythicmc.sandboxmc.build.support.cooldown;

public abstract class AbstractCooldown {
    private final long duration;
    private long readyAt;

    protected AbstractCooldown(long duration) {
        this.duration = duration;
    }

    protected abstract long getNowTime();

    public boolean isOnCooldown() {
        return getNowTime() < readyAt;
    }

    public void cooldown() {
        this.readyAt = getNowTime() + duration;
    }

    public boolean cooldownIfPossible() {
        if (isOnCooldown()) {
            return false;
        }
        cooldown();
        return true;
    }

    public void clear() {
        this.readyAt = 0;
    }

    public long remaining() {
        return Math.max(0, readyAt - getNowTime());
    }
}
