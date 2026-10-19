package com.mythicmc.sandboxmc.util;

import com.mythicmc.sandboxmc.item.MaterialCatalog;
import net.minestom.server.item.Material;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Water and lava exist only as buckets, not block materials, so the picker never listed them. */
class FluidPickerTest {

    @Test
    void theFluidsHaveNoBlockMaterialOfTheirOwn() {
        assertNull(Material.WATER_BUCKET.block(), "a bucket is an item, so it carries no block");
        assertFalse(Material.WATER_BUCKET.isBlock());
    }

    @Test
    void theBucketsAreOfferedInThePicker() {
        assertTrue(Materials.placeable(Material.WATER_BUCKET));
        assertTrue(Materials.placeable(Material.LAVA_BUCKET));
    }

    @Test
    void theBucketsReachThePickerThroughTheCatalog() {
        assertTrue(MaterialCatalog.ALL.contains(Material.WATER_BUCKET));
        assertTrue(MaterialCatalog.ALL.contains(Material.LAVA_BUCKET));
    }

    @Test
    void tileEntitiesAreStillBanned() {
        assertFalse(Materials.placeable(Material.CHEST));
        assertFalse(Materials.placeable(Material.OAK_SIGN));
    }

    @Test
    void ordinaryItemsAreStillHidden() {
        assertFalse(Materials.placeable(Material.DIAMOND));
        assertFalse(Materials.placeable(Material.MILK_BUCKET));
    }
}
