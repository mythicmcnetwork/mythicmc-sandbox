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

    public Block defaultBlockResolved() {
        return GenContext.block(defaultBlock, Block.STONE);
    }

    public Block defaultFluidResolved() {
        return GenContext.block(defaultFluid, Block.WATER);
    }
}
