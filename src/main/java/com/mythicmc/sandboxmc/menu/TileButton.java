package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;

import java.util.function.Consumer;

public final class TileButton implements ChestButton {

    private final ItemStack item;
    private final Consumer<Player> onLeft;
    private final Consumer<Player> onRight;

    public TileButton(ItemStack item, Consumer<Player> onLeft) {
        this(item, onLeft, null);
    }

    public TileButton(ItemStack item, Consumer<Player> onLeft, Consumer<Player> onRight) {
        this.item = item;
        this.onLeft = onLeft;
        this.onRight = onRight;
    }

    @Override
    public void clickButton(Player player, ButtonClick click) {
        if (click.isRightClick()) {
            if (onRight != null) {
                onRight.accept(player);
            }
            return;
        }
        if (onLeft != null) {
            onLeft.accept(player);
        }
    }

    @Override
    public ItemStack renderButton(Player player) {
        return item;
    }
}
