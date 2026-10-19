package com.mythicmc.sandboxmc.build.menu.worldadmin.time;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import com.mythicmc.sandboxmc.core.gui.signui.input.SignUXNumberInput;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.world.TimeCommand;
import com.mythicmc.sandboxmc.core.gui.support.NumberFmt;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;


public class CustomTimeButton implements ChestButton {
    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = BuildPlayer.of(p);

        int min = 0;
        int max = 24000;

        String[] displayLines = SignUX.inputLines(Strings.text("build.menu.worldadmin.time.custom-time-button.sign-prompt"), min, max, NumberFmt.NO_DECIMAL);
        SignUX.display(player.getPlayer(), displayLines, new SignUXNumberInput().bounds(min, max).build(player.getPlayer(), input -> {
            TimeCommand.setTime(player, input.intValue());
        }));
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm(Strings.text("build.menu.worldadmin.time.custom-time-button.title"));

        Lore lore = new Lore();
        lore.wrap(Strings.text("build.menu.worldadmin.time.custom-time-button.lore.body"));
        lore.addEmpty();
        lore.add(MiniText.mm(Strings.text("build.menu.worldadmin.time.custom-time-button.lore.click")));

        return MenuStack.of(Material.OAK_SIGN, name, lore);
    }
}
