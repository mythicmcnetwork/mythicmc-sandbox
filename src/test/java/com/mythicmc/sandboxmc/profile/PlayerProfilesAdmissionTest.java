package com.mythicmc.sandboxmc.profile;

import com.google.gson.Gson;
import com.google.gson.JsonParser;
import net.kyori.adventure.nbt.TagStringIO;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.GameMode;
import net.minestom.server.entity.Player;
import net.minestom.server.event.GlobalEventHandler;
import net.minestom.server.event.player.AsyncPlayerConfigurationEvent;
import net.minestom.server.event.player.PlayerDisconnectEvent;
import net.minestom.server.event.player.PlayerSpawnEvent;
import net.minestom.server.instance.InstanceContainer;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.network.ConnectionState;
import net.minestom.server.network.packet.server.SendablePacket;
import net.minestom.server.network.player.GameProfile;
import net.minestom.server.network.player.PlayerConnection;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class PlayerProfilesAdmissionTest {
    @TempDir Path directory;
    final List<Player> connections = new ArrayList<>();
    GlobalEventHandler events;
    PlayerProfiles profiles;
    InstanceContainer world;
    final AtomicInteger disconnects = new AtomicInteger();

    @BeforeAll static void init() {
        try { MinecraftServer.init(); } catch (IllegalStateException alreadyInitialized) { }
    }

    @BeforeEach void fixture() {
        world = MinecraftServer.getInstanceManager().createInstanceContainer();
        events = new GlobalEventHandler();
        profiles = new PlayerProfiles(directory);
        profiles.register(events);
        events.addListener(PlayerDisconnectEvent.class, ignored -> disconnects.incrementAndGet());
        MinecraftServer.getGlobalEventHandler().addChild(events);
    }

    @AfterEach void cleanup() {
        MinecraftServer.getGlobalEventHandler().removeChild(events);
        connections.forEach(player -> player.getPlayerConnection().disconnect());
        MinecraftServer.getInstanceManager().unregisterInstance(world);
    }

    @Test void configurationDisconnectBeforeProfileListenerPreservesStoredInventory() throws Exception {
        Player player = connection(UUID.randomUUID());
        String original = write(player, saved(Material.DIAMOND));
        profiles.saveAllOnline(List.of(player));
        assertEquals(original, Files.readString(file(player)), "pre-spawn autosave must also be skipped");
        player.getPlayerConnection().disconnect();
        assertEquals(1, disconnects.get(), "real CONFIGURATION disconnect fires the profile listener");
        assertEquals(original, Files.readString(file(player)));
    }

    @Test void stagedButUnspawnedDisconnectPreservesProfileAndNeverCreatesNewProfiles() throws Exception {
        Player existing = connection(UUID.randomUUID());
        String original = write(existing, saved(Material.DIAMOND));
        configure(existing);
        existing.getPlayerConnection().disconnect();
        assertEquals(original, Files.readString(file(existing)));
        Player fresh = connection(UUID.randomUUID());
        configure(fresh);
        fresh.getPlayerConnection().disconnect();
        assertEquals(2, disconnects.get());
        assertFalse(Files.exists(file(fresh)));
    }

    @Test void successfulFirstSpawnWithoutExistingProfileAllowsShutdownAndReconfigureDisconnectSaves() throws Exception {
        Player player = connection(UUID.randomUUID());
        configure(player);
        spawn(player, true);
        player.setGameMode(GameMode.CREATIVE);
        player.getInventory().setItemStack(0, ItemStack.of(Material.DIAMOND));
        profiles.saveAllOnline(List.of(player));
        assertSaved(player, Material.DIAMOND);
        configure(player); // Reconfiguration must not revoke already-restored inventory authority.
        spawn(player, false);
        player.getInventory().setItemStack(0, ItemStack.of(Material.EMERALD));
        player.getPlayerConnection().disconnect();
        assertEquals(1, disconnects.get());
        assertSaved(player, Material.EMERALD);
    }

    @Test void delayedDisconnectOfOldAdmittedEntityCannotOverwriteReplacement() throws Exception {
        UUID uuid = UUID.randomUUID();
        Player old = connection(uuid);
        String original = write(old, saved(Material.DIAMOND));
        configure(old); spawn(old, true);
        old.getPlayerConnection().disconnect();
        Player replacement = connection(uuid);
        configure(replacement); spawn(replacement, true);
        old.getInventory().setItemStack(0, ItemStack.of(Material.DIRT));
        replacement.getInventory().setItemStack(0, ItemStack.of(Material.EMERALD));
        events.call(new PlayerDisconnectEvent(old)); // Delayed duplicate callback for the retired entity.
        assertSaved(old, Material.DIAMOND);
        profiles.saveAllOnline(List.of(old, replacement));
        assertSaved(replacement, Material.EMERALD);
        replacement.getPlayerConnection().disconnect();
        assertEquals(3, disconnects.get());
        assertSaved(replacement, Material.EMERALD);
    }

    @Test void blockedDisconnectWriteOrdersSameUuidWithoutBlockingUnrelatedAdmission() throws Exception {
        Player old = connection(UUID.randomUUID());
        write(old, saved(Material.DIAMOND));
        configure(old); spawn(old, true);
        old.getInventory().setItemStack(0, ItemStack.of(Material.EMERALD));
        Player replacement = connection(old.getUuid());
        var configuration = CompletableFuture.runAsync(() -> events.call(new AsyncPlayerConfigurationEvent(replacement, true)),
                Thread::startVirtualThread);
        awaitPreviousSessionWait(old.getUuid());
        assertEquals(0, admissionLockCount(), "waiting configuration must not hold a UUID guard");
        Player unrelated = connection(UUID.randomUUID());
        configure(unrelated);

        var ioField = com.mythicmc.sandboxmc.util.AtomicWrite.class.getDeclaredField("IO");
        ioField.setAccessible(true);
        var io = (java.util.concurrent.ExecutorService) ioField.get(null);
        var entered = new java.util.concurrent.CountDownLatch(1);
        var release = new java.util.concurrent.CountDownLatch(1);
        var blocker = io.submit(() -> {
            entered.countDown();
            try { release.await(); }
            catch (InterruptedException failure) { Thread.currentThread().interrupt(); }
        });
        CompletableFuture<Void> disconnect = null, admission = null, independent = null;
        try {
            assertTrue(entered.await(5, TimeUnit.SECONDS));
            disconnect = CompletableFuture.runAsync(old.getPlayerConnection()::disconnect, Thread::startVirtualThread);
            awaitAdmissionUsers(old.getUuid(), 1);
            assertFalse(disconnect.isDone());

            admission = configuration.thenRun(() -> spawn(replacement, true));
            assertFalse(configuration.isDone(), "configuration must not read the previous on-disk profile");
            assertFalse(admission.isDone());
            assertTrue(replacement.getInventory().getItemStack(0).isAir());

            independent = CompletableFuture.runAsync(() -> {
                profiles.saveAllOnline(List.of(unrelated)); // Still unadmitted: must not enqueue any write.
                spawn(unrelated, true);
            }, Thread::startVirtualThread);
            independent.get(5, TimeUnit.SECONDS);
            assertFalse(Files.exists(file(unrelated)), "pre-admission save must remain skipped");
            assertFalse(disconnect.isDone(), "independent admission must finish while disk remains blocked");
            assertFalse(admission.isDone(), "same UUID must remain ordered until durable save completes");
        } finally {
            release.countDown();
            blocker.get(5, TimeUnit.SECONDS);
            if (disconnect != null) disconnect.get(5, TimeUnit.SECONDS);
            if (admission != null) admission.get(5, TimeUnit.SECONDS);
            if (independent != null) independent.get(5, TimeUnit.SECONDS);
        }
        assertSaved(old, Material.EMERALD);
        assertEquals(Material.EMERALD, replacement.getInventory().getItemStack(0).material());
        replacement.getInventory().setItemStack(0, ItemStack.of(Material.GOLD_INGOT));
        profiles.saveAllOnline(List.of(old, replacement));
        assertSaved(replacement, Material.GOLD_INGOT);
        assertEquals(0, admissionLockCount(), "completed operations must not retain per-UUID locks");
    }

    private void awaitAdmissionUsers(UUID uuid, int expected) throws Exception {
        var field = PlayerProfiles.class.getDeclaredField("admissionLocks"); field.setAccessible(true);
        var locks = (Map<?, ?>) field.get(profiles);
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (System.nanoTime() < deadline) {
            synchronized (locks) {
                Object entry = locks.get(uuid);
                if (entry != null) {
                    var users = entry.getClass().getDeclaredField("users"); users.setAccessible(true);
                    if (users.getInt(entry) == expected) return;
                }
            }
            java.util.concurrent.locks.LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(1));
        }
        fail("Timed out waiting for " + expected + " operations on the exact UUID guard");
    }
    private void awaitPreviousSessionWait(UUID uuid) throws Exception {
        var field = PlayerProfiles.class.getDeclaredField("admitted"); field.setAccessible(true);
        var admitted = (Map<?, ?>) field.get(profiles);
        Object state = admitted.get(uuid);
        assertNotNull(state);
        var completed = state.getClass().getDeclaredField("finalSave"); completed.setAccessible(true);
        var future = (CompletableFuture<?>) completed.get(state);
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (future.getNumberOfDependents() == 0 && System.nanoTime() < deadline)
            java.util.concurrent.locks.LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(1));
        assertTrue(future.getNumberOfDependents() > 0, "new configuration must await old final-save completion");
    }
    private int pendingProfileCount() throws Exception {
        var field = PlayerProfiles.class.getDeclaredField("pending"); field.setAccessible(true);
        Object queue = field.get(profiles);
        var map = ProfileLoadQueue.class.getDeclaredField("pending"); map.setAccessible(true);
        int count;
        synchronized (queue) { count = ((Map<?, ?>) map.get(queue)).size(); }
        var preparedField = PlayerProfiles.class.getDeclaredField("preparedAdmissions"); preparedField.setAccessible(true);
        var prepared = (Map<?, ?>) preparedField.get(profiles);
        synchronized (prepared) {
            for (Object peers : prepared.values()) count += ((Map<?, ?>) peers).size();
        }
        return count;
    }
    private int admissionLockCount() throws Exception {
        var field = PlayerProfiles.class.getDeclaredField("admissionLocks"); field.setAccessible(true);
        var locks = (Map<?, ?>) field.get(profiles);
        synchronized (locks) { return locks.size(); }
    }

    @Test void firstSpawnWithoutCompletedPreparationCannotAdmitAnEmptyFallback() throws Exception {
        Player player = connection(UUID.randomUUID());
        player.getInventory().setItemStack(0, ItemStack.of(Material.APPLE));
        spawn(player, true);
        assertFalse(player.isOnline());
        assertEquals(Material.APPLE, player.getInventory().getItemStack(0).material());
        profiles.saveAllOnline(List.of(player));
        assertFalse(Files.exists(file(player)));
        assertEquals(0, pendingProfileCount());
    }

    @Test void competingPreparedEntityIsRejectedBeforeClearingItsInventory() throws Exception {
        UUID uuid = UUID.randomUUID();
        Player first = connection(uuid);
        Player second = connection(uuid);
        write(first, saved(Material.DIAMOND));
        configure(first); configure(second);
        spawn(first, true);
        second.getInventory().setItemStack(0, ItemStack.of(Material.APPLE));
        spawn(second, true);
        assertFalse(second.isOnline());
        assertEquals(Material.APPLE, second.getInventory().getItemStack(0).material());
        assertEquals(Material.DIAMOND, first.getInventory().getItemStack(0).material());
        assertEquals(0, pendingProfileCount());
    }

    @Test void preparedPeerCannotRestoreStaleDataAfterAnotherSessionAlreadySavedAndLeft() throws Exception {
        UUID uuid = UUID.randomUUID();
        Player first = connection(uuid);
        Player late = connection(uuid);
        write(first, saved(Material.DIAMOND));
        configure(first); configure(late);
        spawn(first, true);
        first.getInventory().setItemStack(0, ItemStack.of(Material.EMERALD));
        first.getPlayerConnection().disconnect();
        assertSaved(first, Material.EMERALD);
        late.getInventory().setItemStack(0, ItemStack.of(Material.APPLE));
        spawn(late, true);
        assertFalse(late.isOnline());
        assertEquals(Material.APPLE, late.getInventory().getItemStack(0).material());
        assertSaved(late, Material.EMERALD);
        assertEquals(0, pendingProfileCount());
        Player fresh = connection(uuid);
        configure(fresh); spawn(fresh, true);
        assertEquals(Material.EMERALD, fresh.getInventory().getItemStack(0).material());
    }

    @Test void sameEntityReconfigurationDoesNotStageAnotherProfile() throws Exception {
        Player player = connection(UUID.randomUUID());
        write(player, saved(Material.DIAMOND));
        configure(player); spawn(player, true);
        player.getInventory().setItemStack(0, ItemStack.of(Material.EMERALD));
        configure(player);
        assertEquals(0, pendingProfileCount());
        assertEquals(Material.EMERALD, player.getInventory().getItemStack(0).material());
    }

    @Test void oldSessionThatNeverEndsTimesOutNewConfigurationWithoutChangingEitherProfile() throws Exception {
        MinecraftServer.getGlobalEventHandler().removeChild(events);
        events = new GlobalEventHandler();
        profiles = new PlayerProfiles(directory, java.time.Duration.ofMillis(100));
        profiles.register(events);
        MinecraftServer.getGlobalEventHandler().addChild(events);
        Player old = connection(UUID.randomUUID());
        String original = write(old, saved(Material.DIAMOND));
        configure(old); spawn(old, true);
        old.getInventory().setItemStack(0, ItemStack.of(Material.EMERALD));
        Player replacement = connection(old.getUuid());
        configure(replacement);
        assertFalse(replacement.isOnline());
        assertTrue(old.isOnline());
        assertEquals(Material.EMERALD, old.getInventory().getItemStack(0).material());
        assertEquals(original, Files.readString(file(old)));
        assertEquals(0, pendingProfileCount());
        assertEquals(0, admissionLockCount());
    }

    @Test void timedOutReplacementDisconnectDoesNotWaitBehindOldDurableWrite() throws Exception {
        MinecraftServer.getGlobalEventHandler().removeChild(events);
        events = new GlobalEventHandler();
        profiles = new PlayerProfiles(directory, java.time.Duration.ofMillis(100));
        profiles.register(events);
        MinecraftServer.getGlobalEventHandler().addChild(events);
        Player old = connection(UUID.randomUUID());
        write(old, saved(Material.DIAMOND)); configure(old); spawn(old, true);
        Player replacement = connection(old.getUuid());
        var ioField = com.mythicmc.sandboxmc.util.AtomicWrite.class.getDeclaredField("IO");
        ioField.setAccessible(true);
        var io = (java.util.concurrent.ExecutorService) ioField.get(null);
        var entered = new java.util.concurrent.CountDownLatch(1);
        var release = new java.util.concurrent.CountDownLatch(1);
        var blocker = io.submit(() -> {
            entered.countDown();
            try { release.await(); }
            catch (InterruptedException failure) { Thread.currentThread().interrupt(); }
        });
        CompletableFuture<Void> disconnect = null;
        try {
            assertTrue(entered.await(5, TimeUnit.SECONDS));
            disconnect = CompletableFuture.runAsync(old.getPlayerConnection()::disconnect, Thread::startVirtualThread);
            awaitAdmissionUsers(old.getUuid(), 1);
            configure(replacement);
            assertFalse(replacement.isOnline());
            assertFalse(disconnect.isDone(), "replacement timeout must return while the old write remains blocked");
            assertEquals(0, pendingProfileCount());
        } finally {
            release.countDown(); blocker.get(5, TimeUnit.SECONDS);
            if (disconnect != null) disconnect.get(5, TimeUnit.SECONDS);
        }
        assertEquals(0, admissionLockCount());
    }

    @Test void failedFinalSaveRejectsWaitingAndLaterConfigurationsWithoutStaleRestore() throws Exception {
        Player old = connection(UUID.randomUUID());
        write(old, saved(Material.DIAMOND));
        configure(old); spawn(old, true);
        old.getInventory().setItemStack(0, ItemStack.of(Material.EMERALD));
        Player waiting = connection(old.getUuid());
        var configuration = CompletableFuture.runAsync(() -> events.call(new AsyncPlayerConfigurationEvent(waiting, true)),
                Thread::startVirtualThread);
        awaitPreviousSessionWait(old.getUuid());
        Files.delete(file(old));
        Files.createDirectory(file(old)); // A durable file cannot replace this nonempty directory.
        Files.writeString(file(old).resolve("retain"), "original recovery material");
        old.getPlayerConnection().disconnect();
        configuration.get(5, TimeUnit.SECONDS);
        assertFalse(waiting.isOnline());
        Player later = connection(old.getUuid());
        configure(later);
        assertFalse(later.isOnline());
        assertTrue(later.getInventory().getItemStack(0).isAir());
        assertEquals("original recovery material", Files.readString(file(old).resolve("retain")));
        assertEquals(0, pendingProfileCount());
        assertEquals(0, admissionLockCount());
    }

    @Test void disconnectedWaitingConfigurationLeavesNoPendingProfile() throws Exception {
        Player old = connection(UUID.randomUUID());
        write(old, saved(Material.DIAMOND)); configure(old); spawn(old, true);
        Player waiting = connection(old.getUuid());
        var configuration = CompletableFuture.runAsync(() -> events.call(new AsyncPlayerConfigurationEvent(waiting, true)),
                Thread::startVirtualThread);
        awaitPreviousSessionWait(old.getUuid());
        waiting.getPlayerConnection().disconnect();
        configuration.get(2, TimeUnit.SECONDS);
        assertEquals(0, pendingProfileCount());
        assertTrue(old.isOnline());
    }

    private Player connection(UUID uuid) throws Exception {
        PlayerConnection connection = new PlayerConnection() {
            @Override public void sendPacket(SendablePacket packet) { }
            @Override public SocketAddress getRemoteAddress() { return new InetSocketAddress(0); }
        };
        connection.setServerState(ConnectionState.CONFIGURATION);
        connection.setClientState(ConnectionState.CONFIGURATION);
        Player player = CompletableFuture.supplyAsync(() -> MinecraftServer.getConnectionManager()
                .createPlayer(connection, new GameProfile(uuid, "ProfileTest")), Thread::startVirtualThread)
                .get(5, TimeUnit.SECONDS);
        connections.add(player);
        return player;
    }
    private void configure(Player player) throws Exception {
        CompletableFuture.runAsync(() -> events.call(new AsyncPlayerConfigurationEvent(player, true)),
                Thread::startVirtualThread).get(5, TimeUnit.SECONDS);
    }
    private void spawn(Player player, boolean first) { events.call(new PlayerSpawnEvent(player, world, first)); }
    private Path file(Player player) { return directory.resolve(player.getUuid() + ".json"); }
    private String write(Player player, String item) throws Exception {
        String text = new Gson().toJson(Map.of("gameMode", "CREATIVE", "items", Map.of("0", item)));
        Files.writeString(file(player), text); return text;
    }
    private static String saved(Material material) throws Exception {
        return TagStringIO.tagStringIO().asString(ItemStack.of(material).toItemNBT());
    }
    private void assertSaved(Player player, Material material) throws Exception {
        var root = JsonParser.parseString(Files.readString(file(player))).getAsJsonObject();
        assertEquals("CREATIVE", root.get("gameMode").getAsString());
        assertEquals(material, ItemStack.fromItemNBT(TagStringIO.tagStringIO().asCompound(
                root.getAsJsonObject("items").get("0").getAsString())).material());
    }
}
