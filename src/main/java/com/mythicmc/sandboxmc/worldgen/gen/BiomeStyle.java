package com.mythicmc.sandboxmc.worldgen.gen;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Keeping the seven legacy ints makes migrating the old per-world BiomeStyle trivial; new effects live in the
 * attributes map without a schema change.
 */
public final class BiomeStyle {

    public int grass;
    public int foliage;
    public int dryFoliage;
    public int water;
    public int sky;
    public int fog;
    public int waterFog;
    public String grassColorModifier = "NONE";
    public Map<String, EnvAttrValue> attributes = new LinkedHashMap<>();

    public BiomeStyle() {
    }

    public BiomeStyle(int grass, int foliage, int dryFoliage, int water, int sky, int fog, int waterFog) {
        this.grass = grass;
        this.foliage = foliage;
        this.dryFoliage = dryFoliage;
        this.water = water;
        this.sky = sky;
        this.fog = fog;
        this.waterFog = waterFog;
    }

    public static BiomeStyle vanillaDefault() {
        return new BiomeStyle(0x91BD59, 0x77AB2F, 0xAEA42A, 0x44AFF5, 0x78A7FF, 0xC0D8FF, 0x050533);
    }

    public BiomeStyle copy() {
        BiomeStyle s = new BiomeStyle(grass, foliage, dryFoliage, water, sky, fog, waterFog);
        s.grassColorModifier = grassColorModifier;
        if (attributes != null) {
            for (Map.Entry<String, EnvAttrValue> e : attributes.entrySet()) {
                s.attributes.put(e.getKey(), e.getValue() == null ? null : e.getValue().copy());
            }
        }
        return s;
    }

    public String token() {
        StringBuilder sb = new StringBuilder();
        sb.append(grass).append(',').append(foliage).append(',').append(dryFoliage).append(',')
                .append(water).append(',').append(sky).append(',').append(fog).append(',')
                .append(waterFog).append(',').append(grassColorModifier);
        if (attributes != null) {
            attributes.forEach((k, v) -> sb.append('|').append(k).append('=')
                    .append(v == null ? "null" : v.token()));
        }
        return sb.toString();
    }
}
