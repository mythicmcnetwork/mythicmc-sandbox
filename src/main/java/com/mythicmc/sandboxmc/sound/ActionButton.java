package com.mythicmc.sandboxmc.sound;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;

import java.util.function.Consumer;

/**
 * A Kloon ChestButton showing a prebuilt tile; left click runs {@code onLeft}, right click runs {@code onRight} if
 * given.
 */
final class ActionButton implements ChestButton {

    private final ItemStack item;
    private final Consumer<Player> onLeft;
    private final Consumer<Player> onRight;

    ActionButton(ItemStack item, Consumer<Player> onLeft) {
        this(item, onLeft, null);
    }

    ActionButton(ItemStack item, Consumer<Player> onLeft, Consumer<Player> onRight) {
        this.item = item;
        this.onLeft = onLeft;
        this.onRight = onRight;
    }

    @Override
    public void clickButton(Player player, ButtonClick click) {
        if (onRight != null && click.isRightClick()) {
            onRight.accept(player);
        } else {
            onLeft.accept(player);
        }
    }

    @Override
    public ItemStack renderButton(Player player) {
        return item;
    }
}
