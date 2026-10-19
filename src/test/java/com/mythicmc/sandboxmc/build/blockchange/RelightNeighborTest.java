package com.mythicmc.sandboxmc.build.blockchange;

import net.minestom.server.MinecraftServer;
import net.minestom.server.instance.Chunk;
import net.minestom.server.instance.InstanceContainer;
import net.minestom.server.instance.LightingChunk;
import net.minestom.server.instance.block.Block;
import net.minestom.server.world.DimensionType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link LightingChunk#relight} must return the affected NEIGHBOUR chunks too: a large edit dirties light in bordering
 * chunks with no block change, and resending only the changed chunks left them dark until reconnect.
 */
class RelightNeighborTest {

    @BeforeAll
    static void init() {
        try {
            MinecraftServer.init();
        } catch (IllegalStateException ignored) {
        }
    }

    @Test
    void relightReturnsAffectedNeighbours() throws Exception {
        InstanceContainer instance = new InstanceContainer(UUID.randomUUID(), DimensionType.OVERWORLD,
                (net.minestom.server.instance.ChunkLoader) null);
        instance.setChunkSupplier(LightingChunk::new);
        for (int cx = -1; cx <= 1; cx++) {
            for (int cz = -1; cz <= 1; cz++) {
                instance.loadChunk(cx, cz).get(30, TimeUnit.SECONDS);
            }
        }

        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                instance.setBlock(x, 40, z, Block.STONE);
            }
        }

        Chunk center = instance.getChunk(0, 0);
        List<Chunk> relit = LightingChunk.relight(instance, List.of(center));

        assertTrue(relit.contains(center), "the edited chunk is relit");
        assertTrue(relit.stream().anyMatch(c -> c.getChunkX() == 1 && c.getChunkZ() == 0),
                "an adjacent chunk that had no block change is also relit (and so gets resent)");
        assertTrue(relit.size() > 1, "relight expands past the single edited chunk to its border");
    }
}
