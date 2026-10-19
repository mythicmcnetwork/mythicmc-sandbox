package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;

import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;

final class DecorTileButton implements ChestButton {
    private final Function<Player, ItemStack> render;
    private final BiConsumer<Player, ButtonClick> click;

    DecorTileButton(ItemStack item, Consumer<Player> onLeft) {
        this(player -> item, (p, c) -> onLeft.accept(p));
    }

    DecorTileButton(ItemStack item, Consumer<Player> onLeft, Consumer<Player> onRight) {
        this(player -> item, (p, c) -> {
            if (c.isRightClick()) {
                onRight.accept(p);
            } else {
                onLeft.accept(p);
            }
        });
    }

    DecorTileButton(ItemStack item, BiConsumer<Player, ButtonClick> click) {
        this(player -> item, click);
    }

    DecorTileButton(Function<Player, ItemStack> render, BiConsumer<Player, ButtonClick> click) {
        this.render = render;
        this.click = click;
    }

    @Override
    public ItemStack renderButton(Player player) {
        return render.apply(player);
    }

    @Override
    public void clickButton(Player player, ButtonClick click) {
        this.click.accept(player, click);
    }

}
