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

    private BiomeFactory() {
    }

    public static int version() {
        return VERSION.get();
    }

    public static Map<String, RegistryKey<Biome>> register(List<CustomBiome> biomes) {
        Map<String, RegistryKey<Biome>> out = new LinkedHashMap<>();
        if (biomes == null) {
            return out;
        }
        for (CustomBiome biome : biomes) {
            if (biome == null || biome.id == null) {
                continue;
            }
            out.put(biome.id, keyFor(biome));
        }
        return out;
    }

    public static synchronized RegistryKey<Biome> keyFor(CustomBiome biome) {
        String id = "sandbox:b_" + biome.id + "_" + Integer.toHexString(Hashing.hashString(token(biome)));
        var registry = MinecraftServer.getBiomeRegistry();
        // The biome registry is the dedup source of truth: Minestom forbids registering a key twice, and after a
        // registry rebuild the lookup misses so the biome re-registers into the live registry.
        RegistryKey<Biome> existing = registry.getKey(Key.key(id));
        if (existing != null) {
            return existing;
        }
        RegistryKey<Biome> key = registry.register(id, build(biome));
        VERSION.incrementAndGet(); // every connected client's registry is now one biome out of date
        return key;
    }

    private static Biome build(CustomBiome biome) {
        Biome.Builder builder = Biome.builder()
                .temperature(biome.temperature)
                .downfall(biome.downfall)
                .precipitation(biome.precipitation)
                .temperatureModifier(temperatureModifier(biome.temperatureModifier));
        EnvAttrs.applyToBiome(builder, biome.style == null ? BiomeStyle.vanillaDefault() : biome.style);
        return builder.build();
    }

    private static Biome.TemperatureModifier temperatureModifier(String name) {
        if (name == null) {
            return Biome.TemperatureModifier.NONE;
        }
        try {
            return Biome.TemperatureModifier.valueOf(name.toUpperCase());
        } catch (IllegalArgumentException e) {
            return Biome.TemperatureModifier.NONE;
        }
    }

    private static String token(CustomBiome biome) {
        BiomeStyle style = biome.style == null ? BiomeStyle.vanillaDefault() : biome.style;
        return biome.temperature + "," + biome.downfall + "," + biome.precipitation + ","
                + biome.temperatureModifier + "|" + style.token();
    }
}
