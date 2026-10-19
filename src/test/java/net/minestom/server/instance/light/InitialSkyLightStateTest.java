package net.minestom.server.instance.light;

import net.minestom.server.MinecraftServer;
import net.minestom.server.instance.palette.Palette;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

class InitialSkyLightStateTest {
    @BeforeAll
    static void initialize() {
        try { MinecraftServer.init(); } catch (IllegalStateException alreadyInitialized) { }
    }

    @Test
    void capturesActualCalculatedFlagRatherThanInferringFromBytes() {
        Light calculated = Light.sky();
        calculated.calculateInternal(Palette.blocks(), 0, 0, 0, new int[256], 15,
                (x, y, z) -> null);
        assertTrue(InitialSkyLightState.captureFullyLit(calculated));

        Light loadedBytes = Light.sky();
        loadedBytes.set(calculated.array().clone());
        assertArrayEquals(calculated.array(), loadedBytes.array());
        assertFalse(InitialSkyLightState.captureFullyLit(loadedBytes));

        Light restored = Light.sky();
        InitialSkyLightState.restore(restored, calculated.array(),
                InitialSkyLightState.captureFullyLit(calculated));
        assertTrue(InitialSkyLightState.captureFullyLit(restored));
        assertArrayEquals(calculated.array(), restored.array());
        assertFalse(restored.requiresUpdate());
        assertTrue(restored.requiresSend());
        assertFalse(restored.requiresSend());
    }

    @Test
    void restoresFalseOverTrueAndRetainsOrdinarySetBehavior() {
        Light light = Light.sky();
        byte[] bytes = new byte[2048];
        Arrays.fill(bytes, (byte) 0xff);
        InitialSkyLightState.restore(light, bytes, true);
        light.set(new byte[2048]);
        assertTrue(InitialSkyLightState.captureFullyLit(light), "ordinary set must not alter the flag");
        InitialSkyLightState.restore(light, bytes, false);
        assertFalse(InitialSkyLightState.captureFullyLit(light));
        assertEquals(15, light.getLevel(0, 0, 0));
    }

    @Test
    void restorationOwnsBytesIndependentlyOfCallerAndOtherRecipients() {
        byte[] bytes = new byte[2048];
        bytes[0] = 0x43;
        Light first = Light.sky();
        Light second = Light.sky();
        InitialSkyLightState.restore(first, bytes, false);
        InitialSkyLightState.restore(second, bytes, false);
        bytes[0] = 0;
        assertEquals(3, first.getLevel(0, 0, 0));
        assertEquals(4, first.getLevel(1, 0, 0));
        first.array()[0] = 0;
        assertEquals(3, second.getLevel(0, 0, 0));
    }

    @Test
    void rejectsUnsettledCaptureAndNonSkyLights() {
        Light light = Light.sky();
        light.invalidate();
        assertThrows(IllegalStateException.class, () -> InitialSkyLightState.captureFullyLit(light));
        assertThrows(IllegalArgumentException.class, () -> InitialSkyLightState.captureFullyLit(Light.block()));
        assertThrows(IllegalArgumentException.class, () -> InitialSkyLightState.restore(Light.block(), new byte[0], false));
        assertThrows(IllegalArgumentException.class, () -> InitialSkyLightState.captureFullyLit(null));
        assertThrows(NullPointerException.class, () -> InitialSkyLightState.restore(light, null, true));
        assertTrue(light.requiresUpdate(), "invalid restore must leave state unchanged");
    }
}
