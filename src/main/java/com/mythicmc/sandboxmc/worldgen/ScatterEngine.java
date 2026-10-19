package com.mythicmc.sandboxmc.worldgen;

import com.mythicmc.sandboxmc.worldgen.gen.CustomBiome;
import com.mythicmc.sandboxmc.worldgen.gen.GenContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A pure function of the world seed and cell coordinates, so placements are identical every regeneration and a reseed
 * re-scatters onto new terrain. placementsAffecting also pulls in neighbours whose footprint reaches into the chunk.
 */
public final class ScatterEngine {

    private final long seed;
    private final DecorationSet set;
    private final GenContext ctx;
    // Placements are pure, and every chunk generated or edited asks for its whole neighbourhood, so each chunk's list
    // is computed once. Cleared wholesale past the cap rather than tracking recency.
    private static final int CACHE_CAP = 4096;
    private final Map<Long, List<DecorationPlacement>> cache = new ConcurrentHashMap<>();

    public ScatterEngine(long seed, DecorationSet set, GenContext ctx) {
        this.seed = seed;
        this.set = set;
        this.ctx = ctx;
    }

    public List<DecorationPlacement> placementsForChunk(int chunkX, int chunkZ) {
        if (set.decorations().isEmpty()) {
            return List.of();
        }
        long key = ((long) chunkX << 32) | (chunkZ & 0xFFFFFFFFL);
        List<DecorationPlacement> cached = cache.get(key);
        if (cached != null) {
            return cached;
        }
        if (cache.size() >= CACHE_CAP) {
            cache.clear();
        }
        List<DecorationPlacement> computed = List.copyOf(computeForChunk(chunkX, chunkZ));
        cache.put(key, computed);
        return computed;
    }

    private List<DecorationPlacement> computeForChunk(int chunkX, int chunkZ) {
        List<DecorationPlacement> out = new ArrayList<>();
        int chunkMinX = chunkX << 4;
        int chunkMinZ = chunkZ << 4;
        int chunkMaxX = chunkMinX + 15;
        int chunkMaxZ = chunkMinZ + 15;

        List<Decoration> decorations = set.decorations();
        for (int di = 0; di < decorations.size(); di++) {
            Decoration decoration = decorations.get(di);
            Placement placement = decoration.manifest.placement;
            int cellSize = cellSize(placement);

            int gxMin = Math.floorDiv(chunkMinX, cellSize);
            int gxMax = Math.floorDiv(chunkMaxX, cellSize);
            int gzMin = Math.floorDiv(chunkMinZ, cellSize);
            int gzMax = Math.floorDiv(chunkMaxZ, cellSize);

            for (int gx = gxMin; gx <= gxMax; gx++) {
                for (int gz = gzMin; gz <= gzMax; gz++) {
                    long h = hash(seed, di, gx, gz);
                    int candX = gx * cellSize + (int) Math.floorMod(h, cellSize);
                    int candZ = gz * cellSize + (int) Math.floorMod(mix(h ^ 0xA1), cellSize);
                    if (candX < chunkMinX || candX > chunkMaxX || candZ < chunkMinZ || candZ > chunkMaxZ) {
                        continue;
                    }
                    DecorationPlacement placed = evaluate(decoration, placement, candX, candZ, h);
                    if (placed != null) {
                        out.add(placed);
                    }
                }
            }
        }
        return out;
    }

    public List<DecorationPlacement> placementsAffecting(int chunkX, int chunkZ) {
        if (set.decorations().isEmpty()) {
            return List.of();
        }
        int r = set.radiusChunks();
        List<DecorationPlacement> out = new ArrayList<>();
        for (int ncx = chunkX - r; ncx <= chunkX + r; ncx++) {
            for (int ncz = chunkZ - r; ncz <= chunkZ + r; ncz++) {
                for (DecorationPlacement placement : placementsForChunk(ncx, ncz)) {
                    if (placement.overlapsChunk(chunkX, chunkZ)) {
                        out.add(placement);
                    }
                }
            }
        }
        return out;
    }

    private DecorationPlacement evaluate(Decoration decoration, Placement placement,
                                         int x, int z, long h) {
        CustomBiome biome = ctx.biomeAt(x, z);
        Map<String, Integer> affinity = placement.biomeAffinity;
        int weight = 1;
        int maxWeight = 1;
        if (affinity != null && !affinity.isEmpty()) {
            Integer w = affinity.get(biome.id);
            if (w == null) {
                return null;
            }
            weight = w;
            maxWeight = Math.max(1, maxValue(affinity));
        }

        double effectiveChance = placement.chance * (weight / (double) maxWeight);
        if (unit(mix(h ^ 0xB2)) >= effectiveChance) {
            return null;
        }

        if (placement.placeOn != null && !placement.placeOn.isEmpty()
                && !placement.placeOn.contains(biome.materials.surface)) {
            return null;
        }

        Rotation rotation = pickRotation(placement, mix(h ^ 0xC3));
        boolean mirror = placement.allowMirror && (mix(h ^ 0xD4) & 1L) == 1L;
        int y = verticalY(placement, decoration.manifest.dy, x, z);
        return new DecorationPlacement(decoration, x, y, z, rotation, mirror);
    }

    private int verticalY(Placement placement, int decoHeight, int x, int z) {
        int base = ctx.surfaceHeight(x, z);
        return switch (placement.vertical) {
            case UNDERGROUND -> Math.max(2, base - decoHeight - 6);
            case FLOATING -> base + 16;
            case SURFACE, OCEAN_FLOOR -> base;
        };
    }

    private static Rotation pickRotation(Placement placement, long h) {
        List<Integer> rotations = placement.rotations;
        if (rotations == null || rotations.isEmpty()) {
            return Rotation.NONE;
        }
        int index = (int) Math.floorMod(h, rotations.size());
        return Rotation.fromDegrees(rotations.get(index));
    }

    private static int cellSize(Placement placement) {
        int density = (int) Math.ceil(16.0 / Math.max(1.0, Math.sqrt(Math.max(1, placement.count))));
        return Math.max(1, Math.max(placement.spacing, density));
    }

    private static int maxValue(Map<String, Integer> map) {
        int max = 1;
        for (int v : map.values()) {
            max = Math.max(max, v);
        }
        return max;
    }

    private static long hash(long seed, int decorationIndex, int gx, int gz) {
        long h = mix(seed ^ (decorationIndex * 0x9E3779B97F4A7C15L));
        h = mix(h ^ (gx * 0xC2B2AE3D27D4EB4FL));
        h = mix(h ^ (gz * 0x165667B19E3779F9L));
        return h;
    }

    private static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    private static double unit(long h) {
        return (h >>> 11) * 0x1.0p-53;
    }
}
