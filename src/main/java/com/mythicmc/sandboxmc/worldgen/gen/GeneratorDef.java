package com.mythicmc.sandboxmc.worldgen.gen;

import com.mythicmc.sandboxmc.text.Strings;

import java.util.ArrayList;
import java.util.List;

public final class GeneratorDef {

    public String id = "default";
    public String name = Strings.text("worldgen.generator.fallback.name");
    public List<String> description = new ArrayList<>();
    public String iconKey = "minecraft:grass_block";
    public String themeColor = "#ed4ff5";
    public int schemaVersion = 1;
    public long createdMillis;

    public DimensionConfig dimension = new DimensionConfig();
    public NoiseConfig noise = new NoiseConfig();
    public TerrainConfig terrain = new TerrainConfig();
    public List<CustomBiome> biomes = new ArrayList<>();
    public SurfaceRuleSet surface = new SurfaceRuleSet();
    public List<FeatureDef> features = new ArrayList<>();

    public GeneratorDef() {
    }

    public GeneratorDef copy() {
        GeneratorDef g = new GeneratorDef();
        g.id = id;
        g.name = name;
        g.description = new ArrayList<>(description);
        g.iconKey = iconKey;
        g.themeColor = themeColor;
        g.schemaVersion = schemaVersion;
        g.createdMillis = createdMillis;
        g.dimension = dimension == null ? new DimensionConfig() : dimension.copy();
        // Deep copies like every sibling: aliasing these let a generator created from the default share its noise and
        // terrain objects, so editing one rewrote the default in memory and on disk.
        g.noise = noise == null ? new NoiseConfig() : noise.copy();
        g.terrain = terrain == null ? new TerrainConfig() : terrain.copy();
        g.surface = surface == null ? new SurfaceRuleSet() : surface.copy();
        g.biomes = new ArrayList<>();
        for (CustomBiome b : biomes) {
            g.biomes.add(b == null ? null : b.copy());
        }
        for (FeatureDef f : features) {
            g.features.add(f == null ? null : f.copy());
        }
        return g;
    }
}
