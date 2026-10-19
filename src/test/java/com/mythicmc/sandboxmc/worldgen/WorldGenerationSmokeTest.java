package com.mythicmc.sandboxmc.worldgen;

import com.mythicmc.sandboxmc.worldgen.gen.BuiltinGenerators;
import com.mythicmc.sandboxmc.worldgen.gen.GeneratorDef;
import com.mythicmc.sandboxmc.worldgen.gen.WorldInstance;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.instance.InstanceContainer;
import net.minestom.server.instance.block.Block;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class WorldGenerationSmokeTest {

    @BeforeAll
    static void init() {
        try {
            MinecraftServer.init();
        } catch (IllegalStateException ignored) {
        }
    }

    @Test
    void landWorldGeneratesSolidTerrain(@TempDir Path dir) throws Exception {
        GeneratorDef gen = BuiltinGenerators.classic();
        WorldInstance world = new WorldInstance();
        world.id = "smoke";
        world.name = "Smoke";
        world.generatorId = gen.id;
        world.seed = 4242L;

        SandboxWorld w = SandboxWorld.create(world, gen, new DecorationSet(List.of()), dir);
        InstanceContainer instance = w.instance();
        instance.loadChunk(0, 0).get(30, TimeUnit.SECONDS);

        Pos spawn = w.spawnPoint();
        Block surface = instance.getBlock(0, spawn.blockY() - 1, 0);
        assertNotNull(surface);
        assertFalse(surface.isAir(), "surface block under spawn should be solid, got " + surface.key());

        Block floor = instance.getBlock(0, gen.dimension.minY, 0);
        assertFalse(floor.isAir(), "world floor should not be air");
    }
}
