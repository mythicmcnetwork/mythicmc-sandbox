package com.mythicmc.sandboxmc.security;

import net.minestom.server.MinecraftServer;
import net.minestom.server.component.DataComponents;
import net.minestom.server.entity.EntityType;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.item.component.BlockPredicates;
import net.minestom.server.item.component.TypedCustomData;
import net.kyori.adventure.nbt.CompoundBinaryTag;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Creative slot packets are client-controlled: strip what the server can never author, leave editable components alone. */
class ItemSanitizerTest {

    @BeforeAll
    static void init() {
        try {
            MinecraftServer.init();
        } catch (IllegalStateException ignored) {
        }
    }

    @Test
    void stripsEntityDataFromASpawnEgg() {
        ItemStack egg = ItemStack.of(Material.PIG_SPAWN_EGG)
                .with(DataComponents.ENTITY_DATA,
                        new TypedCustomData<>(EntityType.ENDER_DRAGON, CompoundBinaryTag.empty()));

        ItemSanitizer.Result result = ItemSanitizer.sanitize(egg);

        assertTrue(result.changed());
        assertNull(result.item().get(DataComponents.ENTITY_DATA));
    }

    @Test
    void stripsAdventureModeBypasses() {
        ItemStack stone = ItemStack.of(Material.STONE)
                .with(DataComponents.CAN_PLACE_ON, BlockPredicates.NEVER)
                .with(DataComponents.CAN_BREAK, BlockPredicates.NEVER);

        ItemSanitizer.Result result = ItemSanitizer.sanitize(stone);

        assertTrue(result.changed());
        assertNull(result.item().get(DataComponents.CAN_PLACE_ON));
        assertNull(result.item().get(DataComponents.CAN_BREAK));
    }

    @Test
    void bansCommandBlocks() {
        ItemSanitizer.Result result = ItemSanitizer.sanitize(ItemStack.of(Material.COMMAND_BLOCK));

        assertTrue(result.changed());
        assertTrue(result.item().isAir());
    }

    @Test
    void clampsAnOversizedStack() {
        ItemStack pile = ItemStack.of(Material.DIAMOND_SWORD, 64);

        ItemSanitizer.Result result = ItemSanitizer.sanitize(pile);

        assertTrue(result.changed());
        assertEquals(1, result.item().amount());
    }

    @Test
    void leavesAPlainCreativeTabItemUntouched() {
        ItemStack stone = ItemStack.of(Material.STONE, 64);

        ItemSanitizer.Result result = ItemSanitizer.sanitize(stone);

        assertFalse(result.changed());
        assertEquals(stone, result.item());
    }

    @Test
    void leavesAnAppleEdible() {
        // FOOD is forbidden as a client-sent patch, but it lives on the apple's prototype. Removing it
        // there would make the apple uneatable, so an untouched apple must come back untouched.
        ItemStack apple = ItemStack.of(Material.APPLE);

        ItemSanitizer.Result result = ItemSanitizer.sanitize(apple);

        assertFalse(result.changed());
        assertEquals(apple, result.item());
    }

    @Test
    void leavesASwordsPrototypeAttributesAlone() {
        // Same trap as the apple: a stock sword carries ATTRIBUTE_MODIFIERS on its prototype, not its
        // patch, so the sanitiser must not touch it.
        ItemStack sword = ItemStack.of(Material.DIAMOND_SWORD);

        ItemSanitizer.Result result = ItemSanitizer.sanitize(sword);

        assertFalse(result.changed());
        assertEquals(sword, result.item());
    }

    @Test
    void keepsComponentsTheItemEditorCanAuthor() {
        ItemStack edited = ItemStack.of(Material.IRON_PICKAXE)
                .with(DataComponents.UNBREAKABLE)
                .with(DataComponents.MAX_STACK_SIZE, 99)
                .with(DataComponents.REPAIR_COST, 7);

        ItemSanitizer.Result result = ItemSanitizer.sanitize(edited);

        assertFalse(result.changed());
        assertEquals(edited, result.item());
    }

    @Test
    void sanitisesShulkerContentsWithoutDroppingThem() {
        ItemStack rigged = ItemStack.of(Material.PIG_SPAWN_EGG)
                .with(DataComponents.ENTITY_DATA,
                        new TypedCustomData<>(EntityType.ENDER_DRAGON, CompoundBinaryTag.empty()));
        ItemStack box = ItemStack.of(Material.SHULKER_BOX)
                .with(DataComponents.CONTAINER, List.of(ItemStack.of(Material.STONE), rigged));

        ItemSanitizer.Result result = ItemSanitizer.sanitize(box);

        assertTrue(result.changed());
        List<ItemStack> contents = result.item().get(DataComponents.CONTAINER);
        assertEquals(2, contents.size(), "a legitimate shulker keeps its slots");
        assertEquals(Material.STONE, contents.get(0).material());
        assertNull(contents.get(1).get(DataComponents.ENTITY_DATA));
    }

    @Test
    void cutsContainersNestedPastTheDepthCap() {
        ItemStack inner = ItemStack.of(Material.SHULKER_BOX)
                .with(DataComponents.CONTAINER, List.of(ItemStack.of(Material.STONE)));
        ItemStack outer = ItemStack.of(Material.SHULKER_BOX)
                .with(DataComponents.CONTAINER, List.of(inner));

        ItemSanitizer.Result result = ItemSanitizer.sanitize(outer);

        assertTrue(result.changed());
        List<ItemStack> contents = result.item().get(DataComponents.CONTAINER);
        assertNull(contents.get(0).get(DataComponents.CONTAINER), "nested container is cut");
    }
}
