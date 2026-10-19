package com.mythicmc.sandboxmc.worldgen;

import com.mythicmc.sandboxmc.worldgen.gen.GeneratorStore;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Deleting a world parks its manifest and player edits in the archive; only the purge removes them. */
class WorldStoreArchiveTest {

    @Test
    void deleteMovesFilesToTheArchiveAndThePurgeHonoursTheKeepWindow(@TempDir Path dir) throws Exception {
        Path worlds = dir.resolve("worlds");
        WorldStore store = new WorldStore(worlds, null, new GeneratorStore(dir.resolve("generators")));
        Files.writeString(worlds.resolve("abc123.jworld"), "{}");
        Files.writeString(worlds.resolve("abc123.diffs.json"), "[]");
        long deletedAt = 1_000_000_000_000L;

        store.archive("abc123", deletedAt);

        Path parked = worlds.resolve("deleted").resolve("abc123-" + deletedAt);
        assertFalse(Files.exists(worlds.resolve("abc123.jworld")));
        assertFalse(Files.exists(worlds.resolve("abc123.diffs.json")));
        assertEquals("[]", Files.readString(parked.resolve("abc123.diffs.json")));
        assertTrue(Files.exists(parked.resolve("abc123.jworld")));

        store.purgeDeleted(deletedAt + Duration.ofDays(29).toMillis());
        assertTrue(Files.exists(parked), "kept inside the keep window");

        store.purgeDeleted(deletedAt + Duration.ofDays(31).toMillis());
        assertFalse(Files.exists(parked), "purged once the keep window has passed");
    }
}
