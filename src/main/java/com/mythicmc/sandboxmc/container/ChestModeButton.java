package com.mythicmc.sandboxmc.container;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;

import java.util.function.Consumer;

final class ChestModeButton implements ChestButton {
    private final ItemStack item;
    private final Consumer<Player> onLeft;

    ChestModeButton(ItemStack item, Consumer<Player> onLeft) {
        this.item = item;
        this.onLeft = onLeft;
    }

    @Override
    public void clickButton(Player player, ButtonClick click) {
        if (onLeft != null) {
            onLeft.accept(player);
        }
    }

    @Override
    public ItemStack renderButton(Player player) {
        return item;
    }
}
