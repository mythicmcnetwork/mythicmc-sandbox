package com.mythicmc.sandboxmc.house;

import com.mythicmc.sandboxmc.house.storage.HouseChunkStreaming;
import net.minestom.server.MinecraftServer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class HouseAdmissionCancellationTest {
    @TempDir Path root;
    @BeforeAll static void initialize() {
        try { MinecraftServer.init(); } catch (IllegalStateException already) { }
    }
    private static void cancelled(Future<?> future) throws Exception {
        var failure = assertThrows(ExecutionException.class, () -> future.get(2, TimeUnit.SECONDS));
        assertInstanceOf(CancellationException.class, failure.getCause());
    }
    private static void await(CountDownLatch latch) {
        try { assertTrue(latch.await(5, TimeUnit.SECONDS)); }
        catch (InterruptedException e) { Thread.currentThread().interrupt(); throw new AssertionError(e); }
    }
    @Test void abandonedCreatorDoesNotAllocateAndLiveSamePlotConsumerStillCreatesOnce() throws Exception {
        var manager = new HouseManager(root);
        var owner = UUID.randomUUID();
        var demand = new AtomicBoolean(true);
        var waiting = new CountDownLatch(1);
        var secondWaiting = new CountDownLatch(1);
        var created = new AtomicInteger();
        manager.onHouseLoaded(house -> created.incrementAndGet());
        var before = new HashSet<>(MinecraftServer.getInstanceManager().getInstances());
        try (var workers = Executors.newVirtualThreadPerTaskExecutor()) {
            Future<HouseManager.PreparedHouse> live;
            try (var occupied = HouseChunkStreaming.acquireCold(() -> true)) {
                var abandoned = workers.submit(() -> manager.prepareForJoin(owner, 1, () -> {
                    waiting.countDown(); return demand.get();
                }));
                await(waiting);
                live = workers.submit(() -> manager.prepareForJoin(owner, 1, () -> {
                    secondWaiting.countDown(); return true;
                }));
                demand.set(false);
                cancelled(abandoned);
                await(secondWaiting);
                assertFalse(Files.exists(root.resolve(owner.toString())));
                assertEquals(before, new HashSet<>(MinecraftServer.getInstanceManager().getInstances()));
                assertEquals(1, manager.pendingPreparations());
            }
            try (var prepared = live.get(10, TimeUnit.SECONDS)) {
                assertEquals(1, created.get());
                assertSame(prepared.house(), manager.loadedHouse(owner, 1));
                MinecraftServer.getInstanceManager().unregisterInstance(prepared.house().instance());
            }
            assertEquals(0, manager.pendingPreparations());
        }
    }
    @Test void cancellingStartedCreationDoesNotDiscardItAndLoadedFastPathNeedsNoPermit() throws Exception {
        var manager = new HouseManager(root);
        var demand = new AtomicBoolean(true);
        var created = new CountDownLatch(1);
        var finish = new CountDownLatch(1);
        manager.onHouseLoaded(house -> { created.countDown(); await(finish); });
        var owner = UUID.randomUUID();
        try (var workers = Executors.newVirtualThreadPerTaskExecutor()) {
            var loading = workers.submit(() -> manager.prepareForJoin(owner, 1, demand::get));
            try {
                await(created);
                demand.set(false);
                assertFalse(loading.isDone());
                assertEquals(1, manager.pendingPreparations());
            } finally { finish.countDown(); }
            try (var prepared = loading.get(10, TimeUnit.SECONDS)) {
                var house = prepared.house();
                try (var occupied = HouseChunkStreaming.acquireCold(() -> true)) {
                    assertSame(house, workers.submit(() -> manager.getOrCreate(owner, 1)).get(1, TimeUnit.SECONDS));
                } finally { MinecraftServer.getInstanceManager().unregisterInstance(house.instance()); }
            }
            assertEquals(0, manager.pendingPreparations());
        }
    }
}
