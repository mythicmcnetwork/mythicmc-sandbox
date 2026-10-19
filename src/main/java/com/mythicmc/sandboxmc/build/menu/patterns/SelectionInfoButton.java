package com.mythicmc.sandboxmc.build.menu.patterns;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;


public class SelectionInfoButton implements ChestButton {
    @Override
    public void clickButton(Player player, ButtonClick click) {

    }

    @Override
    public ItemStack renderButton(Player player) {
        List<Component> lore = new ArrayList<>();
        lore.add(MiniText.mm(Strings.text("build.menu.patterns.selection-info-button.lore.header")));
        lore.addAll(MiniText.wrap(Strings.text("build.menu.patterns.selection-info-button.lore.hint")));
        lore.add(Component.empty());
        lore.addAll(MiniText.wrap(Strings.text("build.menu.patterns.selection-info-button.lore.tip")));

        return MenuStack.of(Material.BOOK)
                .name(MiniText.mm(Strings.text("build.menu.patterns.selection-info-button.title")))
                .lore(lore)
                .build();
    }
}
