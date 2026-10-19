package com.mythicmc.sandboxmc.build.menu.worldadmin.time;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenuInv;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import com.mythicmc.sandboxmc.core.gui.signui.input.SignUXNumberInput;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.world.TimeCommand;
import com.mythicmc.sandboxmc.build.storage.datainworld.world.CreativeTimeStorage;
import com.mythicmc.sandboxmc.core.gui.support.NumberFmt;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;


public class TimeRateButton implements ChestButton {
    private final int slot;

    public TimeRateButton(int slot) {
        this.slot = slot;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = BuildPlayer.of(p);

        if (click.isRightClick() && player.getInstance().getWorldStorage().getTime().getTimeRate() != 0) {
            TimeCommand.setRate(player, 0);
            ChestMenuInv.rerender(p);
            return;
        }

        String[] displayLines = SignUX.inputLines(Strings.text("build.menu.worldadmin.time.time-rate-button.sign-prompt-label"),
                Strings.text("build.menu.worldadmin.time.time-rate-button.sign-prompt-unit"));
        SignUX.display(player.getPlayer(), displayLines, new SignUXNumberInput().bounds(-24_000, 24_000).build(player.getPlayer(), timeRate -> {
            timeRate /= 20;
            TimeCommand.setRate(player, timeRate);
        }));
    }

    @Override
    public ItemStack renderButton(Player p) {
        BuildPlayer player = BuildPlayer.of(p);

        Component name = MiniText.mm(Strings.text("build.menu.worldadmin.time.time-rate-button.title"));

        Lore lore = new Lore();
        lore.wrap(Strings.text("build.menu.worldadmin.time.time-rate-button.lore.body"));
        lore.add(Strings.text("build.menu.worldadmin.time.time-rate-button.lore.hint"));
        lore.addEmpty();

        double rate = player.getInstance().getWorldStorage().getTime().getTimeRate();
        if (rate == 0.0) {
            lore.add(MiniText.mm(Strings.text("build.menu.worldadmin.time.time-rate-button.lore.frozen")));
        } else {
            lore.add(MiniText.mm(Strings.text("build.menu.worldadmin.time.time-rate-button.lore.rate", "rate", NumberFmt.TWO_DECIMAL.format(rate * 20))));
        }
        if (rate != CreativeTimeStorage.DEFAULT_RATE) {
            lore.add(MiniText.mm(Strings.text("build.menu.worldadmin.time.time-rate-button.lore.default", "value", NumberFmt.ONE_DECIMAL.format(CreativeTimeStorage.DEFAULT_RATE_PER_SECOND))));
        }
        lore.addEmpty();

        if (rate == 0) {
            lore.add(MiniText.mm(Strings.text("build.menu.worldadmin.time.time-rate-button.lore.click-set")));
        } else {
            lore.add(MiniText.mm(Strings.text("build.menu.worldadmin.time.time-rate-button.lore.click-freeze")));
            lore.add(MiniText.mm(Strings.text("build.menu.worldadmin.time.time-rate-button.lore.click-set-alt")));
        }

        return MenuStack.of(Material.HONEYCOMB, name, lore);
    }
}
