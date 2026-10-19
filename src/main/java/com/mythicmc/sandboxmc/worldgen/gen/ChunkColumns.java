package com.mythicmc.sandboxmc.worldgen.gen;

/**
 * One chunk's surface heights and biomes, sampled once. Terrain, surface rules and features all read this instead of
 * re-sampling the noise per column, per feature attempt and per rule. Heights are unclamped, exactly surfaceHeight.
 */
public final class ChunkColumns {

    private final int baseX;
    private final int baseZ;
    private final int[] heights = new int[256];
    private final CustomBiome[] biomes = new CustomBiome[256];

    private ChunkColumns(int baseX, int baseZ) {
        this.baseX = baseX;
        this.baseZ = baseZ;
    }

    public static ChunkColumns sample(GenContext ctx, int chunkX, int chunkZ) {
        ChunkColumns cols = new ChunkColumns(chunkX << 4, chunkZ << 4);
        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                GenContext.Column col = ctx.column(cols.baseX + dx, cols.baseZ + dz);
                cols.heights[dx << 4 | dz] = col.height();
                cols.biomes[dx << 4 | dz] = col.biome();
            }
        }
        return cols;
    }

    /** World coordinates; must lie inside this chunk. */
    public int height(int x, int z) {
        return heights[index(x, z)];
    }

    public CustomBiome biome(int x, int z) {
        return biomes[index(x, z)];
    }

    private int index(int x, int z) {
        int dx = x - baseX;
        int dz = z - baseZ;
        if (dx < 0 || dx > 15 || dz < 0 || dz > 15) {
            throw new IllegalArgumentException("Column " + x + "," + z + " is outside chunk at " + baseX + "," + baseZ);
        }
        return dx << 4 | dz;
    }
}
