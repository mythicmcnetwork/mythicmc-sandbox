package com.mythicmc.sandboxmc.util;

import net.minestom.server.instance.block.Block;
import net.minestom.server.item.Material;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

public final class Materials {

    public static final List<Material> ALL = Material.values().stream()
            .filter(m -> !isAir(m))
            .sorted(Comparator.comparing(m -> m.key().value()))
            .toList();

    private static boolean isAir(Material material) {
        String value = material.key().value();
        return value.equals("air") || value.endsWith("_air");
    }

    public static List<Material> matching(String query) {
        if (query == null || query.isBlank()) {
            return ALL;
        }
        String q = query.toLowerCase();
        return ALL.stream().filter(m -> m.key().value().contains(q)).toList();
    }

    public static String prettyName(Material material) {
        return material.key().value().replace('_', ' ');
    }

    // Water and lava have no block material, only a bucket item: offer the buckets and map them to fluids.
    private static final Map<Material, Block> FLUIDS = Map.of(
            Material.WATER_BUCKET, Block.WATER,
            Material.LAVA_BUCKET, Block.LAVA);

    /**
     * A real placeable block that is not a tile-entity (a wall of block-entities lags the server).
     * The two fluid buckets are allowed, standing in for water and lava.
     */
    public static boolean placeable(Material material) {
        if (FLUIDS.containsKey(material)) {
            return true;
        }
        return material.isBlock() && !material.block().registry().isBlockEntity();
    }

    private Materials() {
    }
}
