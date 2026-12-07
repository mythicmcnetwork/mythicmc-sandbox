package com.mythicmc.sandboxmc.worldgen.gen;

import com.google.gson.Gson;
import com.mythicmc.sandboxmc.text.Strings;

import java.util.ArrayList;
import java.util.List;

/** Plain mutable Gson data, every leaf defaulted so an older .jgen still loads. */
public final class GeneratorDef {

    static final Gson JSON = new Gson();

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

    /** A deep copy through the stored JSON form, so no nested object is ever shared with the source. */
    public GeneratorDef copy() {
        return JSON.fromJson(JSON.toJson(this), GeneratorDef.class);
    }
}
