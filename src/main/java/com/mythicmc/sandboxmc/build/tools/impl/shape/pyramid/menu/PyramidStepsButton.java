package com.mythicmc.sandboxmc.build.tools.impl.shape.pyramid.menu;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.menu.preferences.numberinput.ItemBoundNumberButton;
import com.mythicmc.sandboxmc.build.menu.preferences.numberinput.NumberInput;
import com.mythicmc.sandboxmc.build.tools.impl.shape.pyramid.PyramidToolSettings;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;


public class PyramidStepsButton extends ItemBoundNumberButton<PyramidToolSettings> {
    public PyramidStepsButton(int slot, PyramidToolMenu menu, NumberInput<PyramidToolSettings> number) {
        super(slot, menu, number);
    }

    @Override
    public Component getYourLine(BuildPlayer player, double playerValue) {
        return MiniText.mm(Strings.text("build.tools.impl.shape.pyramid.menu.pyramid-steps-button.line", "steps", formatValue(playerValue)));
    }

    @Override
    protected Lore createExtraLore(BuildPlayer player, double playerValue) {
        if (playerValue < 30) {
            return super.createExtraLore(player, playerValue);
        }
        return new Lore().wrap(Strings.text("build.tools.impl.shape.pyramid.menu.pyramid-steps-button.lots"));
    }
}
