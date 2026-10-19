package com.mythicmc.sandboxmc.build.patterns.impl.weighted.menu.entry;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.blocks.family.ColorFamily;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.patterns.impl.weighted.menu.WeightedPatternMenu;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.build.patterns.impl.SingleBlockPattern;
import com.mythicmc.sandboxmc.build.patterns.impl.weighted.WeightedPattern;
import com.mythicmc.sandboxmc.build.support.RandUtil;
import com.mythicmc.sandboxmc.build.support.WeightedEntry;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;


public class AddWeightedEntryButton implements ChestButton {
    private final WeightedPatternMenu menu;

    public AddWeightedEntryButton(WeightedPatternMenu menu) {
        this.menu = menu;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = BuildPlayer.of(p);

        CreativePattern defaultPattern = computePatternToAdd();
        WeightedEntry<CreativePattern> entry = new WeightedEntry<>(defaultPattern, 10);

        WeightedPattern pattern = menu.getPattern();
        pattern.put(entry);

        menu.update(player, pattern);
        new WeightedEntryMenu(menu, entry).display(player.getPlayer());
    }

    private CreativePattern computePatternToAdd() {
        Set<ColorFamily> available = new HashSet<>(ColorFamily.getAll());
        Set<ColorFamily> used = menu.getPattern().children().stream()
                .map(p -> p instanceof SingleBlockPattern single ? single.getBlock() : null)
                .map(ColorFamily::getFamily)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Set<ColorFamily> unused = new HashSet<>(available);
        unused.removeAll(used);
        if (unused.isEmpty()) {
            unused = available;
        }
        ColorFamily color = RandUtil.getRandom(new ArrayList<>(unused));
        return new SingleBlockPattern(color.woolBlock());
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm(Strings.text("build.patterns.impl.weighted.menu.entry.add-weighted-entry-button.title"));

        Lore lore = new Lore();
        lore.wrap(Strings.text("build.patterns.impl.weighted.menu.entry.add-weighted-entry-button.lore"));
        lore.addEmpty();
        lore.add(Strings.text("build.patterns.impl.weighted.menu.entry.add-weighted-entry-button.cta"));

        return MenuStack.of(Material.LIME_CONCRETE, name, lore);
    }
}
