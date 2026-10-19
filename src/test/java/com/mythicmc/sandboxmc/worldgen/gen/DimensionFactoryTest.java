package com.mythicmc.sandboxmc.worldgen.gen;

import net.minestom.server.MinecraftServer;
import net.minestom.server.registry.RegistryKey;
import net.minestom.server.world.DimensionType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class DimensionFactoryTest {

    @BeforeAll
    static void init() {
        try {
            MinecraftServer.init();
        } catch (IllegalStateException ignored) {
        }
    }

    @Test
    void buildAndRegisterFromConfig() {
        RegistryKey<DimensionType> key = DimensionFactory.register(new DimensionConfig());
        assertNotNull(key);
    }

    @Test
    void identicalConfigsShareAKey() {
        RegistryKey<DimensionType> a = DimensionFactory.register(new DimensionConfig());
        RegistryKey<DimensionType> b = DimensionFactory.register(new DimensionConfig());
        // Content-addressed: compare by key name, the registry returns a fresh key object per lookup.
        assertEquals(a.name(), b.name());
    }

    @Test
    void changedConfigGetsANewKey() {
        DimensionConfig base = new DimensionConfig();
        RegistryKey<DimensionType> before = DimensionFactory.register(base);
        DimensionConfig taller = new DimensionConfig();
        taller.height = 256;
        taller.logicalHeight = 256;
        assertNotEquals(before.name(), DimensionFactory.register(taller).name());
    }
}
