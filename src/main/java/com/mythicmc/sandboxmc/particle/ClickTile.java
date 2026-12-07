package com.mythicmc.sandboxmc.particle;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.function.Consumer;

/** A tile that runs a callback, for particle menus whose targets are callbacks rather than a parent menu. */
record ClickTile(ItemStack item, Consumer<Player> onClick) implements ChestButton {

    /** The usual tile: {@code key.name}, then {@code key.lore} wrapped, a blank line and {@code key.cta}. */
    static ClickTile of(Material icon, String key, Consumer<Player> onClick) {
        return of(icon, Strings.text(key + ".name"), Strings.text(key + ".lore"), Strings.text(key + ".cta"), onClick);
    }

    static ClickTile of(Material icon, String nameMM, String loreMM, String ctaMM, Consumer<Player> onClick) {
        return new ClickTile(MenuStack.of(icon, MiniText.mm(nameMM), new Lore().wrap(loreMM).addEmpty().add(ctaMM)), onClick);
    }

    static ClickTile back(String label, Consumer<Player> action) {
        return new ClickTile(MenuStack.of(Material.ARROW).name(MiniText.mm("<title>🔙 <gray>" + label)).build(), action);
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
