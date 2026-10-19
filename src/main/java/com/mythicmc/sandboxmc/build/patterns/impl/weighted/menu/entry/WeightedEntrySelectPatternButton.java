package com.mythicmc.sandboxmc.build.patterns.impl.weighted.menu.entry;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.ItemBuilder2;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.menu.patterns.PatternSelectionMenu;
import com.mythicmc.sandboxmc.build.menu.patterns.use.ChoosePatternMenu;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.build.patterns.RecursivePattern;
import com.mythicmc.sandboxmc.build.patterns.impl.SingleBlockPattern;
import com.mythicmc.sandboxmc.build.support.WeightedEntry;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;


public class WeightedEntrySelectPatternButton implements ChestButton {
    private final WeightedEntryMenu menu;
    private final WeightedEntry<CreativePattern> entry;

    public WeightedEntrySelectPatternButton(WeightedEntryMenu menu) {
        this.menu = menu;
        this.entry = menu.getEntry();
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = BuildPlayer.of(p);
        if (click.isRightClick()) {
            handleRightClick(player, click);
        } else {
            new PatternSelectionMenu(menu, this::onChoosePattern)
                    .parent(menu.getParentPattern())
                    .display(p);
        }
    }

    private void handleRightClick(BuildPlayer player, ButtonClick click) {
        CreativePattern pattern = entry.type();
        if (pattern == null || pattern instanceof SingleBlockPattern || !pattern.hasEditMenu()) {
            if (menu.getParentPattern() instanceof RecursivePattern recursive && recursive.hasReachedRecursionLimit()) {
                player.sendPit(NamedTextColor.RED, Strings.text("build.patterns.impl.weighted.menu.entry.weighted-entry-select-pattern-button.pit.title"),
                        MiniText.mm(Strings.text("build.patterns.impl.weighted.menu.entry.weighted-entry-select-pattern-button.pit.body")));
            } else {
                new ChoosePatternMenu(menu, this::onChoosePattern).display(player.getPlayer());
            }
        } else {
            ChestMenu editMenu = pattern.getType().createEditMenu(menu, pattern, this::onChoosePattern);
            editMenu.clickButton(player.getPlayer(), click);
        }
    }

    private void onChoosePattern(BuildPlayer player, CreativePattern pattern) {
        WeightedEntry<CreativePattern> updatedEntry = entry.withType(pattern);
        menu.updateEntryAndDisplay(player, updatedEntry);
    }

    @Override
    public ItemStack renderButton(Player player) {
        CreativePattern pattern = entry.type();

        Component name = MiniText.mm(Strings.text("build.patterns.impl.weighted.menu.entry.weighted-entry-select-pattern-button.title"));

        Lore lore = new Lore();
        lore.wrap(Strings.text("build.patterns.impl.weighted.menu.entry.weighted-entry-select-pattern-button.lore.desc"));
        if (pattern != null) {
            lore.addEmpty();
            lore.add(MiniText.mm(Strings.text("build.patterns.impl.weighted.menu.entry.weighted-entry-select-pattern-button.lore.entry", "name", pattern.getType().getPropertyName())));
            lore.add(pattern.lore());
        }

        lore.addEmpty();
        if (pattern == null || pattern instanceof SingleBlockPattern || !pattern.hasEditMenu()) {
            lore.add(Strings.text("build.patterns.impl.weighted.menu.entry.weighted-entry-select-pattern-button.hint.pick"));
            lore.add(Strings.text("build.patterns.impl.weighted.menu.entry.weighted-entry-select-pattern-button.hint.select-block"));
        } else {
            lore.add(Strings.text("build.patterns.impl.weighted.menu.entry.weighted-entry-select-pattern-button.hint.edit-pattern"));
            lore.add(Strings.text("build.patterns.impl.weighted.menu.entry.weighted-entry-select-pattern-button.hint.select-block"));
        }

        ItemBuilder2 builder = pattern == null
                ? MenuStack.of(Material.PINK_GLAZED_TERRACOTTA)
                : pattern.icon();

        return builder.name(name).lore(lore).build();
    }
}
