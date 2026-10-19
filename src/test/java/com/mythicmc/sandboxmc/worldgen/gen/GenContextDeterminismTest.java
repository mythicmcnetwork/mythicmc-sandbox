package com.mythicmc.sandboxmc.worldgen.gen;

import net.minestom.server.MinecraftServer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The same (def, seed) must always give the same surface height and biome, for LAND (noise router) and FLAT (layer short-circuit) defs. */
class GenContextDeterminismTest {

    @BeforeAll
    static void init() {
        try {
            MinecraftServer.init();
        } catch (IllegalStateException alreadyInitialised) {
            // a prior test in the same JVM already initialised the server
        }
    }

    private static GeneratorDef landDef() {
        GeneratorDef def = new GeneratorDef();
        def.id = "land";
        def.terrain.mode = "LAND";
        def.biomes.add(climateBiome("cold", -1.0, -0.1));
        def.biomes.add(climateBiome("warm", 0.0, 1.0));
        return def;
    }

    private static GeneratorDef flatDef() {
        GeneratorDef def = new GeneratorDef();
        def.id = "flat";
        def.terrain.mode = "FLAT";
        def.biomes.add(climateBiome("plains", -2.0, 2.0));
        return def;
    }

    private static CustomBiome climateBiome(String id, double tMin, double tMax) {
        CustomBiome b = new CustomBiome();
        b.id = id;
        b.climate = new ClimatePoint();
        b.climate.temperature = new ClimatePoint.Range(tMin, tMax);
        return b;
    }

    @Test
    void landIsDeterministicAcrossContexts() {
        assertSameAcrossContexts(landDef(), 987654321L);
    }

    @Test
    void flatIsDeterministicAcrossContexts() {
        assertSameAcrossContexts(flatDef(), 13579L);
    }

    @Test
    void revisitingACoordinateIsStable() {
        GenContext ctx = new GenContext(landDef(), 42L);
        int h1 = ctx.surfaceHeight(128, -256);
        String b1 = ctx.biomeAt(128, -256).id;
        ctx.surfaceHeight(0, 0);
        ctx.biomeAt(500, 500);
        assertEquals(h1, ctx.surfaceHeight(128, -256), "height drifted on revisit");
        assertEquals(b1, ctx.biomeAt(128, -256).id, "biome drifted on revisit");
    }

    @Test
    void columnMatchesSeparateHeightAndBiome() {
        // The hot loop uses column() instead of surfaceHeight + biomeAt to avoid re-sampling shared noise channels;
        // it must give identical results on both the LAND and FLAT paths.
        assertColumnMatches(landDef(), 24680L);
        assertColumnMatches(flatDef(), 112358L);
    }

    private static void assertColumnMatches(GeneratorDef def, long seed) {
        GenContext ctx = new GenContext(def, seed);
        for (int x = -400; x <= 400; x += 37) {
            for (int z = -400; z <= 400; z += 37) {
                GenContext.Column col = ctx.column(x, z);
                assertEquals(ctx.surfaceHeight(x, z), col.height(), "height at " + x + "," + z);
                assertEquals(ctx.biomeAt(x, z).id, col.biome().id, "biome at " + x + "," + z);
            }
        }
    }

    private static void assertSameAcrossContexts(GeneratorDef def, long seed) {
        GenContext a = new GenContext(def, seed);
        GenContext b = new GenContext(def, seed);
        for (int x = -400; x <= 400; x += 53) {
            for (int z = -400; z <= 400; z += 53) {
                assertEquals(a.surfaceHeight(x, z), b.surfaceHeight(x, z), "height at " + x + "," + z);
                assertEquals(a.biomeAt(x, z).id, b.biomeAt(x, z).id, "biome at " + x + "," + z);
            }
        }
    }
}
