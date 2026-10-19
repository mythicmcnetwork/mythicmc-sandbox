package com.mythicmc.sandboxmc.build.patterns.impl.grid.menu;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import com.mythicmc.sandboxmc.core.gui.signui.input.SignUXNumberInput;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.patterns.impl.grid.GridAxis;
import com.mythicmc.sandboxmc.build.patterns.impl.grid.GridPattern;
import com.mythicmc.sandboxmc.build.tools.menus.ToolDataType;
import com.mythicmc.sandboxmc.build.support.Axis;
import com.mythicmc.sandboxmc.core.gui.support.NumberFmt;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;


public class SetAllAxisSpacingButton implements ChestButton {
    private final GridPatternMenu menu;

    public SetAllAxisSpacingButton(GridPatternMenu menu) {
        this.menu = menu;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = BuildPlayer.of(p);

        int min = 1;
        int max = GridAxis.MAX_SPACING;

        String[] displayLines = SignUX.inputLines(Strings.text("build.patterns.impl.grid.menu.set-all-axis-spacing-button.sign-title"), min, max, NumberFmt.ONE_DECIMAL);
        SignUX.display(player.getPlayer(), displayLines, new SignUXNumberInput().bounds(min, max).build(player.getPlayer(), input -> {
            setValue(player, input.intValue());
        }));
    }

    private void setValue(BuildPlayer player, int value) {
        GridPattern pattern = menu.getPattern();

        for (Axis axis : Axis.values()) {
            GridAxis gridAxis = pattern.getAxis(axis).withSpacing(value);
            pattern = pattern.withAxis(gridAxis);
        }

        menu.updateAndDisplay(player, pattern);

        ToolDataType.PATTERN_BOUND.sendMsg(player, MiniText.mm(Strings.text("build.patterns.impl.grid.menu.set-all-axis-spacing-button.spacing-set", "value", value)),
                SoundEvent.BLOCK_NOTE_BLOCK_BELL, 1.1, 0.7);
    }

    @Override
    public ItemStack renderButton(Player p) {
        Component name = MiniText.mm(Strings.text("build.patterns.impl.grid.menu.set-all-axis-spacing-button.title"));

        Lore lore = new Lore();
        lore.add(ToolDataType.PATTERN_BOUND.getLoreSubtitle());
        lore.addEmpty();

        lore.wrap(Strings.text("build.patterns.impl.grid.menu.set-all-axis-spacing-button.description"));
        lore.addEmpty();

        lore.add(Strings.text("build.patterns.impl.grid.menu.set-all-axis-spacing-button.click-edit"));

        return MenuStack.of(Material.KELP, name, lore);
    }
}
