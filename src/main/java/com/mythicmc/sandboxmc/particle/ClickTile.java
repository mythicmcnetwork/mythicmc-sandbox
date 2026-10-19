package com.mythicmc.sandboxmc.particle;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.function.Consumer;

/**
 * Clickable Kloon tile that runs a {@link Consumer}, for particle menus whose targets are callbacks rather than a
 * parent ChestMenu.
 */
final class ClickTile implements ChestButton {
    private final ItemStack item;
    private final Consumer<Player> onClick;

    ClickTile(ItemStack item, Consumer<Player> onClick) {
        this.item = item;
        this.onClick = onClick;
    }

    static ClickTile back(String label, Consumer<Player> action) {
        ItemStack arrow = MenuStack.of(Material.ARROW).name(MiniText.mm("<title>🔙 <gray>" + label)).build();
        return new ClickTile(arrow, action);
    }

    @Override
    public void clickButton(Player player, ButtonClick click) {
        onClick.accept(player);
    }

    @Override
    public ItemStack renderButton(Player player) {
        return item;
    }
}
