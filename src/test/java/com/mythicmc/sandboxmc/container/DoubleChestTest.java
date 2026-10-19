package com.mythicmc.sandboxmc.container;

import net.kyori.adventure.text.Component;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.instance.DynamicChunk;
import net.minestom.server.instance.InstanceContainer;
import net.minestom.server.instance.block.Block;
import net.minestom.server.inventory.Inventory;
import net.minestom.server.inventory.InventoryType;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.world.DimensionType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class DoubleChestTest {
    private static final Component TITLE = Component.text("x");

    @BeforeAll static void init() {
        try { MinecraftServer.init(); } catch (IllegalStateException alreadyInitialized) { }
    }

    @Test void halvesKeepTheirOwnSlotsOnDiskAndOpenAsOneView(@TempDir Path dir) {
        ContainerStore store = new ContainerStore(dir);
        Inventory right = store.open("1,0,0", InventoryType.CHEST_3_ROW, TITLE);
        right.setItemStack(0, ItemStack.of(Material.DIAMOND, 2));
        store.writeBack("1,0,0");
        store.dropOpen("1,0,0");
        Inventory left = store.open("0,0,0", InventoryType.CHEST_3_ROW, TITLE);
        left.setItemStack(26, ItemStack.of(Material.OAK_LOG, 5));
        store.writeBack("0,0,0");
        store.dropOpen("0,0,0");

        String pair = ContainerStore.pairKey("1,0,0", "0,0,0");
        Inventory merged = store.open(pair, InventoryType.CHEST_6_ROW, TITLE);
        assertEquals(Material.DIAMOND, merged.getItemStack(0).material(), "right half fills the top");
        assertEquals(Material.OAK_LOG, merged.getItemStack(53).material(), "left half fills the bottom");
        merged.setItemStack(30, ItemStack.of(Material.STONE, 9));
        store.writeBack(pair);
        store.dropOpen(pair);
        store.save();

        ContainerStore reloaded = new ContainerStore(dir);
        Inventory leftAgain = reloaded.open("0,0,0", InventoryType.CHEST_3_ROW, TITLE);
        assertEquals(Material.STONE, leftAgain.getItemStack(3).material(), "merged slot 30 is left slot 3");
        assertEquals(Material.OAK_LOG, leftAgain.getItemStack(26).material());
        assertEquals(Material.DIAMOND, reloaded.open("1,0,0", InventoryType.CHEST_3_ROW, TITLE).getItemStack(0).material());
    }

    @Test void pairModeIsTheMostRestrictiveHalfAndSettingItSetsBoth(@TempDir Path dir) {
        ContainerStore store = new ContainerStore(dir);
        store.setMode("1,0,0", ChestMode.OPEN);
        store.setMode("0,0,0", ChestMode.REPLICATE);
        String pair = ContainerStore.pairKey("1,0,0", "0,0,0");
        assertEquals(ChestMode.REPLICATE, store.mode(pair));
        store.setMode(pair, ChestMode.OPEN);
        assertEquals(ChestMode.OPEN, store.mode("0,0,0"));
        assertEquals(ChestMode.OPEN, store.mode(pair));
    }

    @Test void matchingHalvesPairRightFirstAndMismatchesStaySingle() {
        var world = new InstanceContainer(java.util.UUID.randomUUID(), DimensionType.OVERWORLD);
        world.setChunkSupplier(DynamicChunk::new);
        world.loadChunk(0, 0).join();
        // Facing north, a left half's partner is the block at +x.
        Block left = Block.CHEST.withProperties(java.util.Map.of("facing", "north", "type", "left"));
        Block right = Block.CHEST.withProperties(java.util.Map.of("facing", "north", "type", "right"));
        world.setBlock(4, 64, 4, left);
        world.setBlock(5, 64, 4, right);
        String expected = ContainerStore.pairKey("5,64,4", "4,64,4");
        assertEquals(expected, Containers.storeKey(world, new BlockVec(4, 64, 4), left));
        assertEquals(expected, Containers.storeKey(world, new BlockVec(5, 64, 4), right));

        world.setBlock(5, 64, 4, Block.TRAPPED_CHEST.withProperties(java.util.Map.of("facing", "north", "type", "right")));
        assertEquals("4,64,4", Containers.storeKey(world, new BlockVec(4, 64, 4), left), "a different chest type never pairs");
        assertEquals("7,64,7", Containers.storeKey(world, new BlockVec(7, 64, 7), Block.BARREL), "barrels never pair");
    }
}
