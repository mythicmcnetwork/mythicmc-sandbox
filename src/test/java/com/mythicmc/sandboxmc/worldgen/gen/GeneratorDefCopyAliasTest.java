package com.mythicmc.sandboxmc.worldgen.gen;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * {@link GeneratorDef#copy()} aliases {@code noise} and {@code terrain} by reference, so editing a generator created
 * from the live default ({@code store.defaultGenerator().copy()}) rewrote the default too. The copy must be independent.
 */
class GeneratorDefCopyAliasTest {

    @Test
    void editingACopyDoesNotMutateItsSourceTerrainOrNoise() {
        GeneratorDef def = new GeneratorDef();
        def.id = "default";
        def.terrain.mode = "LAND";
        def.terrain.baseY = 63;
        def.noise.seaLevel = 63;

        GeneratorDef created = def.copy();
        created.id = "islands";

        created.terrain.mode = "FLOATING";
        created.terrain.baseY = 200;
        created.noise.seaLevel = 100;

        assertEquals("LAND", def.terrain.mode, "editing the copy's terrain corrupted the default generator");
        assertEquals(63, def.terrain.baseY, "editing the copy's terrain corrupted the default generator");
        assertEquals(63, def.noise.seaLevel, "editing the copy's noise corrupted the default generator");
    }
}
