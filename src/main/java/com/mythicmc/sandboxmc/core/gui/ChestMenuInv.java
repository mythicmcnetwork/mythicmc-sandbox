package com.mythicmc.sandboxmc.core.gui;

import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.inventory.AbstractInventory;
import net.minestom.server.inventory.Inventory;
import net.minestom.server.inventory.InventoryType;
import net.minestom.server.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public class ChestMenuInv extends Inventory {
    private final ChestMenu menu;

    public ChestMenuInv(InventoryType inventoryType, Component title, ChestMenu menu) {
        super(inventoryType, title);
        this.menu = menu;
    }

    public ChestMenu getMenu() {
        return menu;
    }

    @Nullable
    public static ChestMenuInv get(Player player) {
        AbstractInventory openInv = player.getOpenInventory();
        return openInv instanceof ChestMenuInv chestInv ? chestInv : null;
    }

    @Nullable
    public static ChestMenu getOpenMenu(Player player) {
        ChestMenuInv inv = get(player);
        return inv == null ? null : inv.getMenu();
    }

    public static boolean hasOpen(Player player, Class<?> menuClass) {
        ChestMenu open = getOpenMenu(player);
        return open != null && menuClass.isInstance(open);
    }

    public static void rerender(Player player) {
        ChestMenuInv inv = get(player);
        if (inv == null) {
            return;
        }
        inv.menu.reload();
        inv.menu.render(inv, player);
    }

    public static void rerenderButton(int slot, Player player) {
        ChestMenuInv inv = get(player);
        if (inv == null) {
            return;
        }
        ChestButton button = inv.menu.getButton(slot);
        if (button == null) {
            inv.setItemStack(slot, ItemStack.AIR);
            return;
        }
        inv.setItemStack(slot, inv.menu.render(slot, button, player));
    }

    public static void sendTitle(Player player) {
        ChestMenuInv inv = get(player);
        if (inv != null) {
            inv.setTitle(inv.menu.windowTitle(player));
        }
    }
}
