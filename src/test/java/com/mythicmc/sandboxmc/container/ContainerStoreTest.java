package com.mythicmc.sandboxmc.container;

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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ContainerStoreTest {

    private static final Component TITLE = Component.text("x");

    @BeforeAll
    static void init() {
        try {
            MinecraftServer.init();
        } catch (IllegalStateException ignored) {
        }
    }

    @Test
    void modeAndItemsSurviveSaveAndReload(@TempDir Path dir) {
        ContainerStore store = new ContainerStore(dir);
        String pos = "3,4,5";
        store.setMode(pos, ChestMode.REPLICATE);
        Inventory inv = store.open(pos, InventoryType.CHEST_3_ROW, TITLE);
        inv.setItemStack(0, ItemStack.of(Material.DIAMOND, 7));
        inv.setItemStack(26, ItemStack.of(Material.OAK_LOG, 3));
        store.writeBack(pos);
        store.save();

        ContainerStore reloaded = new ContainerStore(dir);
        assertEquals(ChestMode.REPLICATE, reloaded.mode(pos));
        Inventory back = reloaded.open(pos, InventoryType.CHEST_3_ROW, TITLE);
        assertEquals(Material.DIAMOND, back.getItemStack(0).material());
        assertEquals(7, back.getItemStack(0).amount());
        assertEquals(Material.OAK_LOG, back.getItemStack(26).material());
        assertEquals(3, back.getItemStack(26).amount());
    }

    @Test
    void unconfiguredContainerDefaultsToClosedAndEmpty(@TempDir Path dir) {
        ContainerStore store = new ContainerStore(dir);
        assertEquals(ChestMode.CLOSED, store.mode("9,9,9"));
        Inventory inv = store.open("9,9,9", InventoryType.CHEST_3_ROW, TITLE);
        for (int i = 0; i < inv.getSize(); i++) {
            assertTrue(inv.getItemStack(i).isAir(), "fresh container slot " + i + " should be empty");
        }
    }

    @Test
    void replicateSnapshotDoesNotDepleteTheSource(@TempDir Path dir) {
        ContainerStore store = new ContainerStore(dir);
        String pos = "1,1,1";
        Inventory source = store.open(pos, InventoryType.CHEST_3_ROW, TITLE);
        source.setItemStack(0, ItemStack.of(Material.EMERALD, 5));
        store.writeBack(pos);

        Inventory copy = store.snapshot(pos, InventoryType.CHEST_3_ROW, TITLE);
        assertEquals(Material.EMERALD, copy.getItemStack(0).material());
        copy.setItemStack(0, ItemStack.AIR);
        store.save();

        ContainerStore reloaded = new ContainerStore(dir);
        Inventory back = reloaded.open(pos, InventoryType.CHEST_3_ROW, TITLE);
        assertEquals(Material.EMERALD, back.getItemStack(0).material(), "source must survive a snapshot take");
        assertEquals(5, back.getItemStack(0).amount());
    }
}
