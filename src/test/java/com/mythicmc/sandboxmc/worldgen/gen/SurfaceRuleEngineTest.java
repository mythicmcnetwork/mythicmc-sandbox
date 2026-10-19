package com.mythicmc.sandboxmc.worldgen.gen;

import net.minestom.server.MinecraftServer;
import net.minestom.server.instance.block.Block;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SurfaceRuleEngineTest {

    @BeforeAll
    static void init() {
        try {
            MinecraftServer.init();
        } catch (IllegalStateException ignored) {
        }
    }

    @Test
    void bedrockRoughnessStaysInBandAndIsDeterministic() {
        SurfaceRuleSet set = new SurfaceRuleSet();
        set.bedrockRoughness = 3;
        for (int x = 0; x < 32; x++) {
            int top = SurfaceRuleEngine.bedrockTop(set, 7L, x, 0, -64);
            assertTrue(top >= -64 && top <= -61, "bedrock top " + top + " out of band");
            assertEquals(top, SurfaceRuleEngine.bedrockTop(set, 7L, x, 0, -64), "must be stable");
        }
    }

    @Test
    void zeroRoughnessIsFlatFloor() {
        SurfaceRuleSet set = new SurfaceRuleSet();
        assertEquals(-64, SurfaceRuleEngine.bedrockTop(set, 7L, 5, 9, -64));
    }

    @Test
    void firstMatchingRuleOverridesSurface() {
        GeneratorDef g = BuiltinGenerators.classic();
        SurfaceRule rule = new SurfaceRule();
        rule.conditionKind = "y_above";
        rule.a = 0.0;
        rule.resultBlock = "minecraft:gold_block";
        g.surface.rules.add(rule);
        GenContext ctx = new GenContext(g, 7L);

        assertEquals(Block.GOLD_BLOCK, SurfaceRuleEngine.surfaceBlock(ctx, 0, 0, CustomBiome.defaultPlains(), 100, false, Block.STONE));
        assertEquals(Block.STONE, SurfaceRuleEngine.surfaceBlock(ctx, 0, 0, CustomBiome.defaultPlains(), -10, false, Block.STONE));
    }

    @Test
    void noRulesKeepsFallback() {
        GeneratorDef g = BuiltinGenerators.classic();
        GenContext ctx = new GenContext(g, 7L);
        assertEquals(Block.GRASS_BLOCK, SurfaceRuleEngine.surfaceBlock(ctx, 0, 0, CustomBiome.defaultPlains(), 80, false, Block.GRASS_BLOCK));
    }
}
