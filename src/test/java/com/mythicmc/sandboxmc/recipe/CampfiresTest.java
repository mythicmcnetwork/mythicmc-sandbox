package com.mythicmc.sandboxmc.recipe;

import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.ItemEntity;
import net.minestom.server.instance.DynamicChunk;
import net.minestom.server.instance.InstanceContainer;
import net.minestom.server.instance.block.Block;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.world.DimensionType;
import org.junit.jupiter.api.*;

import static org.junit.jupiter.api.Assertions.*;

class CampfiresTest {
    private InstanceContainer world;

    @BeforeAll static void initialize() {
        try { MinecraftServer.init(); } catch (IllegalStateException alreadyInitialized) { }
        Campfires.register(MinecraftServer.getGlobalEventHandler());
    }
    @BeforeEach void createWorld() {
        world = MinecraftServer.getInstanceManager().createInstanceContainer(DimensionType.OVERWORLD);
        world.setChunkSupplier(DynamicChunk::new);
        world.loadChunk(0, 0).join();
    }
    @AfterEach void cleanup() {
        world.getEntities().forEach(Entity::remove);
        MinecraftServer.getInstanceManager().unregisterInstance(world);
    }

    private Block campfire(boolean lit, Material... food) {
        var list = net.kyori.adventure.nbt.ListBinaryTag.builder();
        for (int i = 0; i < food.length; i++)
            list.add(ItemStack.of(food[i]).toItemNBT(MinecraftServer.process()).putByte("Slot", (byte) i));
        return Block.CAMPFIRE.withProperty("lit", String.valueOf(lit)).withTag(Campfires.ITEMS, list.build());
    }
    private void ticks(BlockVec at, int count) {
        for (int i = 0; i < count; i++) {
            Campfires.cook(world, at, world.getBlock(at));
            world.scheduler().processTick();
        }
    }

    @Test void litCampfirePopsTheCookedItemAndEmptiesItsSlot() {
        var at = new BlockVec(1, 64, 1);
        world.setBlock(at, campfire(true, Material.BEEF, Material.AIR, Material.POTATO));
        assertEquals(Material.BEEF, Campfires.items(world.getBlock(at))[0].material());
        ticks(at, 600);
        var popped = world.getEntities().stream().filter(ItemEntity.class::isInstance).map(e -> ((ItemEntity) e).getItemStack().material()).toList();
        assertTrue(popped.contains(Material.COOKED_BEEF) && popped.contains(Material.BAKED_POTATO), popped.toString());
        for (ItemStack item : Campfires.items(world.getBlock(at))) assertTrue(item.isAir());
    }

    @Test void unlitCampfireHoldsItsFood() {
        var at = new BlockVec(2, 64, 2);
        world.setBlock(at, campfire(false, Material.BEEF));
        ticks(at, 700);
        assertEquals(Material.BEEF, Campfires.items(world.getBlock(at))[0].material());
        assertTrue(world.getEntities().isEmpty());
    }
}
