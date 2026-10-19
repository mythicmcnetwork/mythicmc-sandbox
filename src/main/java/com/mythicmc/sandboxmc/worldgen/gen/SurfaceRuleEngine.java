package com.mythicmc.sandboxmc.worldgen.gen;

import net.minestom.server.instance.block.Block;

public final class SurfaceRuleEngine {

    private SurfaceRuleEngine() {
    }

    public static int bedrockTop(SurfaceRuleSet set, long seed, int x, int z, int floorY) {
        int rough = set == null ? 0 : Math.max(0, set.bedrockRoughness);
        if (rough == 0) {
            return floorY;
        }
        long h = Hashing.mix(seed ^ (x * 0x9E3779B97F4A7C15L) ^ (z * 0xC2B2AE3D27D4EB4FL));
        return floorY + (int) (Hashing.unit(h) * (rough + 1));
    }

    /** First matching rule wins. The column's biome is passed in so a biome rule never re-samples the noise. */
    public static Block surfaceBlock(GenContext ctx, int x, int z, CustomBiome biome, int height, boolean underwater,
                                     Block fallback) {
        for (GenContext.Rule rule : ctx.surfaceRules()) {
            if (matches(ctx, rule, x, z, biome, height, underwater)) {
                return rule.result();
            }
        }
        return fallback;
    }

    private static boolean matches(GenContext ctx, GenContext.Rule rule, int x, int z, CustomBiome biome, int height,
                                   boolean underwater) {
        return switch (rule.kind()) {
            case "y_above" -> height >= rule.a();
            case "underwater" -> underwater;
            case "biome" -> rule.biomeId() != null && rule.biomeId().equals(biome.id);
            case "noise_threshold" -> ctx.sampleChannel(ctx.def().noise.detail, x, z) > rule.a();
            // stone_depth is a sub-surface banding condition; at the surface column the depth is 0, which matches any
            // non-negative threshold, so the rule acts as a plain surface override.
            case "stone_depth" -> rule.a() >= 0.0;
            default -> false;
        };
    }
}
