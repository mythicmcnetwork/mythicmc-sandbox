package com.mythicmc.sandboxmc.house;

import com.mythicmc.sandboxmc.engine.function.FunctionStore;
import com.mythicmc.sandboxmc.engine.stat.StatStore;
import com.mythicmc.sandboxmc.engine.stat.StatServiceImpl;
import com.mythicmc.sandboxmc.npc.dialogue.DialogueStore;
import com.mythicmc.sandboxmc.util.HouseDataArchive;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.jupiter.api.Assertions.*;

class HouseDataDeletionTest {
    private static House handle(HouseManager manager, UUID owner, int slot) throws Exception {
        var constructor = House.class.getDeclaredConstructors()[0]; constructor.setAccessible(true);
        Object[] args = new Object[constructor.getParameterCount()]; args[0] = owner; args[1] = slot;
        House house = (House) constructor.newInstance(args);
        manager.trackDataLifetime(house);
        return house;
    }
    private static boolean delete(HouseManager manager, UUID owner) {
        AtomicReference<Boolean> result = new AtomicReference<>(); manager.delete(owner, 1, result::set);
        return Boolean.TRUE.equals(result.get());
    }
    @Test void deletionArchivesLatestDataAndSlotReuseStartsEmpty(@TempDir Path root) throws Exception {
        UUID owner = UUID.randomUUID(); String key = owner + "-1";
        Path worldRoot = root.resolve("worlds"); Path world = worldRoot.resolve(owner.toString()).resolve("1");
        Files.createDirectories(world); Files.writeString(world.resolve("world.polar"), "blocks");
        HouseManager manager = new HouseManager(worldRoot);
        House old = handle(manager, owner, 1); House retainedBeforeEviction = handle(manager, owner, 1);
        House other = handle(manager, owner, 2);
        DialogueStore dialogues = new DialogueStore(root.resolve("dialogues"));
        FunctionStore functions = new FunctionStore(root.resolve("functions"));
        StatStore stats = new StatStore(root.resolve("stats"));
        StatServiceImpl service = new StatServiceImpl(stats, manager);
        manager.registerDataStore(dialogues.archiveStore());
        manager.registerDataStore(functions.archiveStore(), functions::forgetSeeds);
        manager.registerDataStore(stats);
        dialogues.create(old, "old_dialogue"); dialogues.create(other, "keep_me");
        functions.seedDefault(old, "on_join", ArrayList::new);
        service.setGlobal(old, "coins", 42); // deliberately unsaved until deletion
        service.setGlobal(other, "coins", 7);
        assertTrue(delete(manager, owner));
        assertFalse(old.dataActive()); assertFalse(retainedBeforeEviction.dataActive()); assertTrue(other.dataActive());
        Path archived;
        try (var entries = Files.list(worldRoot.resolve(owner.toString()).resolve("deleted"))) { archived = entries.findFirst().orElseThrow(); }
        assertEquals("blocks", Files.readString(archived.resolve("world.polar")));
        assertTrue(Files.readString(archived.resolve("engine-data/dialogues.json")).contains("old_dialogue"));
        assertTrue(Files.readString(archived.resolve("engine-data/functions.json")).contains("on_join"));
        assertTrue(Files.readString(archived.resolve("engine-data/stats.json")).contains("42"));
        assertFalse(Files.exists(root.resolve("dialogues").resolve(key + ".json")));
        House fresh = handle(manager, owner, 1);
        assertNull(dialogues.get(fresh, "old_dialogue")); assertEquals(0, service.getGlobal(fresh, "coins", 0));
        // Retained editor handles cannot repopulate replacement caches or poison default seeding.
        dialogues.create(old, "resurrected"); service.setGlobal(retainedBeforeEviction, "coins", 999);
        functions.seedDefault(old, "on_join", ArrayList::new);
        functions.seedDefault(fresh, "on_join", ArrayList::new);
        assertTrue(functions.exists(fresh, "on_join"));
        dialogues.saveAll(); functions.saveAll(); stats.saveAll();
        assertNull(dialogues.get(fresh, "resurrected")); assertEquals(0, service.getGlobal(fresh, "coins", 0));
        assertNotNull(dialogues.get(other, "keep_me")); assertEquals(7, service.getGlobal(other, "coins", 0));
        assertNull(new DialogueStore(root.resolve("dialogues")).get(fresh, "old_dialogue"));
        assertNull(new DialogueStore(root.resolve("dialogues")).get(fresh, "resurrected"));
        assertEquals(0, new StatStore(root.resolve("stats")).getGlobal(key, "coins", 0));
    }
    @Test void queuedStatWriteCannotRecreateDataAfterArchive(@TempDir Path root) throws Exception {
        UUID owner = UUID.randomUUID(); Path worldRoot = root.resolve("worlds");
        Files.createDirectories(worldRoot.resolve(owner.toString()).resolve("1"));
        HouseManager manager = new HouseManager(worldRoot); House old = handle(manager, owner, 1);
        StatStore stats = new StatStore(root.resolve("stats")); StatServiceImpl service = new StatServiceImpl(stats, manager);
        manager.registerDataStore(stats);
        Thread writer;
        synchronized (stats) {
            writer = Thread.ofVirtual().start(() -> service.setGlobal(old, "coins", 999));
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
            while (writer.getState() != Thread.State.BLOCKED && System.nanoTime() < deadline) Thread.sleep(1);
            assertEquals(Thread.State.BLOCKED, writer.getState());
            assertTrue(delete(manager, owner));
        }
        writer.join(5000); assertFalse(writer.isAlive());
        assertEquals(0, service.getGlobal(handle(manager, owner, 1), "coins", 0));
    }
    @Test void diskOnlyDataMovesWithoutLoadingItsCache(@TempDir Path root) throws Exception {
        UUID owner = UUID.randomUUID(); String key = owner + "-1";
        Path worldRoot = root.resolve("worlds"); Files.createDirectories(worldRoot.resolve(owner.toString()).resolve("1"));
        HouseManager manager = new HouseManager(worldRoot);
        DialogueStore dialogues = new DialogueStore(root.resolve("dialogues"));
        Files.writeString(root.resolve("dialogues").resolve(key + ".json"), "{\"old\":{\"id\":\"old\"}}");
        manager.registerDataStore(dialogues.archiveStore());
        assertTrue(delete(manager, owner));
        assertNull(dialogues.get(handle(manager, owner, 1), "old"));
        assertFalse(Files.exists(root.resolve("dialogues").resolve(key + ".json")));
    }
    @Test void partialMoveFailureRollsBackWorldFilesAndCaches(@TempDir Path root) throws Exception {
        UUID owner = UUID.randomUUID(); Path worldRoot = root.resolve("worlds");
        Path world = worldRoot.resolve(owner.toString()).resolve("1");
        // Force the second sidecar move to fail after both the world and first sidecar have moved.
        Files.createDirectories(world.resolve("engine-data/stats.json"));
        Files.writeString(world.resolve("engine-data/stats.json/blocker"), "preserve");
        HouseManager manager = new HouseManager(worldRoot); House old = handle(manager, owner, 1);
        DialogueStore dialogues = new DialogueStore(root.resolve("dialogues"));
        StatStore stats = new StatStore(root.resolve("stats"));
        manager.registerDataStore(dialogues.archiveStore()); manager.registerDataStore(stats);
        dialogues.create(old, "keep"); stats.setGlobal(owner + "-1", "coins", 42);
        assertFalse(delete(manager, owner));
        assertTrue(Files.isDirectory(world)); assertTrue(old.dataActive()); assertNotNull(dialogues.get(old, "keep"));
        assertNotNull(new DialogueStore(root.resolve("dialogues")).get(old, "keep"));
        assertEquals(42, new StatStore(root.resolve("stats")).getGlobal(owner + "-1", "coins", 0));
        Files.delete(world.resolve("engine-data/stats.json/blocker")); Files.delete(world.resolve("engine-data/stats.json"));
        assertTrue(delete(manager, owner), "rollback releases the slot so deletion can be retried");
    }
    @Test void flushFailureLeavesEverythingLiveAndCanBeRetried(@TempDir Path root) throws Exception {
        UUID owner = UUID.randomUUID(); Path world = root.resolve(owner.toString()).resolve("1"); Files.createDirectories(world);
        HouseManager manager = new HouseManager(root); House old = handle(manager, owner, 1);
        AtomicBoolean fail = new AtomicBoolean(true);
        manager.registerDataStore(new HouseDataArchive.Store() {
            public Path file(String key) { return root.resolve("missing").resolve(key); }
            public void flushForArchive(String key) throws IOException { if (fail.get()) throw new IOException("disk full"); }
            public void forget(String key) { }
        });
        assertFalse(delete(manager, owner)); assertTrue(Files.exists(world)); assertTrue(old.dataActive());
        fail.set(false); assertTrue(delete(manager, owner)); assertFalse(old.dataActive());
    }
    @Test void deletionBlocksConcurrentReloadAndDuplicateDelete(@TempDir Path root) throws Exception {
        UUID owner = UUID.randomUUID(); Files.createDirectories(root.resolve(owner.toString()).resolve("1"));
        HouseManager manager = new HouseManager(root);
        CountDownLatch entered = new CountDownLatch(1); CountDownLatch release = new CountDownLatch(1);
        manager.registerDataStore(new HouseDataArchive.Store() {
            public Path file(String key) { return root.resolve("missing").resolve(key); }
            public void flushForArchive(String key) throws IOException {
                entered.countDown();
                try { if (!release.await(5, TimeUnit.SECONDS)) throw new IOException("test timed out"); }
                catch (InterruptedException e) { Thread.currentThread().interrupt(); throw new IOException(e); }
            }
            public void forget(String key) { }
        });
        AtomicReference<Boolean> success = new AtomicReference<>();
        Thread worker = Thread.ofVirtual().start(() -> success.set(delete(manager, owner)));
        try {
            assertTrue(entered.await(5, TimeUnit.SECONDS));
            assertThrows(IllegalStateException.class, () -> manager.getOrCreate(owner, 1));
            assertFalse(delete(manager, owner));
        } finally { release.countDown(); worker.join(5000); }
        assertFalse(worker.isAlive()); assertEquals(Boolean.TRUE, success.get());
    }
}
