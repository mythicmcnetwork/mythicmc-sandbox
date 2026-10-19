package com.mythicmc.sandboxmc.menu;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ColorEditorTest {

    @Test
    void hexRoundTrips() {
        for (int rgb : new int[] {0x000000, 0xFFFFFF, 0x91BD59, 0xED4FF5, 0x010203}) {
            assertEquals(rgb, ColorEditorMenu.parseHex(ColorEditorMenu.hex(rgb)));
        }
    }

    @Test
    void hexIsUppercaseSixDigits() {
        assertEquals("#0091BD", ColorEditorMenu.hex(0x0091BD));
        assertEquals("#000000", ColorEditorMenu.hex(0));
    }

    @Test
    void parsesEveryAuthoredForm() {
        assertEquals(0xED4FF5, ColorEditorMenu.parseHex("#ED4FF5"));
        assertEquals(0xED4FF5, ColorEditorMenu.parseHex("ED4FF5"));
        assertEquals(0xED4FF5, ColorEditorMenu.parseHex("&#ED4FF5"));
        assertEquals(0xED4FF5, ColorEditorMenu.parseHex("  #ed4ff5  "));
    }

    @Test
    void rejectsBadInput() {
        assertThrows(IllegalArgumentException.class, () -> ColorEditorMenu.parseHex(null));
        assertThrows(IllegalArgumentException.class, () -> ColorEditorMenu.parseHex("#FFF"));
        assertThrows(IllegalArgumentException.class, () -> ColorEditorMenu.parseHex("nothex!"));
    }
}
