package com.mythicmc.sandboxmc.worldgen.gen;

import com.mythicmc.sandboxmc.text.Strings;

/** The lowercase id slug is the decoration-affinity tag. */
public final class CustomBiome {

    public String id = "plains";
    public String displayName = Strings.text("worldgen.biome.plains.name");
    public String iconKey = "minecraft:grass_block";
    public ClimatePoint climate = new ClimatePoint();
    public BiomeMaterials materials = new BiomeMaterials();
    public BiomeStyle style = BiomeStyle.vanillaDefault();
    public float temperature = 0.7f;
    public float downfall = 0.4f;
    public boolean precipitation = true;
    public String temperatureModifier = "NONE";

    /** The hardcoded fallback used when a generator has no biomes, so selection never throws. */
    public static CustomBiome defaultPlains() {
        return new CustomBiome();
    }

    public String label() {
        return displayName == null ? id : displayName;
    }

    public String iconOr(String fallback) {
        return iconKey == null ? fallback : iconKey;
    }

    /** The grass colour, the tint the biome menus name it in. */
    public int grassColor() {
        return style == null ? 0x91BD59 : style.grass;
    }
}
