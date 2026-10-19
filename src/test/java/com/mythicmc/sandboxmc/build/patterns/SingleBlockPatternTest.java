package com.mythicmc.sandboxmc.build.patterns;

import com.mythicmc.sandboxmc.build.patterns.impl.SingleBlockPattern;
import com.mythicmc.sandboxmc.build.support.io.MinecraftInputStream;
import com.mythicmc.sandboxmc.build.support.io.MinecraftOutputStream;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.instance.block.Block;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SingleBlockPatternTest {
    @BeforeAll
    static void init() {
        try {
            MinecraftServer.init();
        } catch (IllegalStateException ignored) {
        }
    }

    @Test
    void computesAndRoundTripsBlockState() throws Exception {
        Block stairs = Block.OAK_STAIRS.withProperties(Map.of("facing", "east"));
        CreativePattern original = new SingleBlockPattern(stairs);

        assertEquals(stairs, original.computeBlock(null, new BlockVec(0, 0, 0)));

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        CreativePattern.CODEC.encode(original, new MinecraftOutputStream(bytes));
        CreativePattern decoded = CreativePattern.CODEC.decode(new MinecraftInputStream(bytes.toByteArray()));

        assertEquals(stairs, decoded.computeBlock(null, new BlockVec(0, 0, 0)));
    }
}
