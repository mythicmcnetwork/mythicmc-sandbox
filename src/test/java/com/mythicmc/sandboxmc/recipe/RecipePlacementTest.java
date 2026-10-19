package com.mythicmc.sandboxmc.recipe;

import com.mythicmc.sandboxmc.support.ScopeTestPlayer;
import net.kyori.adventure.text.Component;
import net.minestom.server.MinecraftServer;
import net.minestom.server.inventory.Inventory;
import net.minestom.server.inventory.InventoryType;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

class RecipePlacementTest {
    private static final int[] TABLE = {1, 2, 3, 4, 5, 6, 7, 8, 9};

    @BeforeAll static void initialize() {
        try { MinecraftServer.init(); } catch (IllegalStateException alreadyInitialized) { }
    }

    private static VanillaRecipes.Definition recipe(String id) {
        return VanillaRecipes.current().recipes.stream().filter(r -> r.id.equals(id)).findFirst().orElseThrow();
    }
    private static int total(ItemStack[] items, Material material) {
        return Arrays.stream(items).filter(i -> i.material() == material).mapToInt(ItemStack::amount).sum();
    }

    @Test void bookFillsTheGridFromStorageAndMakeAllTakesAStack() {
        var inventory = new ScopeTestPlayer(null).getInventory();
        inventory.setItemStack(0, ItemStack.of(Material.COBBLESTONE, 40));
        var table = new Inventory(InventoryType.CRAFTING, Component.text("t"));
        assertTrue(RecipePlacement.fill(inventory, table, TABLE, "crafting", 3, recipe("furnace"), false));
        assertEquals(8, Arrays.stream(TABLE).filter(s -> table.getItemStack(s).material() == Material.COBBLESTONE).count());
        assertTrue(table.getItemStack(5).isAir(), "the middle stays empty");
        assertEquals(32, inventory.getItemStack(0).amount());
        assertTrue(RecipePlacement.fill(inventory, table, TABLE, "crafting", 3, recipe("furnace"), true));
        assertEquals(5, table.getItemStack(1).amount(), "make-all splits all 40 evenly");
        assertEquals(0, total(Stacks.storage(inventory), Material.COBBLESTONE));
    }

    @Test void missingIngredientsChangeNothing() {
        var inventory = new ScopeTestPlayer(null).getInventory();
        inventory.setItemStack(0, ItemStack.of(Material.COBBLESTONE, 7));
        var table = new Inventory(InventoryType.CRAFTING, Component.text("t"));
        assertFalse(RecipePlacement.fill(inventory, table, TABLE, "crafting", 3, recipe("furnace"), false));
        assertEquals(7, inventory.getItemStack(0).amount());
        assertFalse(RecipePlacement.fill(inventory, table, new int[]{1, 2, 3, 4}, "crafting", 2, recipe("furnace"), false),
                "a 3x3 recipe never fits the 2x2 grid");
    }
}
