package com.mythicmc.sandboxmc.build.menu.preferences.numberinput;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenuInv;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import com.mythicmc.sandboxmc.core.gui.signui.input.SignUXNumberInput;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.tools.menus.ToolDataType;
import com.mythicmc.sandboxmc.core.gui.support.NumberFmt;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;

import java.util.ArrayList;
import java.util.List;


public abstract class AbstractNumberInputButton<Data> implements ChestButton {
    protected final int slot;
    protected final ToolDataType dataType;
    protected final NumberInput<Data> number;

    private String shortHand = null;

    public AbstractNumberInputButton(int slot, ToolDataType dataType, NumberInput<Data> number) {
        this.slot = slot;
        this.dataType = dataType;
        this.number = number;
    }

    public AbstractNumberInputButton<Data> withShortHand(String shorthand) {
        this.shortHand = shorthand;
        return this;
    }

    @Override
    public final void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = BuildPlayer.of(p);

        double playerValue = getValue(player);
        if (playerValue != number.defaultValue() && click.isRightClick() && canRightClickToReset()) {
            setValue(player, number.defaultValue());
            ChestMenuInv.rerenderButton(slot, player.getPlayer());
            return;
        }

        double min = number.min();
        double max = number.max();

        String[] displayLines = SignUX.inputLines(Strings.text("build.menu.preferences.numberinput.abstract-number-input-button.sign-prompt"), min, max, NumberFmt.ONE_DECIMAL);
        SignUX.display(player.getPlayer(), displayLines, new SignUXNumberInput().bounds(min, max).build(player.getPlayer(), input -> {
            setValue(player, input);
        }));
    }

    public Component getYourLine(BuildPlayer player, double playerValue) {
        String name = shortHand == null ? number.name() : shortHand;
        return MiniText.mm(Strings.text("build.menu.preferences.numberinput.abstract-number-input-button.your-line",
                "name", name, "color", number.textColor().asHexString(), "value", formatValue(playerValue)));
    }

    public String formatValue(double value) {
        return NumberFmt.NO_DECIMAL.format(value);
    }

    protected abstract double getValue(BuildPlayer player);

    protected abstract void setValue(BuildPlayer player, double value);

    @Override
    public final ItemStack renderButton(Player p) {
        BuildPlayer player = BuildPlayer.of(p);

        String colorHex = number.textColor().asHexString();

        Component name = MiniText.mm("<" + String.valueOf(colorHex) + ">" + Strings.text("build.menu.preferences.numberinput.abstract-number-input-button.name", "name", number.name()));

        List<Component> lore = new ArrayList<>();
        lore.add(dataType.getLoreSubtitle());
        lore.add(Component.empty());

        lore.addAll(number.lore());
        lore.add(Component.empty());

        double playerValue = getValue(player);
        lore.add(getYourLine(player, playerValue));
        if (playerValue != number.defaultValue()) {
            lore.addAll(MiniText.wrap(Strings.text("build.menu.preferences.numberinput.abstract-number-input-button.lore.default", "value", formatValue(number.defaultValue()))));
        }

        Lore extraLore = createExtraLore(player, playerValue);
        if (extraLore != null) {
            lore.addAll(extraLore.asList());
        }

        lore.add(Component.empty());
        if (playerValue != number.defaultValue() && canRightClickToReset()) {
            lore.add(MiniText.mm(Strings.text("build.menu.preferences.numberinput.abstract-number-input-button.lore.click-reset")));
            lore.add(MiniText.mm(Strings.text("build.menu.preferences.numberinput.abstract-number-input-button.lore.click-edit-alt")));
        } else {
            lore.add(MiniText.mm(Strings.text("build.menu.preferences.numberinput.abstract-number-input-button.lore.click-edit")));
        }

        return MenuStack.of(number.iconMat())
                .name(name)
                .lore(lore)
                .build();
    }

    protected Lore createExtraLore(BuildPlayer player, double playerValue) {
        return null;
    }

    protected boolean canRightClickToReset() {
        return true;
    }
}
