package com.mythicmc.sandboxmc.plot;

import net.minestom.server.MinecraftServer;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Held items belong to the player and the plot together: two plots must not see each other's items. */
class PlotInventoriesTest {

    private static final int SIZE = 46; // a player inventory

    @BeforeAll
    static void init() {
        try {
            MinecraftServer.init(); // ItemStack needs the material registry
        } catch (IllegalStateException ignored) {
        }
    }

    @Test
    void itemsDoNotCrossFromOnePlotToAnother(@TempDir Path dir) {
        PlotInventories store = new PlotInventories(dir);
        UUID player = UUID.randomUUID();
        UUID owner = UUID.randomUUID();
        PlotId first = PlotId.house(owner, 1);
        PlotId second = PlotId.house(owner, 2);

        ItemStack[] items = new ItemStack[SIZE];
        java.util.Arrays.fill(items, ItemStack.AIR);
        items[0] = ItemStack.of(Material.DIAMOND_PICKAXE);
        store.write(player, first, items);

        assertEquals(Material.DIAMOND_PICKAXE, store.read(player, first, SIZE)[0].material(),
                "the plot they banked it in gives it back");
        // Regression: the same player's second sandbox must not see the first plot's pickaxe.
        assertTrue(store.read(player, second, SIZE)[0].isAir(),
                "a plot they have never been to starts empty");
    }

    @Test
    void aPlotInventorySurvivesTheSession(@TempDir Path dir) {
        UUID player = UUID.randomUUID();
        PlotId plot = PlotId.house(UUID.randomUUID(), 3);

        ItemStack[] items = new ItemStack[SIZE];
        java.util.Arrays.fill(items, ItemStack.AIR);
        items[4] = ItemStack.of(Material.OAK_LOG).withAmount(17);

        PlotInventories writer = new PlotInventories(dir);
        writer.write(player, plot, items);
        writer.flush(player);

        // Fresh store, as after a restart: only the file carries this across.
        PlotInventories reader = new PlotInventories(dir);
        reader.load(player);
        ItemStack restored = reader.read(player, plot, SIZE)[4];
        assertEquals(Material.OAK_LOG, restored.material());
        assertEquals(17, restored.amount(), "stack size round-trips through the item NBT");
    }

    @Test
    void plotKeysAreDistinctPerOwnerAndSlot() {
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        assertEquals(PlotId.house(a, 1).key(), PlotId.house(a, 1).key());
        assertTrue(!PlotId.house(a, 1).key().equals(PlotId.house(a, 2).key()), "slots differ");
        assertTrue(!PlotId.house(a, 1).key().equals(PlotId.house(b, 1).key()), "owners differ");
        assertTrue(!PlotId.OUTSIDE.isPlot(), "outside a plot is still a scope, but not a plot");
    }
}
