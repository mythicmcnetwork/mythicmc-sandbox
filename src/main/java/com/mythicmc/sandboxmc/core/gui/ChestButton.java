package com.mythicmc.sandboxmc.core.gui;

import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;

public interface ChestButton {
    default void clickButton(Player player, ButtonClick click) {
    }

    ItemStack renderButton(Player player);
}
