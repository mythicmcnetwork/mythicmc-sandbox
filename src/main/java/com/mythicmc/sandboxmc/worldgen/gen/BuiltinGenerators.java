package com.mythicmc.sandboxmc.worldgen.gen;

import com.mythicmc.sandboxmc.text.Strings;

import java.util.ArrayList;
import java.util.List;

/**
 * The default generator carries the seven legacy biomes with their old colours and surface palettes, so decoration
 * biome-affinity tags ("plains", "forest") still resolve.
 */
public final class BuiltinGenerators {

    public static final String DEFAULT_ID = "default";

    private BuiltinGenerators() {
    }

    public static List<GeneratorDef> all() {
        List<GeneratorDef> out = new ArrayList<>();
        out.add(classic());
        out.add(amplified());
        out.add(archipelago());
        out.add(superflat());
        out.add(skyIslands());
        out.add(voidWorld());
        return out;
    }

    public static GeneratorDef classic() {
        GeneratorDef g = base(DEFAULT_ID, Strings.text("worldgen.generator.default.name"),
                Strings.lines("worldgen.generator.default.description"),
                "minecraft:grass_block", "#7be05d", "LAND");
        g.biomes = defaultBiomes();
        return g;
    }

    private static GeneratorDef amplified() {
        GeneratorDef g = base("amplified", Strings.text("worldgen.generator.amplified.name"),
                Strings.lines("worldgen.generator.amplified.description"),
                "minecraft:emerald", "#54e0a0", "LAND");
        g.terrain.continentToHeight = Spline.of(-1.0, -48.0, -0.2, -8.0, 0.3, 40.0, 1.0, 96.0);
        g.terrain.detailAmplitude = 16.0;
        g.terrain.weirdnessJaggedness = 22.0;
        g.biomes = defaultBiomes();
        return g;
    }

    private static GeneratorDef archipelago() {
        GeneratorDef g = base("archipelago", Strings.text("worldgen.generator.archipelago.name"),
                Strings.lines("worldgen.generator.archipelago.description"),
                "minecraft:heart_of_the_sea", "#54b4f0", "LAND");
        g.terrain.continentToHeight = Spline.of(-1.0, -28.0, 0.2, -6.0, 0.6, 6.0, 1.0, 30.0);
        g.terrain.baseY = 58;
        g.biomes = defaultBiomes();
        return g;
    }

    private static GeneratorDef superflat() {
        GeneratorDef g = base("superflat", Strings.text("worldgen.generator.superflat.name"),
                Strings.lines("worldgen.generator.superflat.description"),
                "minecraft:bricks", "#c9a06b", "FLAT");
        g.noise.seaLevel = 64;
        g.terrain.flatLayers = new ArrayList<>(List.of(
                "minecraft:bedrock:1", "minecraft:dirt:3", "minecraft:grass_block:1"));
        g.biomes = List.of(plains());
        return g;
    }

    private static GeneratorDef skyIslands() {
        GeneratorDef g = base("sky_islands", Strings.text("worldgen.generator.sky_islands.name"),
                Strings.lines("worldgen.generator.sky_islands.description"),
                "minecraft:white_stained_glass", "#aee0ff", "SKY");
        g.noise.seaLevel = 64;
        g.terrain.platformBlock = "minecraft:grass_block";
        g.terrain.platformRadius = 12;
        g.biomes = List.of(plains());
        return g;
    }

    private static GeneratorDef voidWorld() {
        GeneratorDef g = base("void", Strings.text("worldgen.generator.void.name"),
                Strings.lines("worldgen.generator.void.description"),
                "minecraft:ender_pearl", "#6a6a6a", "VOID");
        g.noise.seaLevel = 64;
        g.biomes = List.of(plains());
        return g;
    }

    private static GeneratorDef base(String id, String name, List<String> description,
                                     String iconKey, String themeColor, String mode) {
        GeneratorDef g = new GeneratorDef();
        g.id = id;
        g.name = name;
        g.description = new ArrayList<>(description);
        g.iconKey = iconKey;
        g.themeColor = themeColor;
        g.createdMillis = System.currentTimeMillis();
        g.terrain.mode = mode;
        return g;
    }

    public static List<CustomBiome> defaultBiomes() {
        List<CustomBiome> biomes = new ArrayList<>();
        biomes.add(ocean());
        biomes.add(beach());
        biomes.add(mountains());
        biomes.add(desert());
        biomes.add(snowy());
        biomes.add(forest());
        biomes.add(plains());
        return biomes;
    }

