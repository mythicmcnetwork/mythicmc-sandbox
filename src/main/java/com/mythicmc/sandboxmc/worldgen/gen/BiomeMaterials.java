package com.mythicmc.sandboxmc.worldgen.gen;

import net.minestom.server.instance.block.Block;

public final class BiomeMaterials {

    public String surface = "minecraft:grass_block";
    public String subsurface = "minecraft:dirt";
    public int subsurfaceDepth = 3;
    public String underwaterSurface = "minecraft:gravel";

    public Block surfaceBlock() {
        return GenContext.block(surface, Block.GRASS_BLOCK);
    }

    public Block subsurfaceBlock() {
        return GenContext.block(subsurface, Block.DIRT);
    }

    public Block underwaterSurfaceBlock() {
        return GenContext.block(underwaterSurface, Block.GRAVEL);
    }
}
