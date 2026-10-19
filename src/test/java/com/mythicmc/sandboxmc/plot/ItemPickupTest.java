package com.mythicmc.sandboxmc.plot;

import com.mythicmc.sandboxmc.support.ScopeTestPlayer;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.ItemEntity;
import net.minestom.server.event.EventDispatcher;
import net.minestom.server.event.item.PickupItemEvent;
import net.minestom.server.instance.InstanceContainer;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.world.DimensionType;
import org.junit.jupiter.api.*;

import static org.junit.jupiter.api.Assertions.*;

class ItemPickupTest {
    private InstanceContainer world;

    @BeforeAll static void initialize() {
        try { MinecraftServer.init(); } catch (IllegalStateException alreadyInitialized) { }
        ItemPickup.register(MinecraftServer.getGlobalEventHandler());
    }
    @BeforeEach void createWorld() {
        world = MinecraftServer.getInstanceManager().createInstanceContainer(DimensionType.OVERWORLD);
    }
    @AfterEach void cleanup() {
        MinecraftServer.getInstanceManager().unregisterInstance(world);
    }

    @Test void pickedUpItemsLandInTheInventory() {
        var player = new ScopeTestPlayer(world);
        var event = new PickupItemEvent(player, new ItemEntity(ItemStack.of(Material.DIAMOND, 5)));
        EventDispatcher.call(event);
        assertFalse(event.isCancelled());
        assertEquals(ItemStack.of(Material.DIAMOND, 5), player.getInventory().getItemStack(0));
    }

    @Test void aFullInventoryLeavesTheRestOnTheGround() {
        var player = new ScopeTestPlayer(world);
        for (int i = 0; i < 36; i++) player.getInventory().setItemStack(i, ItemStack.of(Material.STONE, 64));
        player.getInventory().setItemStack(0, ItemStack.of(Material.DIAMOND, 62));
        var item = new ItemEntity(ItemStack.of(Material.DIAMOND, 5));
        var event = new PickupItemEvent(player, item);
        EventDispatcher.call(event);
        assertTrue(event.isCancelled(), "the entity stays");
        assertEquals(64, player.getInventory().getItemStack(0).amount());
        assertEquals(3, item.getItemStack().amount());
    }
}
