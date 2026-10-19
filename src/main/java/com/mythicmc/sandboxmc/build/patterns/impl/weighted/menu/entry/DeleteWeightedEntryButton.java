package com.mythicmc.sandboxmc.build.patterns.impl.weighted.menu.entry;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.patterns.impl.weighted.menu.WeightedPatternMenu;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.build.patterns.impl.weighted.WeightedPattern;
import com.mythicmc.sandboxmc.build.support.WeightedEntry;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;


public class DeleteWeightedEntryButton implements ChestButton {
    private final WeightedEntryMenu menu;
    private final WeightedEntry<CreativePattern> entry;

    public DeleteWeightedEntryButton(WeightedEntryMenu menu, WeightedEntry<CreativePattern> entry) {
        this.menu = menu;
        this.entry = entry;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        if (menu.getParentPattern().size() <= 1) {
            return;
        }

        BuildPlayer player = BuildPlayer.of(p);

        WeightedPatternMenu patternMenu = menu.getParent();
        WeightedPattern pattern = patternMenu.getPattern();
        pattern.remove(entry.type());

        patternMenu.updateAndDisplay(player, pattern);
    }

    @Override
    public ItemStack renderButton(Player player) {
        if (menu.getParentPattern().size() <= 1) {
            return ItemStack.AIR;
        }

        Component name = MiniText.mm(Strings.text("build.patterns.impl.weighted.menu.entry.delete-weighted-entry-button.title"));

        Lore lore = new Lore();
        lore.wrap(Strings.text("build.patterns.impl.weighted.menu.entry.delete-weighted-entry-button.lore"));
        lore.addEmpty();
        lore.add(Strings.text("build.patterns.impl.weighted.menu.entry.delete-weighted-entry-button.cta"));

        return MenuStack.of(Material.TNT, name, lore);
    }
}
