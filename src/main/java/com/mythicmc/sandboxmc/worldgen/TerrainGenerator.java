package com.mythicmc.sandboxmc.worldgen;

import com.mythicmc.sandboxmc.worldgen.gen.ChunkColumns;
import com.mythicmc.sandboxmc.worldgen.gen.CustomBiome;
import com.mythicmc.sandboxmc.worldgen.gen.FeaturePlacer;
import com.mythicmc.sandboxmc.worldgen.gen.GenContext;
import com.mythicmc.sandboxmc.worldgen.gen.SurfaceRuleEngine;
import com.mythicmc.sandboxmc.worldgen.gen.SurfaceRuleSet;
import com.mythicmc.sandboxmc.worldgen.gen.TerrainConfig;
import net.minestom.server.coordinate.Point;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.instance.block.Block;
import net.minestom.server.instance.generator.GenerationUnit;
import net.minestom.server.instance.generator.Generator;
import net.minestom.server.instance.generator.UnitModifier;
import net.minestom.server.registry.RegistryKey;
import net.minestom.server.world.biome.Biome;

import java.util.List;

/**
 * Every mode still tags biomes through the column, so recolouring the sky works even on a void world. fill is
 * start-inclusive, end-exclusive.
 */
public final class TerrainGenerator implements Generator {

    private static final RegistryKey<Biome> FALLBACK_BIOME = RegistryKey.unsafeOf("minecraft:plains");

    private final GenContext ctx;

    public TerrainGenerator(GenContext ctx) {
        this.ctx = ctx;
    }

    public GenContext context() {
        return ctx;
    }

    @Override
    public void generate(GenerationUnit unit) {
        switch (ctx.mode()) {
            case LAND -> generateLand(unit);
            case FLAT -> generateFlat(unit);
            case SKY -> generateEmpty(unit, true);
            case VOID -> generateEmpty(unit, false);
        }
    }

    private void generateLand(GenerationUnit unit) {
        Point start = unit.absoluteStart();
        Point end = unit.absoluteEnd();
        UnitModifier modifier = unit.modifier();
        int cxMin = start.blockX() >> 4;
        int cxMax = (end.blockX() - 1) >> 4;
        int czMin = start.blockZ() >> 4;
        int czMax = (end.blockZ() - 1) >> 4;
        for (int cx = cxMin; cx <= cxMax; cx++) {
            for (int cz = czMin; cz <= czMax; cz++) {
                ChunkColumns columns = ChunkColumns.sample(ctx, cx, cz);
                int xFrom = Math.max(start.blockX(), cx << 4);
                int xTo = Math.min(end.blockX(), (cx << 4) + 16);
                int zFrom = Math.max(start.blockZ(), cz << 4);
                int zTo = Math.min(end.blockZ(), (cz << 4) + 16);
                layColumns(modifier, columns, xFrom, xTo, zFrom, zTo, start.blockY(), end.blockY());
                FeaturePlacer.placeChunk(modifier, ctx, columns, cx, cz);
            }
        }
    }

