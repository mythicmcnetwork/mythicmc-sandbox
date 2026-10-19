package com.mythicmc.sandboxmc.worldgen.gen;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class BiomeSelectorTest {

    private static CustomBiome biome(String id, double tMin, double tMax) {
        CustomBiome b = new CustomBiome();
        b.id = id;
        b.climate = new ClimatePoint();
        b.climate.temperature = new ClimatePoint.Range(tMin, tMax);
        return b;
    }

    @Test
    void bracketingBiomeWins() {
        CustomBiome cold = biome("cold", -1.0, -0.2);
        CustomBiome warm = biome("warm", 0.2, 1.0);
        List<CustomBiome> biomes = List.of(cold, warm);
        BiomeSelector.Sample warmSample = new BiomeSelector.Sample(0.5, 0, 0, 0, 0, 0);
        assertEquals("warm", BiomeSelector.select(biomes, warmSample).id);
        BiomeSelector.Sample coldSample = new BiomeSelector.Sample(-0.6, 0, 0, 0, 0, 0);
        assertEquals("cold", BiomeSelector.select(biomes, coldSample).id);
    }

    @Test
    void emptyListFallsBackWithoutThrowing() {
        BiomeSelector.Sample sample = new BiomeSelector.Sample(0, 0, 0, 0, 0, 0);
        CustomBiome fallback = assertDoesNotThrow(() -> BiomeSelector.select(List.of(), sample));
        assertNotNull(fallback);
        assertEquals("plains", fallback.id);
        assertNotNull(assertDoesNotThrow(() -> BiomeSelector.select(null, sample)));
    }

    @Test
    void nearestEdgeWinsWhenOutsideAll() {
        CustomBiome cold = biome("cold", -1.0, -0.5);
        CustomBiome warm = biome("warm", 0.5, 1.0);
        BiomeSelector.Sample sample = new BiomeSelector.Sample(0.1, 0, 0, 0, 0, 0);
        assertEquals("warm", BiomeSelector.select(List.of(cold, warm), sample).id);
    }
}
