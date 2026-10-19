package com.mythicmc.sandboxmc.house;

import net.minestom.server.MinecraftServer;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class HouseSaveBarrierTest {
    @BeforeAll static void init() { try { MinecraftServer.init(); } catch (IllegalStateException alreadyInitialized) { } }
    @Test void failedSidecarBlocksSaveBarrierAndRetryRecovers(@TempDir Path dir) throws Exception {
        House house = House.create(UUID.randomUUID(), 1, dir);
        try {
            // A directory at the target filename reliably rejects writes even under a privileged test user.
            Files.createDirectory(dir.resolve("settings.json"));
            Files.writeString(dir.resolve("settings.json/keep"), "preserve");
            assertThrows(java.util.concurrent.CompletionException.class, () -> house.autosave().join());
            assertThrows(java.util.concurrent.CompletionException.class, house::save);
            assertEquals("preserve", Files.readString(dir.resolve("settings.json/keep")));
            Files.delete(dir.resolve("settings.json/keep")); Files.delete(dir.resolve("settings.json"));
            assertDoesNotThrow(house::save);
            assertTrue(Files.isRegularFile(dir.resolve("settings.json")));
        } finally { MinecraftServer.getInstanceManager().unregisterInstance(house.instance()); }
    }
}
