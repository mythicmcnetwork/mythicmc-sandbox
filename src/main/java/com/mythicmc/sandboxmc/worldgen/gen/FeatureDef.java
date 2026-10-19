package com.mythicmc.sandboxmc.worldgen.gen;

import java.util.LinkedHashMap;
import java.util.Map;

/** Plain mutable Gson data, every leaf defaulted so an old .jgen without a feature list still loads. */
public final class FeatureDef {

    public String id = "feature";
    public String kind = "patch";
    public String block = "minecraft:grass";
    public String topBlock = null;
    public int size = 1;
    /** One placement in rarity attempts succeeds (1 = every attempt). */
    public int rarity = 1;
    public int countPerChunk = 4;
    public int minY = 0;
    public int maxY = 128;
    public Map<String, Integer> biomeWeights = new LinkedHashMap<>();

    public FeatureDef() {
    }

    public FeatureDef copy() {
        FeatureDef f = new FeatureDef();
        f.id = id;
        f.kind = kind;
        f.block = block;
        f.topBlock = topBlock;
        f.size = size;
        f.rarity = rarity;
        f.countPerChunk = countPerChunk;
        f.minY = minY;
        f.maxY = maxY;
        f.biomeWeights = new LinkedHashMap<>(biomeWeights);
        return f;
    }
}
