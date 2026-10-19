package com.mythicmc.sandboxmc.engine.function;

import com.mythicmc.sandboxmc.engine.ActionInstance;
import com.mythicmc.sandboxmc.house.HouseManager;
import net.minestom.server.MinecraftServer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

class FunctionPreloadTest {
    @TempDir Path root;

    @Test void coldAdmissionCachesExistingDocumentWithoutRewritingOrSeedingIt() throws Exception {
        try { MinecraftServer.init(); } catch (IllegalStateException alreadyInitialized) { }
        UUID owner = UUID.randomUUID();
        Path functions = Files.createDirectory(root.resolve("functions"));
        Path file = functions.resolve(owner + "-1.json");
        String original = "{\"on_join\":[],\"custom\":[{\"typeId\":\"message\",\"params\":{\"message\":\"kept\"}}]}";
        Files.writeString(file, original);
        var store = new FunctionStore(functions);
        var houses = new HouseManager(root.resolve("houses"));
        var offTick = new AtomicBoolean();
        houses.onHouseLoaded(house -> {
            offTick.set(Thread.currentThread().isVirtual());
            store.preload(house);
        });
        var house = CompletableFuture.supplyAsync(() -> houses.getOrCreate(owner, 1), Thread::startVirtualThread).join();
        try {
            assertTrue(offTick.get());
            assertEquals(original, Files.readString(file), "admission must not rewrite saved functions");
            Files.delete(file); // Subsequent first-render reads must use the document already admitted.
            assertEquals(List.of("on_join", "custom"), List.copyOf(store.names(house)));
            assertEquals("kept", store.get(house, "custom").getFirst().params.get("message").getAsString());
            store.seedDefault(house, "on_join", () -> { throw new AssertionError("Intentional empty function was replaced"); });
            assertTrue(store.get(house, "on_join").isEmpty());
            store.seedDefault(house, "new_default", () -> List.of(new ActionInstance("message", null)));
            assertEquals(1, store.get(house, "new_default").size());
            assertFalse(Files.exists(file), "preloading and in-memory seeding never flush implicitly");

            var absent = new FunctionStore(root.resolve("absent"));
            absent.preload(house);
            assertTrue(absent.names(house).isEmpty());
            assertFalse(Files.exists(root.resolve("absent").resolve(owner + "-1.json")));
        } finally {
            MinecraftServer.getInstanceManager().unregisterInstance(house.instance());
        }
    }
}
