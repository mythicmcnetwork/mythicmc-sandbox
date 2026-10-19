package com.mythicmc.sandboxmc.worldgen.gen;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GeneratorPersistenceTest {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    @Test
    void roundTripsWithNoFieldLoss() {
        GeneratorDef def = new GeneratorDef();
        def.id = "amplified";
        def.name = "Amplified";
        def.description.add("Tall, jagged terrain");
        def.terrain.mode = "LAND";
        def.terrain.baseY = 80;
        def.terrain.continentToHeight = Spline.of(-1.0, -40.0, 1.0, 120.0);
        def.noise.seaLevel = 70;
        def.noise.continentalness.frequency = 1.0 / 300.0;
        CustomBiome biome = new CustomBiome();
        biome.id = "peaks";
        biome.style.sky = 0xABCDEF;
        biome.style.attributes.put("cloud_color", EnvAttrValue.argb(0x80FFFFFF));
        biome.climate.temperature = new ClimatePoint.Range(-0.5, 0.5);
        def.biomes.add(biome);

        GeneratorDef back = GSON.fromJson(GSON.toJson(def), GeneratorDef.class);
        assertEquals("amplified", back.id);
        assertEquals("Amplified", back.name);
        assertEquals(1, back.description.size());
        assertEquals(80, back.terrain.baseY);
        assertEquals(70, back.noise.seaLevel);
        assertEquals(1.0 / 300.0, back.noise.continentalness.frequency, 1e-12);
        assertEquals(1, back.biomes.size());
        assertEquals("peaks", back.biomes.get(0).id);
        assertEquals(0xABCDEF, back.biomes.get(0).style.sky);
        assertEquals("argb", back.biomes.get(0).style.attributes.get("cloud_color").kind);
        assertEquals(-0.5, back.biomes.get(0).climate.temperature.min, 1e-9);
        assertEquals(120.0, back.terrain.continentToHeight.eval(1.0), 1e-9);
    }

    @Test
    void partialJsonLoadsWithDefaults() {
        String partial = "{ \"id\": \"sparse\", \"terrain\": { \"baseY\": 100 } }";
        GeneratorDef def = GSON.fromJson(partial, GeneratorDef.class);
        assertEquals("sparse", def.id);
        assertEquals(100, def.terrain.baseY);
        assertNotNull(def.dimension, "dimension defaulted");
        assertEquals(-64, def.dimension.minY);
        assertNotNull(def.noise);
        assertEquals(63, def.noise.seaLevel);
        assertNotNull(def.biomes);
        assertTrue(def.biomes.isEmpty());
    }
}
