package com.mythicmc.sandboxmc.region;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;

import java.util.function.BiConsumer;
import java.util.function.Supplier;

/**
 * A lambda-backed {@link ChestButton} for region menus: look recomputed on every render, click carries left vs right
 * via {@link ButtonClick}.
 */
final class ActionButton implements ChestButton {
    private final Supplier<ItemStack> render;
    private final BiConsumer<Player, ButtonClick> click;

    ActionButton(Supplier<ItemStack> render, BiConsumer<Player, ButtonClick> click) {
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
