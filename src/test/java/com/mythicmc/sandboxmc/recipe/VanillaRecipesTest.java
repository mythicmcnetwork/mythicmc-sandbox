package com.mythicmc.sandboxmc.recipe;

import net.kyori.adventure.text.Component;
import net.minestom.server.MinecraftServer;
import net.minestom.server.component.DataComponents;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.ItemStackTemplate;
import net.minestom.server.item.Material;
import net.minestom.server.item.component.WrittenBookContent;
import net.minestom.server.network.NetworkBuffer;
import net.minestom.server.recipe.display.RecipeDisplay;
import net.minestom.server.recipe.display.SlotDisplay;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class VanillaRecipesTest {
    @BeforeAll static void initialize() {
        try { MinecraftServer.init(); } catch (IllegalStateException alreadyInitialized) { }
    }

    @Test void templateOverrideWritesOnlyTheComponentPatch() {
        var bytes = NetworkBuffer.makeArray(ItemStackTemplate.NETWORK_TYPE, ItemStack.of(Material.CREEPER_BANNER_PATTERN), MinecraftServer.process());
        var buffer = NetworkBuffer.wrap(bytes, 0, bytes.length);
        assertEquals(Material.CREEPER_BANNER_PATTERN.id(), buffer.read(NetworkBuffer.VAR_INT));
        assertEquals(1, buffer.read(NetworkBuffer.VAR_INT));
        assertEquals(0, buffer.read(NetworkBuffer.VAR_INT), "no default components added");
        assertEquals(0, buffer.read(NetworkBuffer.VAR_INT), "no components removed");
        assertEquals(0, buffer.readableBytes());
    }

    @Test void pinnedDataLoadsAndEveryDisplaySerializes() {
        var recipes = VanillaRecipes.current();
        assertEquals(1585, recipes.recipes.size());
        assertEquals(319, recipes.type("stonecutting").size());
        assertEquals(733, recipes.type("crafting_shaped").size());
        for (var trim : recipes.type("smithing_trim"))
            assertInstanceOf(SlotDisplay.Composite.class, ((RecipeDisplay.Smithing) trim.createRecipeDisplays().getFirst()).result());
        for (var recipe : recipes.recipes) for (var display : recipe.createRecipeDisplays())
            assertNotNull(NetworkBuffer.makeArray(RecipeDisplay.NETWORK_TYPE, display, MinecraftServer.process()));
    }

    @Test void craftingMatchesShapesTagsRemaindersAndComponents() {
        var recipes = VanillaRecipes.current();
        assertEquals(ItemStack.of(Material.OAK_PLANKS, 4), recipes.craft(grid(Material.OAK_LOG), 2).result());
        assertEquals(ItemStack.of(Material.STICK, 4), recipes.craft(grid(Material.AIR, Material.BIRCH_PLANKS, Material.AIR, Material.OAK_PLANKS), 2).result());
        assertNull(recipes.craft(grid(Material.STONE, Material.DIAMOND), 2));
        var cake = recipes.craft(Arrays.stream(new Material[]{Material.MILK_BUCKET, Material.MILK_BUCKET, Material.MILK_BUCKET,
                Material.SUGAR, Material.EGG, Material.SUGAR, Material.WHEAT, Material.WHEAT, Material.WHEAT}).map(ItemStack::of).toList(), 3);
        assertEquals(Material.CAKE, cake.result().material());
        assertEquals(ItemStack.of(Material.BUCKET), cake.remaining().getFirst());
        var named = ItemStack.of(Material.SHULKER_BOX).withCustomName(Component.text("supplies"))
                .with(DataComponents.CONTAINER, List.of(ItemStack.of(Material.DIAMOND, 7)));
        var dyed = recipes.craft(List.of(named, ItemStack.of(Material.RED_DYE), ItemStack.AIR, ItemStack.AIR), 2).result();
        assertEquals(Material.RED_SHULKER_BOX, dyed.material());
        assertEquals(named.get(DataComponents.CONTAINER), dyed.get(DataComponents.CONTAINER));
        var book = ItemStack.of(Material.WRITTEN_BOOK).with(DataComponents.WRITTEN_BOOK_CONTENT,
                new WrittenBookContent("Title", "Author", List.of(Component.text("Page"))));
        var copied = recipes.craft(List.of(book, ItemStack.of(Material.WRITABLE_BOOK), ItemStack.AIR, ItemStack.AIR), 2);
        assertEquals(1, copied.result().get(DataComponents.WRITTEN_BOOK_CONTENT).generation());
        assertEquals(book, copied.remaining().getFirst(), "the original book stays in the grid");
    }

    @Test void smithingKeepsTheBaseItemsComponents() {
        var recipes = VanillaRecipes.current();
        var sword = ItemStack.of(Material.DIAMOND_SWORD).damage(8).withCustomName(Component.text("Sword"));
        var upgraded = recipes.smithing(List.of(ItemStack.of(Material.NETHERITE_UPGRADE_SMITHING_TEMPLATE), sword, ItemStack.of(Material.NETHERITE_INGOT))).result();
        assertEquals(Material.NETHERITE_SWORD, upgraded.material());
        assertEquals(8, upgraded.get(DataComponents.DAMAGE));
        assertEquals(sword.get(DataComponents.CUSTOM_NAME), upgraded.get(DataComponents.CUSTOM_NAME));
        assertNotNull(recipes.smithing(List.of(ItemStack.of(Material.SENTRY_ARMOR_TRIM_SMITHING_TEMPLATE),
                ItemStack.of(Material.DIAMOND_CHESTPLATE), ItemStack.of(Material.GOLD_INGOT))).result().get(DataComponents.TRIM));
    }

    static List<ItemStack> grid(Material... materials) {
        var grid = new ArrayList<ItemStack>(Collections.nCopies(4, ItemStack.AIR));
        for (int i = 0; i < materials.length; i++) grid.set(i, ItemStack.of(materials[i]));
        return grid;
    }
}
