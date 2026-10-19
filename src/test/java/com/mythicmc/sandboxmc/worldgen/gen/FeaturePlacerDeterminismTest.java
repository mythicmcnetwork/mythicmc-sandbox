package com.mythicmc.sandboxmc.worldgen.gen;

import net.minestom.server.MinecraftServer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FeaturePlacerDeterminismTest {

    @BeforeAll
    static void init() {
        try {
            MinecraftServer.init();
        } catch (IllegalStateException ignored) {
        }
    }

    private static GeneratorDef treeGen() {
        GeneratorDef g = BuiltinGenerators.classic();
        FeatureDef oak = new FeatureDef();
        oak.id = "oak";
        oak.kind = "tree";
        oak.block = "minecraft:oak_log";
        oak.topBlock = "minecraft:oak_leaves";
        oak.size = 5;
        oak.rarity = 1;
        oak.countPerChunk = 8;
        FeatureDef grass = new FeatureDef();
        grass.id = "grass";
        grass.kind = "patch";
        grass.block = "minecraft:short_grass";
        grass.size = 2;
        grass.countPerChunk = 10;
        g.features = new java.util.ArrayList<>(List.of(oak, grass));
        return g;
    }

    private static RecordingSetter place(GenContext ctx, int chunkX, int chunkZ) {
        RecordingSetter r = new RecordingSetter();
        FeaturePlacer.placeChunk(r, ctx, ChunkColumns.sample(ctx, chunkX, chunkZ), chunkX, chunkZ);
        return r;
    }

    @Test
    void sameSeedPlacesIdentically() {
        GeneratorDef g = treeGen();
        RecordingSetter a = place(new GenContext(g, 7L), 0, 0);
        RecordingSetter b = place(new GenContext(g, 7L), 0, 0);
        assertFalse(a.placed.isEmpty(), "expected some features placed");
        assertEquals(a.placed, b.placed);
    }

    @Test
    void differentSeedPlacesDifferently() {
        RecordingSetter a = place(new GenContext(treeGen(), 7L), 0, 0);
        RecordingSetter b = place(new GenContext(treeGen(), 999L), 0, 0);
        assertNotEquals(a.placed, b.placed);
    }

    @Test
    void everyStampStaysInsideItsChunk() {
        RecordingSetter r = place(new GenContext(treeGen(), 7L), 5, -3);
        int baseX = 5 << 4;
        int baseZ = -3 << 4;
        for (long key : r.placed.keySet()) {
            int x = signExtend26((int) ((key >> 38) & 0x3FFFFFF));
            int z = signExtend26((int) ((key >> 12) & 0x3FFFFFF));
            assertTrue(x >= baseX && x < baseX + 16, "x " + x + " out of chunk");
            assertTrue(z >= baseZ && z < baseZ + 16, "z " + z + " out of chunk");
        }
    }

    @Test
    void noFeaturesWhenGeneratorDefinesNone() {
        GeneratorDef g = BuiltinGenerators.classic();
        assertEquals(0, place(new GenContext(g, 7L), 0, 0).placed.size());
    }

    private static int signExtend26(int v) {
        return (v << 6) >> 6;
    }
}
