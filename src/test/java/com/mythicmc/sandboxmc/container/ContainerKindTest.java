package com.mythicmc.sandboxmc.container;

import net.kyori.adventure.text.TranslatableComponent;
import net.minestom.server.MinecraftServer;
import net.minestom.server.instance.block.Block;
import net.minestom.server.inventory.InventoryType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ContainerKindTest {

    @BeforeAll
    static void init() {
        try {
            MinecraftServer.init();
        } catch (IllegalStateException ignored) {
        }
    }

    @Test
    void storageBlocksMapToTheirInventoryType() {
        assertEquals(InventoryType.CHEST_3_ROW, ContainerKind.typeOf(Block.CHEST));
        assertEquals(InventoryType.CHEST_3_ROW, ContainerKind.typeOf(Block.TRAPPED_CHEST));
        assertEquals(InventoryType.CHEST_3_ROW, ContainerKind.typeOf(Block.BARREL));
        assertEquals(InventoryType.HOPPER, ContainerKind.typeOf(Block.HOPPER));
        assertEquals(InventoryType.WINDOW_3X3, ContainerKind.typeOf(Block.DISPENSER));
        assertEquals(InventoryType.WINDOW_3X3, ContainerKind.typeOf(Block.DROPPER));
    }

    @Test
    void everyCopperChestVariantIsAPlainChest() {
        for (Block block : new Block[]{Block.COPPER_CHEST, Block.EXPOSED_COPPER_CHEST,
                Block.WEATHERED_COPPER_CHEST, Block.OXIDIZED_COPPER_CHEST,
                Block.WAXED_COPPER_CHEST, Block.WAXED_EXPOSED_COPPER_CHEST,
                Block.WAXED_WEATHERED_COPPER_CHEST, Block.WAXED_OXIDIZED_COPPER_CHEST}) {
            assertEquals(InventoryType.CHEST_3_ROW, ContainerKind.typeOf(block), block.name());
            assertTrue(ContainerKind.hasLid(block), block.name() + " should animate a lid");
            assertNotNull(ContainerKind.openSound(block), block.name() + " should have an open sound");
            assertNotNull(ContainerKind.closeSound(block), block.name() + " should have a close sound");
            assertEquals("container.chest",
                    ((TranslatableComponent) ContainerKind.vanillaTitle(block)).key(), block.name());
        }
    }

    @Test
    void workStationBlocksAreDisabledSoTheyOpenNothing() {
        // Disabled until Update 1 (see Main): these GUIs lose items, so they must not resolve to a container.
        assertNull(ContainerKind.typeOf(Block.CRAFTING_TABLE));
        assertNull(ContainerKind.typeOf(Block.ANVIL));
        assertNull(ContainerKind.typeOf(Block.BREWING_STAND));
        assertNull(ContainerKind.typeOf(Block.ENCHANTING_TABLE));
        assertNull(ContainerKind.typeOf(Block.SMITHING_TABLE));
    }

    @Test
    void furnaceFamilyOpensItsOwnWindow() {
        assertEquals(InventoryType.FURNACE, ContainerKind.typeOf(Block.FURNACE));
        assertEquals(InventoryType.BLAST_FURNACE, ContainerKind.typeOf(Block.BLAST_FURNACE));
        assertEquals(InventoryType.SMOKER, ContainerKind.typeOf(Block.SMOKER));
    }

    @Test
    void everyShulkerColourIsAContainer() {
        assertEquals(InventoryType.SHULKER_BOX, ContainerKind.typeOf(Block.SHULKER_BOX));
        assertEquals(InventoryType.SHULKER_BOX, ContainerKind.typeOf(Block.RED_SHULKER_BOX));
        assertEquals(InventoryType.SHULKER_BOX, ContainerKind.typeOf(Block.BLACK_SHULKER_BOX));
        assertEquals(InventoryType.SHULKER_BOX, ContainerKind.typeOf(Block.LIME_SHULKER_BOX));
    }

    @Test
    void nonContainersMapToNull() {
        assertNull(ContainerKind.typeOf(Block.STONE));
        assertNull(ContainerKind.typeOf(Block.CRAFTING_TABLE));
        assertNull(ContainerKind.typeOf(Block.AIR));
        assertNull(ContainerKind.typeOf(Block.OAK_PLANKS));
        assertNull(ContainerKind.typeOf(null));
    }

    @Test
    void vanillaTitleIsTheContainerTranslationKey() {
        assertEquals("container.chest", ((TranslatableComponent) ContainerKind.vanillaTitle(Block.CHEST)).key());
        assertEquals("container.barrel", ((TranslatableComponent) ContainerKind.vanillaTitle(Block.BARREL)).key());
        assertEquals("container.hopper", ((TranslatableComponent) ContainerKind.vanillaTitle(Block.HOPPER)).key());
        assertEquals("container.shulkerBox", ((TranslatableComponent) ContainerKind.vanillaTitle(Block.RED_SHULKER_BOX)).key());
    }

    @Test
    void onlyChestsHaveALidAndTheirSoundsAreDerivedConsistently() {
        assertTrue(ContainerKind.hasLid(Block.CHEST));
        assertTrue(ContainerKind.hasLid(Block.TRAPPED_CHEST));
        assertTrue(!ContainerKind.hasLid(Block.BARREL));
        assertTrue(!ContainerKind.hasLid(Block.HOPPER));

        assertNotNull(ContainerKind.openSound(Block.CHEST));
        assertNotNull(ContainerKind.closeSound(Block.CHEST));
        assertNotNull(ContainerKind.openSound(Block.BARREL));
        assertNotNull(ContainerKind.openSound(Block.RED_SHULKER_BOX));
        assertNull(ContainerKind.openSound(Block.FURNACE));
        assertNull(ContainerKind.openSound(Block.DISPENSER));
        assertNull(ContainerKind.closeSound(Block.HOPPER));
    }
}
