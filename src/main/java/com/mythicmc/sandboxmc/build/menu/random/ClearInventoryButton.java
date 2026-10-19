package com.mythicmc.sandboxmc.build.menu.random;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.ClearCommand;
import com.mythicmc.sandboxmc.build.tools.CreativeToolType;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;

import java.util.ArrayList;
import java.util.List;


public class ClearInventoryButton implements ChestButton {
    public static final String ICON = "\uD83C\uDF24"; // 🌤

    @Override
    public void clickButton(Player player, ButtonClick click) {
        ClearCommand.clearPlayerInventoryExceptMenu(BuildPlayer.of(player));
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm("<red>" + String.valueOf(ICON) + Strings.text("build.menu.random.clear-inventory-button.title"));

        List<Component> lore = new ArrayList<>();
        lore.add(MiniText.mm("<cmd>" + String.valueOf(ClearCommand.LABEL)));
        lore.add(Component.empty());
        lore.addAll(MiniText.wrap(Strings.text("build.menu.random.clear-inventory-button.lore.body")));
        lore.add(Component.empty());
        lore.add(MiniText.mm(Strings.text("build.menu.random.clear-inventory-button.lore.click")));

        return MenuStack.of(CreativeToolType.CLEAR.getMaterial())
                .name(name)
                .lore(lore)
                .build();
    }
}
