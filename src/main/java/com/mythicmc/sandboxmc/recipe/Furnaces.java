package com.mythicmc.sandboxmc.recipe;

import com.mythicmc.sandboxmc.container.ContainerKind;
import com.mythicmc.sandboxmc.container.ContainerStore;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.house.HouseManager;
import net.kyori.adventure.key.Key;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Point;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;
import net.minestom.server.instance.block.BlockHandler;
import net.minestom.server.inventory.Inventory;
import net.minestom.server.inventory.InventoryType;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

/**
 * Cooks in furnaces, blast furnaces and smokers. Items, modes and access are the chest machinery in
 * {@code container/}; this ticks the shared inventory through each furnace's block handler, so only loaded,
 * writable plots cook. The state (burn, progress) is saved beside the items, and an idle furnace drops its
 * live inventory. Ported from Arcade {@code RoundRecipes}, without XP.
 */
public final class Furnaces {
    private static final int BURN = 0, FUEL = 1, PROGRESS = 2, RECIPE = 3, ACTIVE = 4, STATE = 5;
    private static HouseManager houses;
    private static VanillaRecipes recipes;

    private Furnaces() {}

    static boolean isFurnace(String type) {
        return type.equals("smelting") || type.equals("blasting") || type.equals("smoking");
    }

    static String recipeType(InventoryType type) {
        if (type == InventoryType.FURNACE) return "smelting";
        if (type == InventoryType.BLAST_FURNACE) return "blasting";
        if (type == InventoryType.SMOKER) return "smoking";
        return null;
    }

    /** Before BlockEntityVisibility, which would otherwise give these blocks an inert handler. */
    public static void register(HouseManager houseManager) {
        houses = houseManager;
        recipes = VanillaRecipes.current();
        var blocks = MinecraftServer.getBlockManager();
        for (Block block : new Block[]{Block.FURNACE, Block.BLAST_FURNACE, Block.SMOKER}) {
            var handler = new Handler(block.key());
            blocks.registerHandler(block.key(), () -> handler);
        }
    }

    private record Handler(Key key) implements BlockHandler {
        @Override public Key getKey() { return key; }
        @Override public boolean isTickable() { return true; }
        @Override public void tick(Tick tick) { cook(tick.getInstance(), tick.getBlockPosition(), tick.getBlock()); }
    }

    static void cook(Instance instance, Point at, Block block) {
        House house = houses.byInstance(instance);
        if (house == null) return;
        String key = at.blockX() + "," + at.blockY() + "," + at.blockZ();
        ContainerStore store = house.containers();
        Inventory inventory = store.openInventory(key);
        if (inventory == null) {
            int[] saved = store.furnaceState(key, STATE, false);
            if (saved == null || saved[ACTIVE] == 0) return;
            inventory = store.open(key, ContainerKind.typeOf(block), ContainerKind.vanillaTitle(block));
        }
        int[] state = store.furnaceState(key, STATE, true);
        String type = recipeType(inventory.getInventoryType());
        step(inventory, type, state);
        boolean lit = state[BURN] > 0;
        if (!String.valueOf(lit).equals(block.getProperty("lit"))) {
            // Next tick: replacing a block from inside its own chunk tick would edit the map being walked.
            instance.scheduleNextTick(i -> {
                Block now = i.getBlock(at);
                if (now.compare(block)) i.setBlock(at, now.withProperty("lit", String.valueOf(lit)));
            });
        }
        boolean viewed = !inventory.getViewers().isEmpty();
        if (viewed) {
            Workstations.property(inventory, 0, state[BURN]);
            Workstations.property(inventory, 1, state[FUEL]);
            Workstations.property(inventory, 2, state[PROGRESS]);
            var recipe = recipes.cooking(type, inventory.getItemStack(0));
            Workstations.property(inventory, 3, recipe == null ? 200 : recipe.cookingTicks);
        }
        // Items only change through a viewer, so with nobody looking an unlit, unstarted furnace has nothing to do.
        if (viewed || lit || state[PROGRESS] > 0) {
            state[ACTIVE] = 1;
        } else {
            store.writeBack(key);
            store.dropOpen(key);
            store.clearFurnace(key);
        }
    }

    static void step(Inventory inventory, String type, int[] state) {
        if (state[BURN] > 0) state[BURN]--;
        var input = inventory.getItemStack(0);
        var recipe = recipes.cooking(type, input);
        int id = recipe == null ? 0 : recipe.id.hashCode();
        if (id != state[RECIPE]) { state[PROGRESS] = 0; state[RECIPE] = id; }
        var output = inventory.getItemStack(2);
        boolean fits = recipe != null && (output.isAir() || output.isSimilar(recipe.result)
                && output.amount() + recipe.result.amount() <= output.maxStackSize());
        if (fits && state[BURN] == 0) {
            var fuel = inventory.getItemStack(1);
            int duration = FurnaceFuels.ticks(recipes, fuel.material());
            if (!type.equals("smelting")) duration /= 2;
            if (duration > 0) {
                state[BURN] = state[FUEL] = duration;
                inventory.setItemStack(1, fuel.amount() == 1 ? VanillaRecipes.remainder(fuel) : fuel.consume(1));
            }
        }
        if (state[BURN] > 0 && fits) {
            if (++state[PROGRESS] >= recipe.cookingTicks) {
                state[PROGRESS] = 0;
                inventory.setItemStack(0, input.consume(1));
                inventory.setItemStack(2, recipe.result.withAmount(output.amount() + recipe.result.amount()));
                if (input.material() == Material.WET_SPONGE && inventory.getItemStack(1).material() == Material.BUCKET)
                    inventory.setItemStack(1, ItemStack.of(Material.WATER_BUCKET));
            }
        } else state[PROGRESS] = state[BURN] > 0 ? 0 : Math.max(0, state[PROGRESS] - 2);
    }
}
