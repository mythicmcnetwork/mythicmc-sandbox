package com.mythicmc.sandboxmc.build.tools.security;

import com.mythicmc.sandboxmc.build.tools.CreativeTool;
import net.minestom.server.MinecraftServer;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ToolSignatureTest {

    @BeforeAll static void initialize() {
        try { MinecraftServer.init(); } catch (IllegalStateException alreadyInitialized) { }
    }

    private static ItemStack tool(String data) {
        return ItemStack.of(Material.BLAZE_ROD)
                .withTag(CreativeTool.TOOL_TYPE_TAG, "sphere")
                .withTag(CreativeTool.TOOL_DATA, data);
    }

    @Test void signedToolIsValid() {
        assertEquals(ToolSignature.Validity.VALID_CONFIRMED, ToolSignature.isValid(ToolSignature.signed(tool("{\"radius\":5}"))));
    }

    @Test void plainItemNeedsNoSignature() {
        assertTrue(ToolSignature.isValid(ItemStack.of(Material.STONE)).isValid());
    }

    @Test void unsignedToolIsRefused() {
        assertEquals(ToolSignature.Validity.INVALID_MISSING_SIG, ToolSignature.isValid(tool("{}")));
    }

    @Test void theOldConstantIsRefused() {
        assertFalse(ToolSignature.isValid(tool("{}").withTag(ToolSignature.SIGNATURE, "local")).isValid());
    }

    @Test void editedSettingsBreakTheSignature() {
        ItemStack signed = ToolSignature.signed(tool("{\"radius\":5}"));
        ItemStack forged = signed.withTag(CreativeTool.TOOL_DATA, "{\"radius\":500}");
        assertEquals(ToolSignature.Validity.INVALID_MISMATCH, ToolSignature.isValid(forged));
    }

    @Test void aSignatureDoesNotMoveToAnotherToolType() {
        ItemStack signed = ToolSignature.signed(tool("{}"));
        assertFalse(ToolSignature.isValid(signed.withTag(CreativeTool.TOOL_TYPE_TAG, "fill")).isValid());
    }
}
