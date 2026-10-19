package com.mythicmc.sandboxmc.house;

import com.mythicmc.sandboxmc.support.ScopeTestPlayer;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import net.minestom.server.network.ConnectionManager;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

import java.lang.reflect.Field;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.*;

class HouseVisitsLifecycleTest {
    @TempDir static Path root;
    static HouseManager houses;
    static House house;
    static UUID owner;
    ScopeTestPlayer player;
    Set<Player> online;
    int loadPermits;

    @BeforeAll static void createHouse() {
        try { MinecraftServer.init(); } catch (IllegalStateException alreadyInitialized) { }
        houses = new HouseManager(root);
        owner = UUID.randomUUID();
        house = houses.getOrCreate(owner, 1);
    }

    @AfterAll static void releaseHouse() {
        if (house != null) MinecraftServer.getInstanceManager().unregisterInstance(house.instance());
    }

    @BeforeEach void fixture() throws Exception {
        player = new ScopeTestPlayer(house.instance());
        @SuppressWarnings("unchecked") Set<Player> players = (Set<Player>) field(ConnectionManager.class, "playPlayers")
                .get(MinecraftServer.getConnectionManager());
        online = players;
        online.add(player); // No network handshake: lookup still exercises the real connection registry.
        loadPermits = loads().availablePermits();
        assertFalse(playerHasQueuedTask());
    }

    @AfterEach void cleanup() throws Exception {
        if (player == null) return;
        online.remove(player);
        player.getPlayerConnection().disconnect();
        await(this::settled, false, Duration.ofSeconds(5));
        player.scheduler().processTick(); // Stale queued deliveries must remain harmless.
        MinecraftServer.getSchedulerManager().processTick();
        assertEquals(0, houses.pendingPreparations());
        assertEquals(loadPermits, loads().availablePermits(), "every load slot must be returned once");
    }

    @Test void disconnectBeforeDeliveryReleasesPinWithoutPlayerTick() throws Exception {
        AtomicInteger delivered = new AtomicInteger();
        HouseVisits.prepare(player, houses, owner, 1, result -> delivered.incrementAndGet());
        await(this::playerHasQueuedTask, false, Duration.ofSeconds(5));
        online.remove(player);
        player.getPlayerConnection().disconnect();
        await(this::settled, false, Duration.ofSeconds(5));
        player.scheduler().processTick();
        assertEquals(0, delivered.get());
        assertEquals(0, houses.pendingPreparations());
    }

    @Test void latestRequestCancelsEarlierQueuedDelivery() throws Exception {
        AtomicInteger old = new AtomicInteger(), latest = new AtomicInteger();
        HouseVisits.prepare(player, houses, owner, 1, result -> old.incrementAndGet());
        await(this::playerHasQueuedTask, false, Duration.ofSeconds(5));
        HouseVisits.prepare(player, houses, owner, 1, result -> latest.incrementAndGet());
        await(() -> latest.get() == 1 && settled(), true, Duration.ofSeconds(5));
        for (int i = 0; i < 3; i++) {
            MinecraftServer.getSchedulerManager().processTick();
            player.scheduler().processTick();
        }
        assertEquals(0, old.get());
        assertEquals(1, latest.get());
    }

    // Every visit has returned its load slot and pin.
    private boolean settled() {
        try {
            return loads().availablePermits() == loadPermits && houses.pendingPreparations() == 0;
        } catch (Exception failure) { throw new AssertionError("Cannot inspect HouseVisits load slots", failure); }
    }

    private boolean playerHasQueuedTask() {
        try {
            var scheduler = player.scheduler();
            var queue = (java.util.Map<?, ?>) field(scheduler.getClass(), "tickStartTaskQueue").get(scheduler);
            return !queue.isEmpty();
        } catch (Exception failure) { throw new AssertionError("Cannot inspect fixture scheduler", failure); }
    }

    private void await(BooleanSupplier ready, boolean tickPlayer, Duration timeout) throws InterruptedException {
        long deadline = System.nanoTime() + timeout.toNanos();
        while (!ready.getAsBoolean() && System.nanoTime() - deadline < 0) {
            MinecraftServer.getSchedulerManager().processTick();
            if (tickPlayer) player.scheduler().processTick();
            Thread.sleep(10);
        }
        assertTrue(ready.getAsBoolean(), "lifecycle condition did not complete within " + timeout);
    }

    private static Semaphore loads() throws Exception { return (Semaphore) field(HouseVisits.class, "LOADS").get(null); }
    private static Field field(Class<?> type, String name) throws Exception {
        Field result = type.getDeclaredField(name);
        result.setAccessible(true);
        return result;
    }
}
