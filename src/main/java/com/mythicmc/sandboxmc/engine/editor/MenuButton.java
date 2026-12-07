package com.mythicmc.sandboxmc.engine.editor;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.function.BiConsumer;
import java.util.function.Supplier;

public record MenuButton(Supplier<ItemStack> render, BiConsumer<Player, ButtonClick> click) implements ChestButton {

    @Override
    public ItemStack renderButton(Player player) {
        return render.get();
    }

    @Override
    public void clickButton(Player player, ButtonClick click) {
        this.click.accept(player, click);
    }

    /** A tile named name: the head lines, key's description lines, a blank line, then each click line under key. */
    public static ItemStack card(Material icon, String name, Lore head, String key, String... clicks) {
        Strings.lines(key + ".description").forEach(head::add);
        head.addEmpty();
        for (String click : clicks) {
            head.add(Strings.text(key + "." + click));
        }
        return MenuStack.of(icon, MiniText.mm(name), head);
    }

    public static ItemStack card(Material icon, String name, String key, String... clicks) {
        return card(icon, name, new Lore(), key, clicks);
    }

    /** A card named by key.name. */
    public static ItemStack tile(Material icon, String key, String... clicks) {
        return card(icon, Strings.text(key + ".name"), new Lore(), key, clicks);
    }

    /** A tile with only the name at key.name. */
    public static ItemStack plain(Material icon, String key) {
        return MenuStack.of(icon, MiniText.mm(Strings.text(key + ".name")), new Lore());
    }
}
