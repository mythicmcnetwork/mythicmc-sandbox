package com.mythicmc.sandboxmc.build.menu.masks;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.masks.MaskTypes;
import com.mythicmc.sandboxmc.core.gui.support.InputFmt;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

public class MaskSelectionCommandsButton implements ChestButton {
    public static final String ICON = InputFmt.KEYBOARD;

    @Override
    public void clickButton(Player player, ButtonClick click) {
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm(Strings.text("build.menu.masks.mask-selection-commands-button.title", "icon", ICON));

        Lore lore = new Lore();
        lore.add(Strings.text("build.menu.masks.mask-selection-commands-button.lore.header"));
        lore.addEmpty();
        lore.wrap(Strings.text("build.menu.masks.mask-selection-commands-button.lore.description"));
        lore.addEmpty();
        lore.add(MiniText.mm(Strings.text("build.menu.masks.mask-selection-commands-button.lore.example-solid", "icon", ICON)));
        lore.wrap(Strings.text("build.menu.masks.mask-selection-commands-button.lore.example-solid.description", "mask", MaskTypes.SOLID.getNameMM()));
        lore.addEmpty();
        lore.add(MiniText.mm(Strings.text("build.menu.masks.mask-selection-commands-button.lore.example-block", "icon", ICON)));
        lore.wrap(Strings.text("build.menu.masks.mask-selection-commands-button.lore.example-block.description", "mask", MaskTypes.BLOCK_TYPE.getNameMM()));
        lore.addEmpty();
        lore.add(MiniText.mm(Strings.text("build.menu.masks.mask-selection-commands-button.lore.example-selection", "icon", ICON)));
        lore.wrap(Strings.text("build.menu.masks.mask-selection-commands-button.lore.example-selection.description", "mask", MaskTypes.INSIDE_SELECTION.getNameMM()));

        return MenuStack.of(Material.COMMAND_BLOCK, name, lore);
    }
}
