package com.mythicmc.sandboxmc.container;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ChestModeTest {

    @Test
    void knownNamesRoundTrip() {
        for (ChestMode mode : ChestMode.values()) {
            assertEquals(mode, ChestMode.fromName(mode.name()));
        }
    }

    @Test
    void unknownOrMissingDefaultsToClosed() {
        assertEquals(ChestMode.CLOSED, ChestMode.fromName(null));
        assertEquals(ChestMode.CLOSED, ChestMode.fromName(""));
        assertEquals(ChestMode.CLOSED, ChestMode.fromName("open")); // case-sensitive: lowercase is not a constant
        assertEquals(ChestMode.CLOSED, ChestMode.fromName("LEGACY_MODE"));
    }
}
