package com.mythicmc.sandboxmc.worldgen.gen;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class WorldInstancePersistenceTest {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    @Test
    void roundTripsPreservingGeneratorSeedAndDecorations() {
        WorldInstance world = new WorldInstance();
        world.id = "spawn";
        world.name = "Spawn";
        world.generatorId = "amplified";
        world.seed = 1234567890123L;
        world.borderDiameter = 8000;
        world.createdMillis = 42L;
        world.decorations.add(new WorldInstance.DecorationRef("owner-uuid", "fountain"));
        world.decorations.add(new WorldInstance.DecorationRef("owner-uuid", "statue"));

        WorldInstance back = GSON.fromJson(GSON.toJson(world), WorldInstance.class);
        assertEquals("spawn", back.id);
        assertEquals("amplified", back.generatorId);
        assertEquals(1234567890123L, back.seed);
        assertEquals(8000, back.borderDiameter);
        assertEquals(42L, back.createdMillis);
        assertEquals(2, back.decorations.size());
        assertEquals("owner-uuid", back.decorations.get(0).ownerUuid);
        assertEquals("fountain", back.decorations.get(0).decorationId);
        assertEquals("statue", back.decorations.get(1).decorationId);
    }

    @Test
    void partialJsonLoadsWithDefaults() {
        WorldInstance back = GSON.fromJson("{ \"id\": \"slim\", \"seed\": 7 }", WorldInstance.class);
        assertEquals("slim", back.id);
        assertEquals(7L, back.seed);
        assertEquals("default", back.generatorId);
        assertEquals(25_000, back.borderDiameter);
        assertNotNull(back.decorations);
    }
}
