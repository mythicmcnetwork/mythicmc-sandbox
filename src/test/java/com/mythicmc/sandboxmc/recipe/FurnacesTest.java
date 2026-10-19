package com.mythicmc.sandboxmc.recipe;

import com.mythicmc.sandboxmc.container.ContainerStore;
import net.kyori.adventure.text.Component;
import net.minestom.server.MinecraftServer;
import net.minestom.server.inventory.Inventory;
import net.minestom.server.inventory.InventoryType;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class FurnacesTest {
    @BeforeAll static void initialize() {
        try { MinecraftServer.init(); } catch (IllegalStateException alreadyInitialized) { }
        Furnaces.register(null);
    }

    private static Inventory furnace(InventoryType type, Material input, int amount, Material fuel) {
        var inventory = new Inventory(type, Component.text("f"));
        inventory.setItemStack(0, ItemStack.of(input, amount));
        if (fuel != null) inventory.setItemStack(1, ItemStack.of(fuel));
        return inventory;
    }

    @Test void eachFurnaceCooksAtItsOwnSpeedOnOneFuel() {
        record Case(InventoryType type, String recipe, Material input, Material output, int ticks) {}
        for (var c : new Case[]{new Case(InventoryType.FURNACE, "smelting", Material.RAW_IRON, Material.IRON_INGOT, 200),
                new Case(InventoryType.BLAST_FURNACE, "blasting", Material.RAW_IRON, Material.IRON_INGOT, 100),
                new Case(InventoryType.SMOKER, "smoking", Material.BEEF, Material.COOKED_BEEF, 100)}) {
            var inventory = furnace(c.type(), c.input(), 2, Material.COAL);
            int[] state = new int[5];
            for (int i = 0; i < c.ticks() - 1; i++) Furnaces.step(inventory, c.recipe(), state);
            assertTrue(inventory.getItemStack(2).isAir(), c.recipe() + " not done one tick early");
            Furnaces.step(inventory, c.recipe(), state);
            assertEquals(c.output(), inventory.getItemStack(2).material(), c.recipe());
            assertEquals(1, inventory.getItemStack(0).amount());
            assertTrue(inventory.getItemStack(1).isAir(), "the coal was burnt");
            assertTrue(state[0] > 0, "still lit");
        }
    }

    @Test void noFuelMeansNoProgressAndAFullOutputStops() {
        var unfuelled = furnace(InventoryType.FURNACE, Material.RAW_GOLD, 1, null);
        int[] state = new int[5];
        for (int i = 0; i < 300; i++) Furnaces.step(unfuelled, "smelting", state);
        assertEquals(0, state[0]);
        assertTrue(unfuelled.getItemStack(2).isAir());
        var full = furnace(InventoryType.FURNACE, Material.RAW_GOLD, 1, Material.COAL);
        full.setItemStack(2, ItemStack.of(Material.GOLD_INGOT, 64));
        Furnaces.step(full, "smelting", state = new int[5]);
        assertEquals(Material.COAL, full.getItemStack(1).material(), "no fuel burnt for an output that cannot fit");
    }

    @Test void lavaLeavesItsBucket() {
        var inventory = furnace(InventoryType.FURNACE, Material.COBBLESTONE, 1, Material.LAVA_BUCKET);
        Furnaces.step(inventory, "smelting", new int[5]);
        assertEquals(ItemStack.of(Material.BUCKET), inventory.getItemStack(1));
    }

    @Test void stateIsSavedWithTheItemsAndClearedWhenIdle(@TempDir Path dir) {
        var store = new ContainerStore(dir);
        store.furnaceState("1,2,3", 5, true)[2] = 77;
        store.save();
        var reloaded = new ContainerStore(dir);
        assertEquals(77, reloaded.furnaceState("1,2,3", 5, false)[2]);
        reloaded.clearFurnace("1,2,3");
        assertNull(reloaded.furnaceState("1,2,3", 5, false));
    }

    @Test void aLegacyStashPastTheThreeFurnaceSlotsIsKept(@TempDir Path dir) {
        var store = new ContainerStore(dir);
        var chest = store.open("4,4,4", InventoryType.CHEST_3_ROW, Component.text("c"));
        chest.setItemStack(10, ItemStack.of(Material.EMERALD, 3));
        store.writeBack("4,4,4");
        store.dropOpen("4,4,4");
        var furnace = store.open("4,4,4", InventoryType.FURNACE, Component.text("f"));
        furnace.setItemStack(0, ItemStack.of(Material.RAW_IRON));
        store.writeBack("4,4,4");
        store.dropOpen("4,4,4");
        var asChest = store.open("4,4,4", InventoryType.CHEST_3_ROW, Component.text("c"));
        assertEquals(ItemStack.of(Material.EMERALD, 3), asChest.getItemStack(10));
        assertEquals(Material.RAW_IRON, asChest.getItemStack(0).material());
    }
}
