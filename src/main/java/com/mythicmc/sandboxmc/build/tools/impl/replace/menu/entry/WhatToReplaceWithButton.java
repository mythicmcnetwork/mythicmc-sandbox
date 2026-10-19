package com.mythicmc.sandboxmc.build.tools.impl.replace.menu.entry;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.menu.patterns.PatternSelectionMenu;
import com.mythicmc.sandboxmc.build.menu.patterns.use.ChoosePatternMenu;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.build.patterns.PatternType;
import com.mythicmc.sandboxmc.build.patterns.impl.SingleBlockPattern;
import com.mythicmc.sandboxmc.build.tools.impl.replace.menu.ReplacementEntryMenu;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;


public class WhatToReplaceWithButton implements ChestButton {
    private final ReplacementEntryMenu menu;

    public WhatToReplaceWithButton(ReplacementEntryMenu menu) {
        this.menu = menu;
    }

    @Override
    public void clickButton(Player player, ButtonClick click) {
        CreativePattern existingPattern = menu.getWhatToReplaceWith();
        if (click.isRightClick()) {
            if (existingPattern == null || existingPattern instanceof SingleBlockPattern || !existingPattern.hasEditMenu()) {
                new ChoosePatternMenu(menu, this::onSelectReplacement).display(player);
            } else {
                ChestButton editButton = existingPattern.getType().createEditMenu(menu, existingPattern, this::onSelectReplacement);
                editButton.clickButton(player, click);
            }
        } else {
            new PatternSelectionMenu(menu, this::onSelectReplacement)
                    .editing(existingPattern)
                    .display(player);
        }
    }

    private void onSelectReplacement(BuildPlayer player, CreativePattern pattern) {
        menu.setWhatToReplaceWith(pattern);
        menu.display(player.getPlayer());
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm(Strings.text("build.tools.impl.replace.menu.entry.what-to-replace-with-button.title"));
        Lore lore = new Lore();

        CreativePattern whatToReplaceWith = menu.getWhatToReplaceWith();
        if (whatToReplaceWith == null) {
            lore.wrap(Strings.text("build.tools.impl.replace.menu.entry.what-to-replace-with-button.no-pattern.description"));
            lore.addEmpty();
            lore.add(Strings.text("build.tools.impl.replace.menu.entry.what-to-replace-with-button.no-pattern.click-hint"));
            return MenuStack.of(Material.MUSIC_DISC_PRECIPICE, name, lore);
        }

        PatternType patternType = whatToReplaceWith.getType();

        lore.addEmpty();
        lore.add(MiniText.mm(Strings.text("build.tools.impl.replace.menu.entry.what-to-replace-with-button.replacement-type", "type", String.valueOf(patternType.getPropertyName()))));
        lore.add(whatToReplaceWith.lore());

        lore.addEmpty();
        if (whatToReplaceWith instanceof SingleBlockPattern || !whatToReplaceWith.hasEditMenu()) {
            lore.add(Strings.text("build.tools.impl.replace.menu.entry.what-to-replace-with-button.pick-pattern"));
        } else {
            lore.add(Strings.text("build.tools.impl.replace.menu.entry.what-to-replace-with-button.edit-pattern"));
        }
        lore.add(Strings.text("build.tools.impl.replace.menu.entry.what-to-replace-with-button.pick-from-menu"));

        return whatToReplaceWith.icon().name(name).lore(lore).build();
    }
}
