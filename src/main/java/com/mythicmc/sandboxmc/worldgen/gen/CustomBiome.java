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

    public CustomBiome() {
    }

    /** The hardcoded fallback used when a generator has no biomes, so selection never throws. */
    public static CustomBiome defaultPlains() {
        CustomBiome b = new CustomBiome();
        b.id = "plains";
        b.displayName = Strings.text("worldgen.biome.plains.name");
        b.iconKey = "minecraft:grass_block";
        b.style = BiomeStyle.vanillaDefault();
        b.materials = new BiomeMaterials();
        return b;
    }

    public CustomBiome copy() {
        CustomBiome b = new CustomBiome();
        b.id = id;
        b.displayName = displayName;
        b.iconKey = iconKey;
        b.climate = climate == null ? new ClimatePoint() : climate.copy();
        b.materials = materials == null ? new BiomeMaterials() : materials.copy();
        b.style = style == null ? BiomeStyle.vanillaDefault() : style.copy();
        b.temperature = temperature;
        b.downfall = downfall;
        b.precipitation = precipitation;
        b.temperatureModifier = temperatureModifier;
        return b;
    }
}
