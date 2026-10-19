package com.mythicmc.sandboxmc.worldgen.gen;

import net.minestom.server.MinecraftServer;
import net.minestom.server.registry.RegistryKey;
import net.minestom.server.world.biome.Biome;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class BiomeFactoryTest {

    @BeforeAll
    static void init() {
        try {
            MinecraftServer.init();
        } catch (IllegalStateException ignored) {
        }
    }

    private static CustomBiome biome(String id) {
        CustomBiome b = new CustomBiome();
        b.id = id;
        b.style = BiomeStyle.vanillaDefault();
        return b;
    }

    @Test
    void registersAKeyForEveryBiome() {
        List<CustomBiome> biomes = List.of(biome("plains"), biome("forest"), biome("desert"));
        Map<String, RegistryKey<Biome>> keys = BiomeFactory.register(biomes);
        assertEquals(3, keys.size());
        assertNotNull(keys.get("plains"));
        assertNotNull(keys.get("forest"));
        assertNotNull(keys.get("desert"));
    }

    @Test
    void identicalStyleAndEffectsShareAKey() {
        RegistryKey<Biome> a = BiomeFactory.keyFor(biome("plains"));
        RegistryKey<Biome> b = BiomeFactory.keyFor(biome("plains"));
        // Content-addressed: compare by key name, the registry returns a fresh key object per lookup.
        assertEquals(a.name(), b.name());
    }

    @Test
    void changingAnEffectChangesTheKey() {
        CustomBiome before = biome("plains");
        RegistryKey<Biome> beforeKey = BiomeFactory.keyFor(before);
        CustomBiome after = biome("plains");
        after.style.sky = 0x123456;
        RegistryKey<Biome> afterKey = BiomeFactory.keyFor(after);
        assertNotEquals(beforeKey.name(), afterKey.name());
    }

    @Test
    void changingABiomeKnobChangesTheKey() {
        CustomBiome before = biome("plains");
        RegistryKey<Biome> beforeKey = BiomeFactory.keyFor(before);
        CustomBiome after = biome("plains");
        after.temperature = 1.5f;
        assertNotEquals(beforeKey.name(), BiomeFactory.keyFor(after).name());
    }
}
