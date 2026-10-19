package com.mythicmc.sandboxmc.house.storage;

import module java.base;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class HouseChunkStreamingTest {
    @Test void initialPreparationLoadsOnlyDestinationThreeByThreeWithoutPlayers() {
        try { net.minestom.server.MinecraftServer.init(); } catch (IllegalStateException already) { }
        var instance = net.minestom.server.MinecraftServer.getInstanceManager().createInstanceContainer();
        try {
            var destination = new net.minestom.server.coordinate.Pos(-65,40,113);
            HouseChunkStreaming.prepareInitial(instance,destination).join();
            assertEquals(9, instance.getChunks().size());
            for (long coordinate : HouseChunkStreaming.neighborhood(destination.chunkX(), destination.chunkZ(),1))
                assertNotNull(instance.getChunk(IndexedWorldFile.x(coordinate),IndexedWorldFile.z(coordinate)));
            assertTrue(instance.getPlayers().isEmpty());
        } finally { net.minestom.server.MinecraftServer.getInstanceManager().unregisterInstance(instance); }
    }
    @Test void neighborhoodIsBoundedUniqueAndNearestFirst() {
        var keys = HouseChunkStreaming.neighborhood(-5, 7, 10);
        assertEquals(441, keys.size()); assertEquals(441, new HashSet<>(keys).size());
        assertEquals(IndexedWorldFile.key(-5, 7), keys.getFirst());
        int last = -1;
        for (long key : keys) {
            int distance = Math.max(Math.abs(IndexedWorldFile.x(key) + 5), Math.abs(IndexedWorldFile.z(key) - 7));
            assertTrue(distance >= last); last = distance;
        }
        assertThrows(IllegalArgumentException.class, () -> HouseChunkStreaming.neighborhood(0, 0, 11));
    }
}
