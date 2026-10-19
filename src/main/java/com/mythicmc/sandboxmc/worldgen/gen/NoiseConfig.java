package com.mythicmc.sandboxmc.worldgen.gen;

import net.minestom.server.instance.block.Block;

public final class NoiseConfig {

    public int seaLevel = 63;
    public String defaultBlock = "minecraft:stone";
    public String defaultFluid = "minecraft:water";

    public NoiseLayer continentalness = new NoiseLayer(1.0 / 512.0, 4, 2.0, 0.5, 1.0, 0);
    public NoiseLayer erosion = new NoiseLayer(1.0 / 512.0, 4, 2.0, 0.5, 1.0, 1);
    public NoiseLayer weirdness = new NoiseLayer(1.0 / 384.0, 3, 2.0, 0.5, 1.0, 2);
    public NoiseLayer temperature = new NoiseLayer(1.0 / 768.0, 3, 2.0, 0.5, 1.0, 3);
    public NoiseLayer humidity = new NoiseLayer(1.0 / 768.0, 3, 2.0, 0.5, 1.0, 4);
    public NoiseLayer detail = new NoiseLayer(1.0 / 64.0, 4, 2.0, 0.5, 1.0, 5);

    public NoiseConfig() {
    }

    /** Must be a deep copy: sharing it would make editing a copy rewrite the default's noise, saved to disk. */
    public NoiseConfig copy() {
        NoiseConfig c = new NoiseConfig();
        c.seaLevel = seaLevel;
        c.defaultBlock = defaultBlock;
        c.defaultFluid = defaultFluid;
        c.continentalness = continentalness.copy();
        c.erosion = erosion.copy();
        c.weirdness = weirdness.copy();
        c.temperature = temperature.copy();
        c.humidity = humidity.copy();
        c.detail = detail.copy();
        return c;
    }

    public Block defaultBlockResolved() {
        return block(defaultBlock, Block.STONE);
    }

    public Block defaultFluidResolved() {
        return block(defaultFluid, Block.WATER);
    }

    private static Block block(String key, Block fallback) {
        if (key == null) {
            return fallback;
        }
        Block resolved = Block.fromKey(key);
        return resolved == null ? fallback : resolved;
    }
}
