package com.mythicmc.sandboxmc.build.menu.tools;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.InputFmt;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

public class ToolSelectionCommandsButton implements ChestButton {
    public static final String ICON = InputFmt.KEYBOARD;

    @Override
    public void clickButton(Player player, ButtonClick click) {
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm("<#BA00BA>" + String.valueOf(ICON) + Strings.text("build.menu.tools.tool-selection-commands-button.title"));

        Lore lore = new Lore();
        lore.add(Strings.text("build.menu.tools.tool-selection-commands-button.lore.header"));
        lore.addEmpty();
        lore.wrap(Strings.text("build.menu.tools.tool-selection-commands-button.lore.body"));
        lore.addEmpty();
        lore.add(MiniText.mm("<dark_gray>" + String.valueOf(ICON) + Strings.text("build.menu.tools.tool-selection-commands-button.lore.example1")));
        lore.add(Strings.text("build.menu.tools.tool-selection-commands-button.lore.fills"));
        lore.addEmpty();
        lore.add(MiniText.mm("<dark_gray>" + String.valueOf(ICON) + Strings.text("build.menu.tools.tool-selection-commands-button.lore.example2")));
        lore.wrap(Strings.text("build.menu.tools.tool-selection-commands-button.lore.adds"));

        return MenuStack.of(Material.COMMAND_BLOCK, name, lore);
    }
}
