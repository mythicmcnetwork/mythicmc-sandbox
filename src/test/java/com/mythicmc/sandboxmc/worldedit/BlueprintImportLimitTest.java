package com.mythicmc.sandboxmc.worldedit;

import net.minestom.server.instance.block.Block;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BlueprintImportLimitTest {

    @Test
    void attemptsAreLimitedPerMinute() throws Exception {
        BlueprintStore store = new BlueprintStore(Files.createDirectories(Path.of("target/test-work/blueprint-limits", UUID.randomUUID().toString())));
        UUID bob = UUID.randomUUID();
        long t = 1_000_000L;
        for (int i = 0; i < BlueprintStore.IMPORTS_PER_MINUTE; i++) {
            assertFalse(store.importRateLimited(bob, t + i));
        }
        assertTrue(store.importRateLimited(bob, t + 10));
        assertFalse(store.importRateLimited(UUID.randomUUID(), t + 10), "another player has their own window");
        assertFalse(store.importRateLimited(bob, t + 60_000L), "a new minute starts fresh");
    }

    @Test
    void ownBlueprintsDoNotCountAsImports() throws Exception {
        BlueprintStore store = new BlueprintStore(Files.createDirectories(Path.of("target/test-work/blueprint-limits", UUID.randomUUID().toString())));
        UUID alice = UUID.randomUUID();
        assertNotNull(store.save(alice, "Alice", "Tower", Clipboard.of(1, 1, 1, 0, 0, 0, new Block[]{Block.STONE})));
        assertFalse(store.atImportMax(alice));
    }
}