    private static CustomBiome biome(String id, String display, String icon,
                                     String surface, String subsurface, String underwater,
                                     float temperature, float downfall, boolean precipitation,
                                     BiomeStyle style) {
        CustomBiome b = new CustomBiome();
        b.id = id;
        b.displayName = display;
        b.iconKey = icon;
        b.materials = new BiomeMaterials();
        b.materials.surface = surface;
        b.materials.subsurface = subsurface;
        b.materials.underwaterSurface = underwater;
        b.temperature = temperature;
        b.downfall = downfall;
        b.precipitation = precipitation;
        b.style = style;
        return b;
    }

    private static ClimatePoint.Range range(double min, double max) {
        return new ClimatePoint.Range(min, max);
    }

    private static CustomBiome plains() {
        CustomBiome b = biome("plains", Strings.text("worldgen.biome.plains.name"), "minecraft:grass_block",
                "minecraft:grass_block", "minecraft:dirt", "minecraft:gravel",
                0.7f, 0.4f, true,
                new BiomeStyle(0x91BD59, 0x77AB2F, 0xAEA42A, 0x44AFF5, 0x78A7FF, 0xC0D8FF, 0x050533));
        b.climate.continentalness = range(-0.05, 0.45);
        b.climate.temperature = range(-0.4, 0.3);
        b.climate.humidity = range(-0.05, 0.15);
        return b;
    }

    private static CustomBiome forest() {
        CustomBiome b = biome("forest", Strings.text("worldgen.biome.forest.name"), "minecraft:oak_leaves",
                "minecraft:grass_block", "minecraft:dirt", "minecraft:gravel",
                0.7f, 0.6f, true,
                new BiomeStyle(0x79C05A, 0x59AE30, 0x96A742, 0x3F76E4, 0x79A6FF, 0xC0D8FF, 0x050533));
        b.climate.continentalness = range(-0.05, 0.45);
        b.climate.humidity = range(0.15, 2.0);
        return b;
    }

    private static CustomBiome desert() {
        CustomBiome b = biome("desert", Strings.text("worldgen.biome.desert.name"), "minecraft:sand",
                "minecraft:sand", "minecraft:sandstone", "minecraft:sand",
                2.0f, 0.0f, false,
                new BiomeStyle(0xBFB755, 0xAEA42A, 0xAEA42A, 0x32A598, 0x78A7FF, 0xC9E0FF, 0x050533));
        b.climate.continentalness = range(-0.05, 0.45);
        b.climate.temperature = range(0.3, 2.0);
        b.climate.humidity = range(-2.0, -0.05);
        return b;
    }

    private static CustomBiome mountains() {
        CustomBiome b = biome("mountains", Strings.text("worldgen.biome.mountains.name"), "minecraft:stone",
                "minecraft:stone", "minecraft:stone", "minecraft:gravel",
                0.1f, 0.4f, true,
                new BiomeStyle(0x8AB689, 0x6DA36B, 0x868646, 0x3F76E4, 0x88B7FF, 0xD2E4FF, 0x050533));
        b.climate.continentalness = range(0.45, 2.0);
        return b;
    }

    private static CustomBiome snowy() {
        CustomBiome b = biome("snowy", Strings.text("worldgen.biome.snowy.name"), "minecraft:snow_block",
                "minecraft:snow_block", "minecraft:dirt", "minecraft:gravel",
                -0.5f, 0.4f, true,
                new BiomeStyle(0x80B497, 0x60A17B, 0x868646, 0x3D57D6, 0x9DB9FF, 0xE0ECFF, 0x050533));
        b.temperatureModifier = "FROZEN";
        b.climate.continentalness = range(-0.05, 0.45);
        b.climate.temperature = range(-2.0, -0.4);
        return b;
    }

    private static CustomBiome ocean() {
        CustomBiome b = biome("ocean", Strings.text("worldgen.biome.ocean.name"), "minecraft:prismarine",
                "minecraft:gravel", "minecraft:sand", "minecraft:gravel",
                0.5f, 0.4f, true,
                new BiomeStyle(0x8EB971, 0x71A74D, 0x96A742, 0x3F76E4, 0x78A7FF, 0xC0D8FF, 0x050533));
        b.climate.continentalness = range(-2.0, -0.3);
        return b;
    }

    private static CustomBiome beach() {
        CustomBiome b = biome("beach", Strings.text("worldgen.biome.beach.name"), "minecraft:sandstone",
                "minecraft:sand", "minecraft:sand", "minecraft:sand",
                0.5f, 0.4f, true,
                new BiomeStyle(0x91BD59, 0x77AB2F, 0xAEA42A, 0x3F76E4, 0x78A7FF, 0xC0D8FF, 0x050533));
        b.climate.continentalness = range(-0.3, -0.05);
        return b;
    }
}
