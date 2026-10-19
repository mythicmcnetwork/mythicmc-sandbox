package com.mythicmc.sandboxmc.build.menu.patterns.use;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;


public class RecursionLimitButton implements ChestButton {
    @Override
    public void clickButton(Player player, ButtonClick click) {

    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm(Strings.text("build.menu.patterns.use.recursion-limit-button.title"));

        Lore lore = new Lore();
        lore.wrap(Strings.text("build.menu.patterns.use.recursion-limit-button.lore.body"));
        lore.addEmpty();
        lore.add(Strings.text("build.menu.patterns.use.recursion-limit-button.lore.limit"));

        return MenuStack.of(Material.RED_TERRACOTTA, name, lore);
    }
}
