package com.mythicmc.sandboxmc.engine.editor;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;

import java.util.function.BiConsumer;
import java.util.function.Supplier;

public final class MenuButton implements ChestButton {
    private final Supplier<ItemStack> render;
    private final BiConsumer<Player, ButtonClick> click;

    public MenuButton(Supplier<ItemStack> render, BiConsumer<Player, ButtonClick> click) {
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
