package com.mythicmc.sandboxmc.build.menu.history;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.history.History;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;


public class HistoryInfoButton implements ChestButton {
    @Override
    public void clickButton(Player player, ButtonClick click) {

    }

    @Override
    public ItemStack renderButton(Player player) {
        List<Component> lore = new ArrayList<>();
        lore.add(MiniText.mm(Strings.text("build.menu.history.history-info-button.lore.header")));
        lore.addAll(MiniText.wrap(Strings.text("build.menu.history.history-info-button.lore.limits", "limit", History.RECORDS_LIMIT)));

        return MenuStack.of(Material.BOOK)
                .name(MiniText.mm(Strings.text("build.menu.history.history-info-button.title")))
                .lore(lore)
                .build();
    }
}
