package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;

import java.util.function.BiConsumer;
import java.util.function.Supplier;

final class StatTileButton implements ChestButton {
    private final Supplier<ItemStack> render;
    private final BiConsumer<Player, ButtonClick> click;

    StatTileButton(Supplier<ItemStack> render, BiConsumer<Player, ButtonClick> click) {
        this.render = render;
        this.click = click;
    }

    @Override
    public ItemStack renderButton(Player player) {
        return render.get();
    }

    @Override
    public void clickButton(Player player, ButtonClick click) {
        this.click.accept(player, click);
    }
}
