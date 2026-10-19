package com.mythicmc.sandboxmc.house;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Deleting a sandbox hides it everywhere and destroys nothing. The owner picker, public browser and staff queue all
 * find sandboxes by walking numbered slot directories, so "gone" rests on the archive not being named 1..5.
 * Runs against an unloaded sandbox (files only); the loaded path adds a save and unload before the same move.
 */
class SandboxDeleteTest {

    private static Path plot(Path root, UUID owner, int slot, String name) throws IOException {
        Path dir = root.resolve(owner.toString()).resolve(Integer.toString(slot));
        Files.createDirectories(dir);
        HouseSettings settings = HouseSettings.load(dir, slot);
        settings.setName(name);
        settings.setPublish(PublishState.PUBLISHED);
        settings.save();
        Files.writeString(dir.resolve("world.polar"), "not really a world, but it is theirs");
        return dir;
    }

    private static boolean deleteAndWait(HouseManager houses, UUID owner, int slot) {
        AtomicReference<Boolean> result = new AtomicReference<>();
        // The unloaded path completes inline; the callback is only asynchronous when there is a world.
        houses.delete(owner, slot, result::set);
        return Boolean.TRUE.equals(result.get());
    }

    @Test
    void aDeletedSandboxLeavesEverySlotScanButKeepsItsFiles(@TempDir Path root) throws IOException {
        UUID owner = UUID.randomUUID();
        Path deleted = plot(root, owner, 1, "The one they regret");
        plot(root, owner, 2, "The keeper");
        HouseManager houses = new HouseManager(root);

        assertEquals(2, houses.listHouses(owner).size(), "both slots should list before the delete");

        assertTrue(deleteAndWait(houses, owner, 1), "deleting an existing slot should report success");

        List<HouseSummary> left = houses.listHouses(owner);
        assertEquals(1, left.size(), "the deleted slot must leave the owner's picker");
        assertEquals(2, left.getFirst().slot(), "and it must be the other one that survived");
        assertTrue(houses.pendingReview().isEmpty(), "a deleted sandbox is not waiting on review");
        assertTrue(houses.browseAll().stream().noneMatch(listing -> listing.slot() == 1),
                "a deleted sandbox must leave the public browser even though it was published");
        assertFalse(Files.exists(deleted), "the slot directory should have moved, not stayed");

        Path archive = root.resolve(owner.toString()).resolve("deleted");
        try (var entries = Files.list(archive)) {
            List<Path> archived = entries.toList();
            assertEquals(1, archived.size(), "exactly one archived sandbox");
            assertTrue(archived.getFirst().getFileName().toString().startsWith("1-"),
                    "the archive is named after the slot it came from, then when it went");
            assertEquals("not really a world, but it is theirs",
                    Files.readString(archived.getFirst().resolve("world.polar")),
                    "the world file must survive the delete intact");
        }

        assertFalse(deleteAndWait(houses, owner, 1), "a second delete of the same slot should fail");

        plot(root, owner, 1, "Second attempt");
        assertEquals(2, houses.listHouses(owner).size(), "the freed slot should be usable again");
    }

    @Test
    void thePurgeCollectsArchivesPastTheKeepWindowAndLeavesTheRest(@TempDir Path root) throws IOException {
        UUID owner = UUID.randomUUID();
        HouseManager houses = new HouseManager(root);
        plot(root, owner, 1, "Old");
        plot(root, owner, 2, "Recent");
        assertTrue(deleteAndWait(houses, owner, 1));
        assertTrue(deleteAndWait(houses, owner, 2));

        // Age the first archive past the keep window by renaming it: the name carries the timestamp,
        // deliberately, so that a backup restore rewriting file times cannot purge somebody early.
        Path archive = root.resolve(owner.toString()).resolve("deleted");
        Path stale;
        try (var entries = Files.list(archive)) {
            stale = entries.filter(p -> p.getFileName().toString().startsWith("1-")).findFirst().orElseThrow();
        }
        long longAgo = System.currentTimeMillis() - java.time.Duration.ofDays(400).toMillis();
        Path aged = archive.resolve("1-" + longAgo);
        Files.move(stale, aged);

        houses.purgeDeleted();

        assertFalse(Files.exists(aged), "an archive past its keep window should be gone for good");
        try (var entries = Files.list(archive)) {
            assertEquals(1, entries.count(), "the recent archive must survive the same sweep");
        }
    }
}
