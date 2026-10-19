package com.mythicmc.sandboxmc.build.tools.snipe.settings.menu;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.snipe.SnipeCommand;
import com.mythicmc.sandboxmc.build.menu.preferences.numberinput.legacy.NumberInput;
import com.mythicmc.sandboxmc.build.menu.preferences.numberinput.legacy.NumberInputButton;
import com.mythicmc.sandboxmc.build.tools.menus.ToolDataType;
import com.mythicmc.sandboxmc.build.tools.snipe.settings.SnipePlayerStorage;
import com.mythicmc.sandboxmc.build.ux.messaging.MsgCat;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.core.gui.support.NumberFmt;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.item.Material;


public class RangeInputButton extends NumberInputButton {
    public static final NumberInput INPUT = new NumberInput(
            Material.CROSSBOW, NamedTextColor.GREEN, null,
            Strings.text("build.tools.snipe.settings.menu.range-input-button.name"),
            MiniText.wrap(Strings.text("build.tools.snipe.settings.menu.range-input-button.description")),
            (String.valueOf(SnipeCommand.LABEL) + " <range>"), ToolDataType.PLAYER_BOUND,
            SnipePlayerStorage.DEFAULT_RANGE,
            0, 80,
            p -> p.getCreativeStorage().getSnipe().getRange(),
            (p, range) -> p.getCreativeStorage().getSnipe().setRange(range));

    public RangeInputButton(int slot) {
        super(slot, INPUT);
    }

    @Override
    public Component getYourLine(BuildPlayer player, double playerValue) {
        return MiniText.mm(Strings.text("build.tools.snipe.settings.menu.range-input-button.your-line", "value", formatValue(playerValue)));
    }

    @Override
    public String formatValue(double value) {
        return Strings.text("build.tools.snipe.settings.menu.range-input-button.format-value", "value", NumberFmt.ONE_DECIMAL.format(value));
    }

    @Override
    public boolean showDefault() {
        return false;
    }

    @Override
    public void onSetValue(BuildPlayer player, String colorHex, double before, double after) {
        player.msg().send(MsgCat.TOOL,
                number.textColor(), number.name(), MiniText.mm(Strings.text("build.tools.snipe.settings.menu.range-input-button.adjusted",
                        "before", formatValue(before), "color", colorHex, "after", formatValue(after))));
        player.getSnipe().playRangeSound(after);
    }
}
