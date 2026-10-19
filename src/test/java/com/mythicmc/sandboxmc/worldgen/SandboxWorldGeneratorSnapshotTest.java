package com.mythicmc.sandboxmc.worldgen;

import com.mythicmc.sandboxmc.worldgen.gen.BuiltinGenerators;
import com.mythicmc.sandboxmc.worldgen.gen.GeneratorDef;
import com.mythicmc.sandboxmc.worldgen.gen.WorldInstance;
import net.minestom.server.MinecraftServer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;

/** A live world must not share the stored generator the menus edit, or chunk workers race the edit. */
class SandboxWorldGeneratorSnapshotTest {

    @BeforeAll
    static void init() {
        try {
            MinecraftServer.init();
        } catch (IllegalStateException ignored) {
            // already initialised by another test in this JVM
        }
    }

    @Test
    void editingTheStoredGeneratorLeavesALiveWorldUntouched(@TempDir Path dir) {
        GeneratorDef stored = BuiltinGenerators.classic();
        WorldInstance world = new WorldInstance();
        world.id = "snapshot";
        world.name = "Snapshot";
        world.generatorId = stored.id;
        world.seed = 7L;

        SandboxWorld live = SandboxWorld.create(world, stored, new DecorationSet(List.of()), dir);
        int biomes = live.generator().biomes.size();
        int features = live.generator().features.size();
        int baseY = live.generator().terrain.baseY;

        stored.biomes.clear();
        stored.features.clear();
        stored.terrain.baseY = baseY + 40;

        assertNotSame(stored, live.generator());
        assertNotSame(stored.terrain, live.generator().terrain);
        assertEquals(biomes, live.generator().biomes.size());
        assertEquals(features, live.generator().features.size());
        assertEquals(baseY, live.generator().terrain.baseY);
        live.dispose();
    }
}
