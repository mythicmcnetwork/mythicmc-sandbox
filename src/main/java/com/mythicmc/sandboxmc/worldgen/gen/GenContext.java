package com.mythicmc.sandboxmc.worldgen.gen;

import com.mythicmc.sandboxmc.worldgen.Noise;
import net.minestom.server.instance.block.Block;
import net.minestom.server.registry.RegistryKey;
import net.minestom.server.world.biome.Biome;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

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
    private final Map<Integer, Noise> bank;
    private final Block defaultBlock;
    private final Block defaultFluid;
    private final Block bedrock;
    private final List<Rule> surfaceRules;
    private final Map<CustomBiome, Materials> materials = new IdentityHashMap<>();
    private Map<String, RegistryKey<Biome>> biomeKeys = Map.of();

    public GenContext(GeneratorDef def, long seed) {
        this.def = def;
        this.seed = seed;
        this.mode = def.terrain == null ? WorldMode.LAND : def.terrain.mode();
        this.bank = buildBank(def.noise, seed);
        this.defaultBlock = def.noise == null ? Block.STONE : def.noise.defaultBlockResolved();
        this.defaultFluid = def.noise == null ? Block.WATER : def.noise.defaultFluidResolved();
        this.bedrock = resolveBedrock(def);
        this.surfaceRules = compileRules(def.surface);
        if (def.biomes != null) {
            for (CustomBiome biome : def.biomes) {
                if (biome != null) {
                    materials.put(biome, Materials.of(biome.materials));
                }
            }
        }
    }

    private static Map<Integer, Noise> buildBank(NoiseConfig noise, long seed) {
        Map<Integer, Noise> bank = new HashMap<>();
        if (noise == null) {
            return bank;
        }
        for (NoiseLayer layer : new NoiseLayer[]{noise.continentalness, noise.erosion, noise.weirdness,
                noise.temperature, noise.humidity, noise.detail}) {
            if (layer != null) {
                bank.computeIfAbsent(layer.seedOffset, off -> new Noise(seed ^ saltFor(off)));
            }
        }
        return bank;
    }

    /** A surface rule with its block resolved once. A rule whose block does not resolve never matches. */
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

    private static List<Rule> compileRules(SurfaceRuleSet set) {
        List<Rule> out = new ArrayList<>();
        if (set == null || set.rules == null) {
            return out;
        }
        for (SurfaceRule rule : set.rules) {
            Block result = rule == null || rule.resultBlock == null ? null : Block.fromKey(rule.resultBlock);
            if (result != null) {
                out.add(new Rule(rule.conditionKind == null ? "" : rule.conditionKind, rule.a, rule.biomeId, result));
            }
        }
        return List.copyOf(out);
    }

    private static long saltFor(int offset) {
        if (offset >= 0 && offset < SALT.length) {
            return SALT[offset];
        }
        return Hashing.mix(offset * 0x9E3779B97F4A7C15L);
    }

    private static Block resolveBedrock(GeneratorDef def) {
        String key = def.surface == null ? null : def.surface.bedrockBlock;
        if (key == null) {
            return Block.BEDROCK;
        }
        Block resolved = Block.fromKey(key);
        return resolved == null ? Block.BEDROCK : resolved;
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
        return def.noise == null ? 63 : def.noise.seaLevel;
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
        this.biomeKeys = keys == null ? Map.of() : keys;
    }

    public double sampleChannel(NoiseLayer layer, int x, int z) {
        if (layer == null) {
            return 0.0;
        }
        Noise noise = bank.get(layer.seedOffset);
        if (noise == null) {
            return 0.0;
        }
        double v = noise.fbm(x * layer.frequency, z * layer.frequency,
                layer.octaves, layer.lacunarity, layer.persistence);
        return v * layer.amplitude;
    }

    public int surfaceHeight(int x, int z) {
        return switch (mode) {
            case LAND -> landHeight(x, z);
            case FLAT -> floorY() + Math.max(1, def.terrain.flatThickness()) - 1;
            case SKY, VOID -> seaLevel();
        };
    }

    private int landHeight(int x, int z) {
        NoiseConfig noise = def.noise;
        TerrainConfig terrain = def.terrain;
        double cont = sampleChannel(noise.continentalness, x, z);
        double erosion = sampleChannel(noise.erosion, x, z);
        double weirdness = sampleChannel(noise.weirdness, x, z);
        double detail = sampleChannel(noise.detail, x, z);
        double splineContinent = terrain.continentToHeight == null ? 0.0 : terrain.continentToHeight.eval(cont);
        double h = RouterMath.height(terrain.baseY, splineContinent,
                erosion, terrain.erosionInfluence,
                weirdness, terrain.weirdnessJaggedness,
                detail, terrain.detailAmplitude);
        double clamped = RouterMath.clamp(h, terrain.minHeight, maxY() - 1);
        return (int) Math.round(clamped);
    }

    public record Column(int height, CustomBiome biome) {
    }

    /**
     * Height and biome sharing the noise samples (the hot loop needs both; separately they sample the channels three
     * times). Must stay identical to new Column(surfaceHeight(x, z), biomeAt(x, z)); the determinism tests rely on
     * it.
     */
    public Column column(int x, int z) {
        if (mode != WorldMode.LAND) {
            return new Column(surfaceHeight(x, z), biomeAt(x, z));
        }
        NoiseConfig noise = def.noise;
        TerrainConfig terrain = def.terrain;
        double cont = sampleChannel(noise.continentalness, x, z);
        double erosion = sampleChannel(noise.erosion, x, z);
        double weirdness = sampleChannel(noise.weirdness, x, z);
        double detail = sampleChannel(noise.detail, x, z);
        double splineContinent = terrain.continentToHeight == null ? 0.0 : terrain.continentToHeight.eval(cont);
        double h = RouterMath.height(terrain.baseY, splineContinent,
                erosion, terrain.erosionInfluence,
                weirdness, terrain.weirdnessJaggedness,
                detail, terrain.detailAmplitude);
        int height = (int) Math.round(RouterMath.clamp(h, terrain.minHeight, maxY() - 1));

        double temperature = sampleChannel(noise.temperature, x, z);
        double humidity = sampleChannel(noise.humidity, x, z);
        double depth = RouterMath.clamp((seaLevel() - height) / 64.0, -2.0, 2.0);
        BiomeSelector.Sample sample = new BiomeSelector.Sample(temperature, humidity, cont, erosion, weirdness, depth);
        return new Column(height, BiomeSelector.select(def.biomes, sample));
    }

    public CustomBiome biomeAt(int x, int z) {
        NoiseConfig noise = def.noise;
        double temperature = sampleChannel(noise.temperature, x, z);
        double humidity = sampleChannel(noise.humidity, x, z);
        double cont = sampleChannel(noise.continentalness, x, z);
        double erosion = sampleChannel(noise.erosion, x, z);
        double weirdness = sampleChannel(noise.weirdness, x, z);
        double depth = RouterMath.clamp((seaLevel() - surfaceHeight(x, z)) / 64.0, -2.0, 2.0);
        BiomeSelector.Sample sample = new BiomeSelector.Sample(temperature, humidity, cont, erosion, weirdness, depth);
        return BiomeSelector.select(def.biomes, sample);
    }

    public int minY() {
        return def.dimension == null ? -64 : def.dimension.minY;
    }

    private int floorY() {
        return minY();
    }

    private int maxY() {
        return def.dimension == null ? 320 : def.dimension.maxY();
    }
}
