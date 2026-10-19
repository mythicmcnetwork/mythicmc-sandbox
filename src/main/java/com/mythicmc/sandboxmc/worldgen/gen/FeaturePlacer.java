package com.mythicmc.sandboxmc.worldgen.gen;

import net.minestom.server.instance.block.Block;

import java.util.List;

/**
 * Chunk-local and deterministic: the RNG is derived from the world seed, the feature id and the chunk, and stamps
 * outside the chunk are skipped so features never depend on a neighbour.
 */
public final class FeaturePlacer {

    private static final long FEATURE_SALT = 0x1B873593F1A4E2D7L;
    private static final long STEP = 0x9E3779B97F4A7C15L;

    private FeaturePlacer() {
    }

    public static void placeChunk(Block.Setter target, GenContext ctx, ChunkColumns columns, int chunkX, int chunkZ) {
        List<FeatureDef> features = ctx.def().features;
        if (features == null || features.isEmpty()) {
            return;
        }
        int baseX = chunkX << 4;
        int baseZ = chunkZ << 4;
        int seaLevel = ctx.seaLevel();
        long chunkHash = Hashing.mix(((long) chunkX * 0x9E3779B97F4A7C15L) ^ ((long) chunkZ * 0xC2B2AE3D27D4EB4FL));

        for (FeatureDef feature : features) {
            if (feature == null || feature.block == null) {
                continue;
            }
            Block block = Block.fromKey(feature.block);
            if (block == null) {
                continue;
            }
            Block top = feature.topBlock == null ? null : Block.fromKey(feature.topBlock);
            int rarity = Math.max(1, feature.rarity);
            long featureSeed = Hashing.mix(ctx.seed() ^ chunkHash ^ FEATURE_SALT
                    ^ (Hashing.hashString(feature.id == null ? "" : feature.id) & 0xFFFFFFFFL));

            for (int v = 0; v < Math.max(0, feature.countPerChunk); v++) {
                long s = Hashing.mix(featureSeed + (v + 1) * STEP);
                if (rarity > 1 && Hashing.unit(Hashing.mix(s + 9)) >= 1.0 / rarity) {
                    continue;
                }
                int x = baseX + (int) (Hashing.unit(s) * 16);
                int z = baseZ + (int) (Hashing.unit(Hashing.mix(s + 1)) * 16);
                int height = columns.height(x, z);
                if (height < feature.minY || height > feature.maxY || height < seaLevel) {
                    continue;
                }
                if (!feature.biomeWeights.isEmpty() && !feature.biomeWeights.containsKey(columns.biome(x, z).id)) {
                    continue;
                }
                stamp(target, feature, block, top, baseX, baseZ, x, height, z, Hashing.mix(s + 2));
            }
        }
    }

    private static void stamp(Block.Setter target, FeatureDef feature, Block block, Block top,
                              int baseX, int baseZ, int x, int height, int z, long seed) {
        int size = Math.max(1, feature.size);
        switch (feature.kind == null ? "patch" : feature.kind) {
            case "tree" -> tree(target, block, top, baseX, baseZ, x, height, z, size);
            case "column" -> column(target, block, top, baseX, baseZ, x, height, z, size);
            case "disk" -> disk(target, block, baseX, baseZ, x, height, z, size);
            default -> patch(target, block, baseX, baseZ, x, height, z, size, seed);
        }
    }

    private static void tree(Block.Setter target, Block log, Block leaves,
                             int baseX, int baseZ, int x, int height, int z, int size) {
        int trunk = Math.max(3, size);
        for (int i = 1; i <= trunk; i++) {
            place(target, baseX, baseZ, x, height + i, z, log);
        }
        Block leaf = leaves == null ? log : leaves;
        int topY = height + trunk;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dy = -1; dy <= 1; dy++) {
                    if (Math.abs(dx) == 2 && Math.abs(dz) == 2) {
                        continue;
                    }
                    if (dy == 1 && (Math.abs(dx) == 2 || Math.abs(dz) == 2)) {
                        continue;
                    }
                    if (dx == 0 && dz == 0 && dy <= 0) {
                        continue;
                    }
                    place(target, baseX, baseZ, x + dx, topY + dy, z + dz, leaf);
                }
            }
        }
        place(target, baseX, baseZ, x, topY + 2, z, leaf);
    }

    private static void column(Block.Setter target, Block block, Block cap,
                               int baseX, int baseZ, int x, int height, int z, int size) {
        for (int i = 1; i <= size; i++) {
            place(target, baseX, baseZ, x, height + i, z, block);
        }
        if (cap != null) {
            place(target, baseX, baseZ, x, height + size + 1, z, cap);
        }
    }

    private static void disk(Block.Setter target, Block block,
                             int baseX, int baseZ, int x, int height, int z, int size) {
        int r = Math.max(1, size);
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                if (dx * dx + dz * dz <= r * r) {
                    place(target, baseX, baseZ, x + dx, height, z + dz, block);
                }
            }
        }
    }

    private static void patch(Block.Setter target, Block block,
                              int baseX, int baseZ, int x, int height, int z, int size, long seed) {
        int r = Math.max(1, size);
        long s = seed;
        int placed = 0;
        int attempts = r * r * 3;
        for (int i = 0; i < attempts && placed < r * r; i++) {
            s = Hashing.mix(s + STEP);
            int dx = (int) (Hashing.unit(s) * (2 * r + 1)) - r;
            s = Hashing.mix(s + STEP);
            int dz = (int) (Hashing.unit(s) * (2 * r + 1)) - r;
            place(target, baseX, baseZ, x + dx, height + 1, z + dz, block);
            placed++;
        }
    }

    /** Only inside the owning chunk, so features never seam across borders. */
    private static void place(Block.Setter target, int baseX, int baseZ, int x, int y, int z, Block block) {
        if (x >= baseX && x < baseX + 16 && z >= baseZ && z < baseZ + 16) {
            target.setBlock(x, y, z, block);
        }
    }
}
