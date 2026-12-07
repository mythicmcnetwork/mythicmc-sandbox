package com.mythicmc.sandboxmc.worldgen.gen;

import net.kyori.adventure.key.Key;
import net.minestom.server.MinecraftServer;
import net.minestom.server.registry.RegistryKey;
import net.minestom.server.world.biome.Biome;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Keys are content-addressed (sandbox:b_<id>_<hash>), so identical style and effects share one registered biome.
 * Gotcha: the registry is sent at login, so a colour edit shows for players who join after it.
 */
public final class BiomeFactory {

    /**
     * Bumped on every actual registration. The biome registry only reaches a client during configuration, so a chunk
     * whose palette references a newer biome disconnects it ("Network protocol error"); comparing against the value
     * seen at login detects a stale registry. See BiomeRegistrySync.
     */
    private static final AtomicInteger VERSION = new AtomicInteger();

    /** Exactly the fields the registered biome is built from, hashed into its key. */
    private record Content(float temperature, float downfall, boolean precipitation, String temperatureModifier,
                           BiomeStyle style) {
    }

    private BiomeFactory() {
    }

    public static int version() {
        return VERSION.get();
    }

    public static Map<String, RegistryKey<Biome>> register(List<CustomBiome> biomes) {
        Map<String, RegistryKey<Biome>> out = new LinkedHashMap<>();
        for (CustomBiome biome : biomes) {
            if (biome != null && biome.id != null) {
                out.put(biome.id, keyFor(biome));
            }
        }
        return out;
    }

    public static synchronized RegistryKey<Biome> keyFor(CustomBiome biome) {
        BiomeStyle style = biome.style == null ? BiomeStyle.vanillaDefault() : biome.style;
        Content content = new Content(biome.temperature, biome.downfall, biome.precipitation,
                biome.temperatureModifier, style);
        String id = "sandbox:b_" + biome.id + "_"
                + Integer.toHexString(Hashing.hashString(GeneratorDef.JSON.toJson(content)));
        var registry = MinecraftServer.getBiomeRegistry();
        // The biome registry is the dedup source of truth: Minestom forbids registering a key twice, and after a
        // registry rebuild the lookup misses so the biome re-registers into the live registry.
        RegistryKey<Biome> existing = registry.getKey(Key.key(id));
        if (existing != null) {
            return existing;
        }
        Biome.Builder builder = Biome.builder()
                .temperature(biome.temperature)
                .downfall(biome.downfall)
                .precipitation(biome.precipitation)
                .temperatureModifier(GenContext.enumOr(Biome.TemperatureModifier.class, biome.temperatureModifier,
                        Biome.TemperatureModifier.NONE));
        EnvAttrs.applyToBiome(builder, style);
        RegistryKey<Biome> key = registry.register(id, builder.build());
        VERSION.incrementAndGet(); // every connected client's registry is now one biome out of date
        return key;
    }
}
