package com.mythicmc.sandboxmc.region;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;

import java.util.function.BiConsumer;
import java.util.function.Supplier;

/** A lambda-backed button for the region and world menus: rendered fresh each time, the click knows left from right. */
public record ActionButton(Supplier<ItemStack> render, BiConsumer<Player, ButtonClick> click) implements ChestButton {

    @Override
    public ItemStack renderButton(Player player) {
        return render.get();
    }

    @Override
    public void clickButton(Player player, ButtonClick click) {
        this.click.accept(player, click);
    }
}
