package com.mythicmc.sandboxmc.build.support;

import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Entity;
import net.minestom.server.timer.TaskSchedule;

import java.util.concurrent.atomic.AtomicInteger;

/** Started lazily on first read so class load never depends on the server being up. */
public final class GlobalMinestomTicker {
    private static final AtomicInteger TICK = new AtomicInteger();
    private static volatile boolean started = false;

    private GlobalMinestomTicker() {}

    private static synchronized void ensureStarted() {
        if (started) {
            return;
        }
        started = true;
        MinecraftServer.getSchedulerManager().submitTask(() -> {
            TICK.incrementAndGet();
            return TaskSchedule.tick(1);
        });
    }

    public static int getTick() {
        ensureStarted();
        return TICK.get();
    }

    public static boolean every(int period, Entity entity) {
        int within = Math.abs(entity.getUuid().hashCode()) % period;
        return entity.getAliveTicks() % period == within;
    }
}