    /**
     * Bands every column shares (the bedrock floor, the stone and deepslate core, open water above the highest
     * column) go in as fillHeight, which writes whole sections at once and is about 50x cheaper than per-column fills.
     * Only the uneven edges are written per column. Output is identical to filling each column on its own.
     */
    private void layColumns(UnitModifier modifier, ChunkColumns columns, int xFrom, int xTo, int zFrom, int zTo,
                            int floorY, int topY) {
        int seaLevel = ctx.seaLevel();
        Block bedrock = ctx.bedrock();
        Block filler = ctx.defaultBlock();
        Block fluid = ctx.defaultFluid();

        SurfaceRuleSet surface = ctx.def().surface;
        int deepslateBelowY = surface == null ? Integer.MIN_VALUE : surface.deepslateBelowY;
        Block deepslate = surface == null || surface.deepslateBlock == null ? null
                : Block.fromKey(surface.deepslateBlock);

        // fillHeight covers the whole unit, so bulk bands are only safe when the unit is exactly this chunk.
        boolean whole = xTo - xFrom == 16 && zTo - zFrom == 16;
        int[] heights = new int[256];
        int[] bedTops = new int[256];
        int[] subStarts = new int[256];
        int minBed = Integer.MAX_VALUE;
        int maxBed = Integer.MIN_VALUE;
        int minSub = Integer.MAX_VALUE;
        int maxHeight = Integer.MIN_VALUE;
        for (int x = xFrom; x < xTo; x++) {
            for (int z = zFrom; z < zTo; z++) {
                int i = (x - xFrom) << 4 | (z - zFrom);
                int height = clamp(columns.height(x, z), floorY + 1, topY - 1);
                int bedTop = Math.min(SurfaceRuleEngine.bedrockTop(surface, ctx.seed(), x, z, floorY), height - 1);
                int subStart = Math.max(bedTop + 1, height - ctx.materials(columns.biome(x, z)).subsurfaceDepth());
                heights[i] = height;
                bedTops[i] = bedTop;
                subStarts[i] = subStart;
                minBed = Math.min(minBed, bedTop);
                maxBed = Math.max(maxBed, bedTop);
                minSub = Math.min(minSub, subStart);
                maxHeight = Math.max(maxHeight, height);
            }
        }

        int bedBulkTop = whole ? minBed + 1 : floorY;
        if (bedBulkTop > floorY) {
            modifier.fillHeight(floorY, bedBulkTop, bedrock);
        }
        int coreFrom = maxBed + 1;
        int coreTo = minSub;
        boolean core = whole && coreTo > coreFrom;
        if (core) {
            int split = deepslate == null ? coreFrom : clamp(deepslateBelowY, coreFrom, coreTo);
            if (split > coreFrom) {
                modifier.fillHeight(coreFrom, split, deepslate);
            }
            if (coreTo > split) {
                modifier.fillHeight(split, coreTo, filler);
            }
        }
        boolean sea = whole && maxHeight < seaLevel;
        if (sea) {
            modifier.fillHeight(maxHeight + 1, seaLevel + 1, fluid);
        }

        for (int x = xFrom; x < xTo; x++) {
            for (int z = zFrom; z < zTo; z++) {
                int i = (x - xFrom) << 4 | (z - zFrom);
                CustomBiome biome = columns.biome(x, z);
                GenContext.Materials mat = ctx.materials(biome);
                int height = heights[i];
                int bedTop = bedTops[i];
                int subStart = subStarts[i];

                columnFill(modifier, x, z, bedBulkTop, bedTop + 1, bedrock);
                int fillBottom = bedTop + 1;
                if (core) {
                    fillerBand(modifier, x, z, fillBottom, coreFrom, filler, deepslate, deepslateBelowY);
                    fillerBand(modifier, x, z, coreTo, subStart, filler, deepslate, deepslateBelowY);
                } else {
                    fillerBand(modifier, x, z, fillBottom, subStart, filler, deepslate, deepslateBelowY);
                }
                columnFill(modifier, x, z, subStart, height, mat.subsurface());

                boolean underwater = height < seaLevel;
                Block fallback = underwater ? mat.underwater() : mat.surface();
                modifier.setBlock(x, height, z,
                        SurfaceRuleEngine.surfaceBlock(ctx, x, z, biome, height, underwater, fallback));
                if (underwater) {
                    columnFill(modifier, x, z, height + 1, sea ? maxHeight + 1 : seaLevel + 1, fluid);
                }
            }
        }
        tagBiomes(modifier, columns, xFrom, xTo, zFrom, zTo, floorY, topY, whole);
    }

    /** Deepslate below deepslateBelowY, the default filler above it. */
    private static void fillerBand(UnitModifier modifier, int x, int z, int from, int to, Block filler,
                                   Block deepslate, int deepslateBelowY) {
        if (to <= from) {
            return;
        }
        int split = deepslate == null ? from : clamp(deepslateBelowY, from, to);
        columnFill(modifier, x, z, from, split, deepslate);
        columnFill(modifier, x, z, split, to, filler);
    }

