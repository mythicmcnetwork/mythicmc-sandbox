package com.mythicmc.sandboxmc.presence;

import org.junit.jupiter.api.Test;
import net.minestom.server.timer.Scheduler;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class PresenceRefreshTaskTest {
    @Test
    void minestomRunsReentrantRefreshOnFollowingTick() {
        Scheduler scheduler = Scheduler.newScheduler();
        AtomicInteger refreshes = new AtomicInteger();
        PresenceRefreshTask[] holder = new PresenceRefreshTask[1];
        holder[0] = new PresenceRefreshTask(scheduler::scheduleNextTick, () -> {
            if (refreshes.incrementAndGet() == 1) holder[0].request();
        });
        for (int i = 0; i < 100; i++) holder[0].request();
        scheduler.processTick();
        assertEquals(1, refreshes.get());
        scheduler.processTick();
        assertEquals(2, refreshes.get());
        scheduler.processTick();
        assertEquals(2, refreshes.get());
    }

    @Test
    void burstChangesShareOneRefreshAndLaterChangesStillRefresh() {
        List<Runnable> nextTick = new ArrayList<>();
        AtomicInteger refreshes = new AtomicInteger();
        PresenceRefreshTask task = new PresenceRefreshTask(nextTick::add, refreshes::incrementAndGet);
        for (int i = 0; i < 100; i++) task.request();
        assertEquals(1, nextTick.size());
        assertEquals(0, refreshes.get());
        nextTick.removeFirst().run();
        assertEquals(1, refreshes.get());
        task.request();
        nextTick.removeFirst().run();
        assertEquals(2, refreshes.get());
    }

    @Test
    void changeDuringRefreshIsNotLostOrRenderedTwiceInThatPass() {
        List<Runnable> nextTick = new ArrayList<>();
        AtomicInteger refreshes = new AtomicInteger();
        PresenceRefreshTask[] holder = new PresenceRefreshTask[1];
        holder[0] = new PresenceRefreshTask(nextTick::add, () -> {
            if (refreshes.incrementAndGet() == 1) holder[0].request();
        });
        holder[0].request();
        Runnable first = nextTick.removeFirst();
        first.run();
        assertEquals(1, refreshes.get());
        assertEquals(1, nextTick.size());
        first.run(); // An obsolete callback cannot consume the newly queued change.
        assertEquals(1, refreshes.get());
        nextTick.removeFirst().run();
        assertEquals(2, refreshes.get());
    }

    @Test
    void shutdownMakesQueuedAndFutureRefreshRequestsHarmless() {
        List<Runnable> nextTick = new ArrayList<>();
        AtomicInteger refreshes = new AtomicInteger();
        PresenceRefreshTask task = new PresenceRefreshTask(nextTick::add, refreshes::incrementAndGet);
        task.request();
        task.close();
        nextTick.removeFirst().run();
        task.request();
        assertTrue(nextTick.isEmpty());
        assertEquals(0, refreshes.get());
    }

    @Test
    void rejectedSchedulingCanBeRetried() {
        List<Runnable> nextTick = new ArrayList<>();
        AtomicInteger attempts = new AtomicInteger();
        AtomicInteger refreshes = new AtomicInteger();
        PresenceRefreshTask task = new PresenceRefreshTask(callback -> {
            if (attempts.incrementAndGet() == 1) throw new IllegalStateException("stopping scheduler");
            nextTick.add(callback);
        }, refreshes::incrementAndGet);
        assertThrows(IllegalStateException.class, task::request);
        task.request();
        nextTick.removeFirst().run();
        assertEquals(1, refreshes.get());
    }
}
