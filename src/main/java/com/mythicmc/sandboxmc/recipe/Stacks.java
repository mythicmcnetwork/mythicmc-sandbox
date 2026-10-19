package com.mythicmc.sandboxmc.recipe;

import net.minestom.server.inventory.PlayerInventory;
import net.minestom.server.item.ItemStack;

import java.util.Arrays;

/** Plans moves on a copy of the 36 storage slots, so a transfer that does not fit changes nothing. */
final class Stacks {
    private Stacks() {}

    static ItemStack[] storage(PlayerInventory inventory) {
        return Arrays.copyOf(inventory.getItemStacks(), 36);
    }

    static void apply(PlayerInventory inventory, ItemStack[] items) {
        for (int i = 0; i < 36; i++) inventory.setItemStack(i, items[i]);
    }

    /** Merges into matching stacks first, then empty slots; returns what did not fit. */
    static ItemStack insert(ItemStack[] items, ItemStack stack) {
        if (stack.isAir()) return stack;
        for (int pass = 0; pass < 2; pass++) for (int i = 0; i < items.length; i++) {
            var target = items[i];
            if (pass == 0 ? target.isAir() || !target.isSimilar(stack) : !target.isAir()) continue;
            int amount = Math.min(stack.amount(), stack.maxStackSize() - target.amount());
            if (amount > 0) { items[i] = stack.withAmount(target.amount() + amount); stack = stack.consume(amount); }
            if (stack.isAir()) return stack;
        }
        return stack;
    }
}
