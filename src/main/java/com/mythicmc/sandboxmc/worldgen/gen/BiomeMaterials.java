package com.mythicmc.sandboxmc.worldgen.gen;

import net.minestom.server.instance.block.Block;

public final class BiomeMaterials {

    public String surface = "minecraft:grass_block";
    public String subsurface = "minecraft:dirt";
    public int subsurfaceDepth = 3;
    public String underwaterSurface = "minecraft:gravel";

    public BiomeMaterials() {
    }

    public Block surfaceBlock() {
        return block(surface, Block.GRASS_BLOCK);
    }

    public Block subsurfaceBlock() {
        return block(subsurface, Block.DIRT);
    }

    public Block underwaterSurfaceBlock() {
        return block(underwaterSurface, Block.GRAVEL);
    }

    private static Block block(String key, Block fallback) {
        if (key == null) {
            return fallback;
        }
        Block resolved = Block.fromKey(key);
        return resolved == null ? fallback : resolved;
    }

    public BiomeMaterials copy() {
        BiomeMaterials m = new BiomeMaterials();
        m.surface = surface;
        m.subsurface = subsurface;
        m.subsurfaceDepth = subsurfaceDepth;
        m.underwaterSurface = underwaterSurface;
        return m;
    }
}
