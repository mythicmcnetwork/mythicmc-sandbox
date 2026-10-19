package com.mythicmc.sandboxmc.build.patterns.impl.weighted.menu.entry;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import com.mythicmc.sandboxmc.core.gui.signui.input.SignUXNumberInput;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.build.support.weighted.EntryInWeightedTable;
import com.mythicmc.sandboxmc.build.support.WeightedEntry;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;


public class EditWeightButton implements ChestButton {
    private final WeightedEntryMenu menu;
    private final WeightedEntry<CreativePattern> entry;

    public static final int RIGHT_CLICK_ADD = 10;

    public EditWeightButton(WeightedEntryMenu menu) {
        this.menu = menu;
        this.entry = menu.getEntry();
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = BuildPlayer.of(p);
        if (click.isRightClick()) {
            int weight = entry.weight();
            weight = weight <= 0
                    ? RIGHT_CLICK_ADD
                    : weight + RIGHT_CLICK_ADD;
            onInput(player, weight);
            player.playSound(SoundEvent.BLOCK_NOTE_BLOCK_BASEDRUM, 0.6f + 0.03f * weight);
        } else {
            String[] inputLines = SignUX.inputLines(
                    Strings.text("build.patterns.impl.weighted.menu.entry.edit-weight-button.sign.title"),
                    Strings.text("build.patterns.impl.weighted.menu.entry.edit-weight-button.sign.subtitle"));
            SignUX.display(player.getPlayer(), inputLines, new SignUXNumberInput().min(1)
                    .build(player.getPlayer(), input -> onInput(player, input.intValue())));
        }
    }

    public void onInput(BuildPlayer player, int weight) {
        WeightedEntry<CreativePattern> updated = menu.getEntry().withWeight(weight);
        menu.updateEntryAndDisplay(player, updated);
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm(Strings.text("build.patterns.impl.weighted.menu.entry.edit-weight-button.title"));

        Lore lore = new Lore();
        lore.wrap(Strings.text("build.patterns.impl.weighted.menu.entry.edit-weight-button.lore"));
        lore.addEmpty();

        int weight = entry.weight();
        long total = menu.getTotalWeight();
        if (weight > 0) {
            lore.add(EntryInWeightedTable.weightLore(weight, total));
            lore.addEmpty();

            lore.add(MiniText.mm(Strings.text("build.patterns.impl.weighted.menu.entry.edit-weight-button.hint.add", "n", RIGHT_CLICK_ADD)));
            lore.add(Strings.text("build.patterns.impl.weighted.menu.entry.edit-weight-button.hint.edit"));
        } else {
            lore.add(Strings.text("build.patterns.impl.weighted.menu.entry.edit-weight-button.no-weight"));
            lore.addEmpty();
            lore.add(MiniText.mm(Strings.text("build.patterns.impl.weighted.menu.entry.edit-weight-button.hint.add", "n", RIGHT_CLICK_ADD)));
            lore.add(Strings.text("build.patterns.impl.weighted.menu.entry.edit-weight-button.hint.set"));
        }

        return MenuStack.of(Material.ANVIL, name, lore);
    }
}
