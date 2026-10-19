package com.mythicmc.sandboxmc.core.gui;

import net.minestom.server.item.ItemStack;

import java.util.function.Consumer;

/**
 * One entry in a {@link PaginatedMenu}: the icon to show and what to do when it is clicked.
 * A null handler makes the entry display-only.
 */
public record Button(ItemStack item, Consumer<ClickType> onClick) {

    public static Button display(ItemStack item) {
        return new Button(item, null);
    }
}
