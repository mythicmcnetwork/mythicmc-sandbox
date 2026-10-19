package com.mythicmc.sandboxmc.build.blockvolume;

import com.mythicmc.sandboxmc.build.support.io.MinecraftInputStream;
import com.mythicmc.sandboxmc.build.support.io.MinecraftOutputStream;
import net.minestom.server.MinecraftServer;
import net.minestom.server.instance.block.Block;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class BlockVolumeRoundTripTest {
    @BeforeAll
    static void init() {
        try {
            MinecraftServer.init();
        } catch (IllegalStateException ignored) {
        }
    }

    @Test
    void roundTripsStatefulBlocks() throws Exception {
        Block stairs = Block.OAK_STAIRS.withProperties(Map.of("facing", "east"));
        BlockVolume original = new BlockVolumeBuilder()
                .set(10, 64, 10, Block.STONE)
                .set(11, 64, 10, stairs)
                .set(10, 65, 10, Block.GLASS)
                .set(11, 65, 10, Block.OAK_PLANKS)
                .build();

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        BlockVolumeCodec.INSTANCE.encode(original, new MinecraftOutputStream(bytes));
        BlockVolume decoded = BlockVolumeCodec.INSTANCE.decode(new MinecraftInputStream(bytes.toByteArray()));

        assertEquals(original.count(), decoded.count());
        assertBlock(original.getBlock(10, 64, 10), decoded.getBlock(10, 64, 10));
        assertBlock(original.getBlock(11, 64, 10), decoded.getBlock(11, 64, 10));
        assertBlock(original.getBlock(10, 65, 10), decoded.getBlock(10, 65, 10));
        assertBlock(original.getBlock(11, 65, 10), decoded.getBlock(11, 65, 10));
        assertEquals("east", decoded.getBlock(11, 64, 10).getProperty("facing"));
    }

    private static void assertBlock(Block expected, Block actual) {
        assertNotNull(actual);
        assertEquals(expected.id(), actual.id());
        assertEquals(expected.properties(), actual.properties());
    }
}
