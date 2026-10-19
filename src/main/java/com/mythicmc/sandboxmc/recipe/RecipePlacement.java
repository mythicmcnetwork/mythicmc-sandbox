package com.mythicmc.sandboxmc.recipe;

import net.minestom.server.inventory.AbstractInventory;
import net.minestom.server.inventory.PlayerInventory;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import java.util.*;

/** Plan the entire recipe-book transfer before mutating either inventory. */
final class RecipePlacement {
    private RecipePlacement() {}
    static boolean fill(PlayerInventory inventory, AbstractInventory grid, int[] slots, String station, int width,
                        VanillaRecipes.Definition recipe, boolean all) {
        if (station.equals("crafting") ? !recipe.type.startsWith("crafting_")
                : station.equals("smithing") ? !recipe.type.startsWith("smithing_") : !station.equals(recipe.type)) return false;
        if (recipe.inputs.isEmpty() || recipe.inputs.size() > slots.length || recipe.width > width || recipe.height > width) return false;
        var layout = new ArrayList<Set<Material>>(Collections.nCopies(slots.length, Set.of()));
        if (recipe.width > 0) {
            int dx = (width - recipe.width) / 2, dy = (width - recipe.height) / 2;
            for (int y = 0; y < recipe.height; y++) for (int x = 0; x < recipe.width; x++)
                layout.set((y + dy) * width + x + dx, recipe.inputs.get(y * recipe.width + x));
        } else for (int i = 0; i < recipe.inputs.size(); i++) layout.set(i, recipe.inputs.get(i));
        var storage = Stacks.storage(inventory);
        // Return the old grid in the simulation, so a failed request cannot lose ingredients.
        for (int slot : slots) if (!Stacks.insert(storage, grid.getItemStack(slot)).isAir()) return false;
        int limit = all ? 64 : 1;
        if (!all) {
            int existing = Integer.MAX_VALUE; boolean same = true;
            for (int i = 0; i < layout.size(); i++) {
                var item = grid.getItemStack(slots[i]);
                if (layout.get(i).isEmpty()) { if (!item.isAir()) same = false; }
                else if (!layout.get(i).contains(item.material())) same = false;
                else existing = Math.min(existing, item.amount());
            }
            if (same && existing != Integer.MAX_VALUE) limit = Math.min(64, existing + 1);
        }
        for (int count = limit; count >= 1; count--) {
            var planned = storage.clone();
            var result = new ItemStack[slots.length]; Arrays.fill(result, ItemStack.AIR);
            if (!allocate(layout, 0, count, planned, result)) continue;
            Stacks.apply(inventory, planned);
            for (int i = 0; i < slots.length; i++) grid.setItemStack(slots[i], result[i]);
            return true;
        }
        return false;
    }
    private static boolean allocate(List<Set<Material>> layout, int slot, int count, ItemStack[] storage, ItemStack[] result) {
        if (slot == layout.size()) return true;
        if (layout.get(slot).isEmpty()) return allocate(layout, slot + 1, count, storage, result);
        var tried = new HashSet<ItemStack>();
        for (var candidate : storage.clone()) {
            if (!layout.get(slot).contains(candidate.material()) || count > candidate.maxStackSize() || !tried.add(candidate.withAmount(1))) continue;
            int available = Arrays.stream(storage).filter(i -> i.isSimilar(candidate)).mapToInt(ItemStack::amount).sum();
            if (available < count) continue;
            var backup = storage.clone(); int needed = count;
            for (int i = 0; i < storage.length && needed > 0; i++) if (storage[i].isSimilar(candidate)) {
                int take = Math.min(needed, storage[i].amount()); storage[i] = storage[i].consume(take); needed -= take;
            }
            result[slot] = candidate.withAmount(count);
            if (allocate(layout, slot + 1, count, storage, result)) return true;
            System.arraycopy(backup, 0, storage, 0, storage.length);
        }
        return false;
    }
}
