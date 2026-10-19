package com.mythicmc.sandboxmc.build.menu.preferences.numberinput.legacy;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenuInv;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import com.mythicmc.sandboxmc.core.gui.signui.input.SignUXNumberInput;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.core.gui.support.NumberFmt;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.sound.SoundEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;


public abstract class NumberInputButton implements ChestButton {
    private static final Logger LOG = LoggerFactory.getLogger(NumberInputButton.class);

    private final int slot;
    protected final NumberInput number;

    public NumberInputButton(int slot, NumberInput number) {
        this.slot = slot;
        this.number = number;
    }

    @Override
    public final void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = BuildPlayer.of(p);

        double playerValue = number.getValue().apply(player);
        if (playerValue != number.defaultValue() && click.isRightClick() && canRightClickToReset()) {
            setValue(player, number.defaultValue());
            ChestMenuInv.rerenderButton(slot, player.getPlayer());
            return;
        }

        double min = number.min();
        double max = number.max();

        String[] displayLines = SignUX.inputLines(getSignLine(), min, max, getNumberFormat());
        SignUX.display(player.getPlayer(), displayLines, new SignUXNumberInput().bounds(min, max).build(player.getPlayer(), input -> {
            setValue(player, input);
        }));
    }

    public void setValue(BuildPlayer player, double value) {
        try {
            double before = number.getValue().apply(player);
            number.setValue().accept(player, value);
            String colorHex = number.textColor().asHexString();
            onSetValue(player, colorHex, before, value);
        } catch (Throwable t) {
            LOG.error("Error with input handling", t);
            player.sendPitError(MiniText.mm(Strings.text("build.menu.preferences.numberinput.legacy.number-input-button.error-message")));
            player.closeInventory();
        }
    }

    public Component getYourLine(BuildPlayer player, double playerValue) {
        return MiniText.mm("<gray>" + String.valueOf(number.name()) + ": " + String.valueOf(formatValue(playerValue)));
    }

    public void onSetValue(BuildPlayer player, String colorHex, double before, double after) {
        player.playSound(SoundEvent.BLOCK_NOTE_BLOCK_BELL, 1.1, 0.7);
        if (number.iconText() == null) {
            player.sendPit(number.textColor(), number.name(), MiniText.mm(Strings.text("build.menu.preferences.numberinput.legacy.number-input-button.adjusted-message",
                    "before", formatValue(before), "color", colorHex, "after", formatValue(after))));
        } else {
            player.sendPit(number.textColor(), number.name(), MiniText.mm(Strings.text("build.menu.preferences.numberinput.legacy.number-input-button.adjusted-message-icon",
                    "before", formatValue(before), "color", colorHex, "after", formatValue(after), "icon", number.iconText())));
        }
    }

    public String formatValue(double value) {
        return NumberFmt.NO_DECIMAL.format(value);
    }

    public boolean showDefault() {
        return true;
    }

    public NumberFormat getNumberFormat() {
        return NumberFmt.ONE_DECIMAL;
    }

    public String getSignLine() {
        return Strings.text("build.menu.preferences.numberinput.legacy.number-input-button.sign-prompt");
    }

    @Override
    public final ItemStack renderButton(Player p) {
        BuildPlayer player = BuildPlayer.of(p);

        String colorHex = number.textColor().asHexString();
        String iconText = number.iconText();

        Component name = iconText == null
                ? MiniText.mm("<" + String.valueOf(colorHex) + ">" + Strings.text("build.menu.preferences.numberinput.legacy.number-input-button.name", "name", number.name()))
                : MiniText.mm("<" + String.valueOf(colorHex) + ">" + String.valueOf(iconText) + Strings.text("build.menu.preferences.numberinput.legacy.number-input-button.name-icon", "name", number.name()));

        List<Component> lore = new ArrayList<>();
        if (number.dataType() != null) {
            lore.add(number.dataType().getLoreSubtitle());
        }
        if (number.commandLabel() != null) {
            lore.add(MiniText.mm("<cmd>" + String.valueOf(number.commandLabel())));
        }
        if (!lore.isEmpty()) {
            lore.add(Component.empty());
        }

        lore.addAll(number.lore());
        lore.add(Component.empty());

        double playerValue = number.getValue().apply(player);
        lore.add(getYourLine(player, playerValue));
        if (playerValue != number.defaultValue() && showDefault()) {
            lore.addAll(MiniText.wrap(Strings.text("build.menu.preferences.numberinput.legacy.number-input-button.default", "value", formatValue(number.defaultValue()))));
        }

        Lore extraLore = createExtraLore(player, playerValue);
        if (extraLore != null) {
            lore.addAll(extraLore.asList());
        }

        lore.add(Component.empty());
        if (playerValue != number.defaultValue() && canRightClickToReset()) {
            lore.add(MiniText.mm(Strings.text("build.menu.preferences.numberinput.legacy.number-input-button.lore.click-reset")));
            lore.add(MiniText.mm(Strings.text("build.menu.preferences.numberinput.legacy.number-input-button.lore.click-edit-alt")));
        } else {
            lore.add(MiniText.mm(Strings.text("build.menu.preferences.numberinput.legacy.number-input-button.lore.click-edit")));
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
