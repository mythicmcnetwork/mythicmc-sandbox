package com.mythicmc.sandboxmc.worldgen.gen;

import com.mythicmc.sandboxmc.build.support.EnumQuery;
import com.mythicmc.sandboxmc.worldgen.Noise;
import net.minestom.server.instance.block.Block;
import net.minestom.server.registry.RegistryKey;
import net.minestom.server.world.biome.Biome;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Pure: built once from a GeneratorDef and a seed with no world state, so a chunk regenerates identically and a
 * reseed re-scatters the same terrain. The noise bank holds one Noise per distinct seedOffset, seeded worldSeed ^
 * salt(offset). Biome keys default to empty so determinism queries need no registration.
 */
public final class GenContext {

    // Distinct salts so noises with different offsets are independent; offsets past the table mix on the fly.
    private static final long[] SALT = {
            0x0L,
            0x9E3779B97F4A7C15L,
            0xC2B2AE3D27D4EB4FL,
            0x165667B19E3779F9L,
            0xD6E8FEB86659FD93L,
            0xA0761D6478BD642FL,
            0xE7037ED1A0B428DBL,
            0x8EBC6AF09C88C6E3L,
    };

    private final GeneratorDef def;
    private final long seed;
    private final WorldMode mode;
    private final Map<Integer, Noise> bank = new HashMap<>();
    private final Block defaultBlock;
    private final Block defaultFluid;
    private final Block bedrock;
    private final List<Rule> surfaceRules;
    private final Map<CustomBiome, Materials> materials = new IdentityHashMap<>();
    private Map<String, RegistryKey<Biome>> biomeKeys = Map.of();

    public GenContext(GeneratorDef def, long seed) {
        this.def = def;
        this.seed = seed;
        this.mode = def.terrain.mode();
        NoiseConfig noise = def.noise;
        for (NoiseLayer layer : List.of(noise.continentalness, noise.erosion, noise.weirdness,
                noise.temperature, noise.humidity, noise.detail)) {
            bank.computeIfAbsent(layer.seedOffset, off -> new Noise(seed ^ saltFor(off)));
        }
        this.defaultBlock = noise.defaultBlockResolved();
        this.defaultFluid = noise.defaultFluidResolved();
        this.bedrock = block(def.surface.bedrockBlock, Block.BEDROCK);
        // A rule whose block does not resolve never matches, so it is dropped here.
        this.surfaceRules = def.surface.rules.stream()
                .filter(rule -> rule != null && rule.resultBlock != null && Block.fromKey(rule.resultBlock) != null)
                .map(rule -> new Rule(Objects.requireNonNullElse(rule.conditionKind, ""), rule.a, rule.biomeId,
                        Block.fromKey(rule.resultBlock)))
                .toList();
        for (CustomBiome biome : def.biomes) {
            if (biome != null) {
                materials.put(biome, Materials.of(biome.materials));
            }
        }
    }

    /** A stored block key, or the fallback when it is missing or names no block. */
    static Block block(String key, Block fallback) {
        Block resolved = key == null ? null : Block.fromKey(key);
        return resolved == null ? fallback : resolved;
    }

    /** A stored enum name (any case), or the fallback when it is missing or unknown. */
    public static <E extends Enum<E>> E enumOr(Class<E> type, String name, E fallback) {
        return Objects.requireNonNullElse(EnumQuery.byKey(type, name), fallback);
    }

    /** A surface rule with its block resolved once. */
    public record Rule(String kind, double a, String biomeId, Block result) {
    }

    /** A biome's surface blocks, resolved once instead of per column. */
    public record Materials(Block surface, Block subsurface, Block underwater, int subsurfaceDepth) {
        static Materials of(BiomeMaterials m) {
            BiomeMaterials src = m == null ? new BiomeMaterials() : m;
            return new Materials(src.surfaceBlock(), src.subsurfaceBlock(), src.underwaterSurfaceBlock(),
                    Math.max(1, src.subsurfaceDepth));
        }
    }

    private static long saltFor(int offset) {
        if (offset >= 0 && offset < SALT.length) {
            return SALT[offset];
        }
        return Hashing.mix(offset * 0x9E3779B97F4A7C15L);
    }

    public GeneratorDef def() {
        return def;
    }

    public long seed() {
        return seed;
    }

    public WorldMode mode() {
        return mode;
    }

    public int seaLevel() {
        return def.noise.seaLevel;
    }

    public Block defaultBlock() {
        return defaultBlock;
    }

    public Block defaultFluid() {
        return defaultFluid;
    }

    public Block bedrock() {
        return bedrock;
    }

    public List<Rule> surfaceRules() {
        return surfaceRules;
    }

    /** The fallback plains biome is a fresh object per call, so it resolves on the spot. */
    public Materials materials(CustomBiome biome) {
        Materials m = materials.get(biome);
        return m != null ? m : Materials.of(biome.materials);
    }

    public Map<String, RegistryKey<Biome>> biomeKeys() {
        return biomeKeys;
    }

    public void setBiomeKeys(Map<String, RegistryKey<Biome>> keys) {
        this.biomeKeys = keys;
    }

    public double sampleChannel(NoiseLayer layer, int x, int z) {
        Noise noise = bank.get(layer.seedOffset);
        return noise.fbm(x * layer.frequency, z * layer.frequency, layer.octaves, layer.lacunarity, layer.persistence)
                * layer.amplitude;
    }

    public int surfaceHeight(int x, int z) {
        return switch (mode) {
            case LAND -> column(x, z).height();
            case FLAT -> minY() + Math.max(1, def.terrain.flatThickness()) - 1;
            case SKY, VOID -> seaLevel();
        };
    }

    public record Column(int height, CustomBiome biome) {
    }

    /** Height and biome sharing the noise samples: the hot loop needs both, and each channel is sampled once. */
    public Column column(int x, int z) {
        NoiseConfig noise = def.noise;
        double cont = sampleChannel(noise.continentalness, x, z);
        double erosion = sampleChannel(noise.erosion, x, z);
        double weirdness = sampleChannel(noise.weirdness, x, z);
        int height;
        if (mode == WorldMode.LAND) {
            TerrainConfig terrain = def.terrain;
            double spline = terrain.continentToHeight == null ? 0.0 : terrain.continentToHeight.eval(cont);
            double h = terrain.baseY + spline
                    + terrain.erosionInfluence * erosion
                    + terrain.weirdnessJaggedness * Math.abs(weirdness) // the weirdness term always lifts
                    + terrain.detailAmplitude * sampleChannel(noise.detail, x, z);
            height = (int) Math.round(clamp(h, terrain.minHeight, def.dimension.maxY() - 1));
        } else {
            height = surfaceHeight(x, z);
        }
        double depth = clamp((seaLevel() - height) / 64.0, -2.0, 2.0);
        BiomeSelector.Sample sample = new BiomeSelector.Sample(sampleChannel(noise.temperature, x, z),
                sampleChannel(noise.humidity, x, z), cont, erosion, weirdness, depth);
        return new Column(height, BiomeSelector.select(def.biomes, sample));
    }

    public CustomBiome biomeAt(int x, int z) {
        return column(x, z).biome();
    }

    public int minY() {
        return def.dimension.minY;
    }

    private static double clamp(double v, double lo, double hi) {
        return v < lo ? lo : Math.min(v, hi);
    }
}
