package com.mythicmc.sandboxmc.stars;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.OptionalInt;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StarStoreTest {

    private static Path file() throws Exception {
        return Files.createDirectories(Path.of("target/test-work/star-store", UUID.randomUUID().toString()))
                .resolve("stars.json");
    }

    @Test
    void weeklyGrantPaysOncePerWeek() throws Exception {
        StarStore store = new StarStore(file());
        UUID alice = UUID.randomUUID();
        assertEquals(OptionalInt.of(5), store.grantWeek(alice, "2026-W41", 5));
        assertTrue(store.grantWeek(alice, "2026-W41", 5).isEmpty());
        assertEquals(OptionalInt.of(10), store.grantWeek(alice, "2026-W42", 5));
    }

    @Test
    void visitorPaysAnOwnerOnceEvenAcrossReloads() throws Exception {
        Path file = file();
        UUID owner = UUID.randomUUID();
        UUID visitor = UUID.randomUUID();
        StarStore store = new StarStore(file);
        assertEquals(OptionalInt.of(1), store.rewardVisit(owner, visitor, 1));
        assertTrue(store.rewardVisit(owner, visitor, 1).isEmpty(), "a recreated sandbox does not pay again");
        assertEquals(OptionalInt.of(2), store.rewardVisit(owner, UUID.randomUUID(), 1));
        store.awaitWrites(); // the write happens off the calling thread
        StarStore reloaded = new StarStore(file);
        assertTrue(reloaded.rewardVisit(owner, visitor, 1).isEmpty());
        assertEquals(2, reloaded.balance(owner));
    }
}