    private static void columnFill(UnitModifier modifier, int x, int z, int from, int to, Block block) {
        if (to > from) {
            modifier.fill(new Vec(x, from, z), new Vec(x + 1, to, z + 1), block);
        }
    }

    /** One fillBiome when every cell corner in the chunk resolves to the same biome, the usual case. */
    private void tagBiomes(UnitModifier modifier, ChunkColumns columns, int xFrom, int xTo, int zFrom, int zTo,
                           int floorY, int topY, boolean whole) {
        if (whole) {
            RegistryKey<Biome> shared = null;
            boolean uniform = true;
            for (int x = xFrom; x < xTo && uniform; x += 4) {
                for (int z = zFrom; z < zTo; z += 4) {
                    RegistryKey<Biome> key = biomeKey(columns.biome(x, z));
                    if (shared == null) {
                        shared = key;
                    } else if (!shared.equals(key)) {
                        uniform = false;
                        break;
                    }
                }
            }
            if (uniform && shared != null) {
                modifier.fillBiome(shared);
                return;
            }
        }
        for (int x = xFrom; x < xTo; x++) {
            for (int z = zFrom; z < zTo; z++) {
                tagColumn(modifier, x, z, floorY, topY, columns.biome(x, z));
            }
        }
    }

    private void generateFlat(GenerationUnit unit) {
        Point start = unit.absoluteStart();
        Point end = unit.absoluteEnd();
        UnitModifier modifier = unit.modifier();

        int floorY = start.blockY();
        int topY = end.blockY();
        List<TerrainConfig.Layer> layers = ctx.def().terrain.layers();
        int worldFloor = ctx.minY();

        // Every column is the same stack, so each layer is one fillHeight over the unit.
        int y = worldFloor;
        for (TerrainConfig.Layer layer : layers) {
            int count = Math.max(0, layer.count());
            int from = Math.max(y, floorY);
            int to = Math.min(y + count, topY);
            if (to > from) {
                modifier.fillHeight(from, to, layer.block());
            }
            y += count;
        }
        for (int x = start.blockX(); x < end.blockX(); x++) {
            for (int z = start.blockZ(); z < end.blockZ(); z++) {
                if (isCellCorner(x, z)) {
                    tagColumn(modifier, x, z, floorY, topY, ctx.biomeAt(x, z));
                }
            }
        }
    }

    private void generateEmpty(GenerationUnit unit, boolean platform) {
        Point start = unit.absoluteStart();
        Point end = unit.absoluteEnd();
        UnitModifier modifier = unit.modifier();

        int floorY = start.blockY();
        int topY = end.blockY();

        if (platform) {
            int platformY = ctx.seaLevel();
            if (platformY >= floorY && platformY < topY) {
                int r = Math.max(1, ctx.def().terrain.platformRadius);
                Block block = ctx.def().terrain.platformBlockResolved();
                for (int x = start.blockX(); x < end.blockX(); x++) {
                    for (int z = start.blockZ(); z < end.blockZ(); z++) {
                        if (x * x + z * z <= r * r) {
                            modifier.setBlock(x, platformY, z, block);
                        }
                    }
                }
            }
        }

        for (int x = start.blockX(); x < end.blockX(); x++) {
            for (int z = start.blockZ(); z < end.blockZ(); z++) {
                if (isCellCorner(x, z)) {
                    tagColumn(modifier, x, z, floorY, topY, ctx.biomeAt(x, z));
                }
            }
        }
    }

    private static boolean isCellCorner(int x, int z) {
        return (x & 3) == 0 && (z & 3) == 0;
    }

    /** Biome data is stored per 4x4x4 cell; tag the column on cell corners only. */
    private void tagColumn(UnitModifier modifier, int x, int z, int floorY, int topY, CustomBiome biome) {
        if (!isCellCorner(x, z)) {
            return;
        }
        RegistryKey<Biome> key = biomeKey(biome);
        for (int y = floorY; y < topY; y += 4) {
            modifier.setBiome(x, y, z, key);
        }
    }

    private RegistryKey<Biome> biomeKey(CustomBiome biome) {
        return ctx.biomeKeys().getOrDefault(biome.id, FALLBACK_BIOME);
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
