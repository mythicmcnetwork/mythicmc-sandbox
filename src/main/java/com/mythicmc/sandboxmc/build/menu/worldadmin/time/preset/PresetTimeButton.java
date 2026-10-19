package com.mythicmc.sandboxmc.build.menu.worldadmin.time.preset;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.world.TimeCommand;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;


public class PresetTimeButton implements ChestButton {
    private final PresetTime presetTime;
    private final Material icon;

    public PresetTimeButton(PresetTime presetTime, Material icon) {
        this.presetTime = presetTime;
        this.icon = icon;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = BuildPlayer.of(p);

        TimeCommand.setTime(player, presetTime.getMcTime());
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm("<title>" + String.valueOf(presetTime.getLabel()));

        Lore lore = new Lore();
        lore.add(MiniText.mm(Strings.text("build.menu.worldadmin.time.preset.preset-time-button.cmd-lore",
                "label", TimeCommand.LABEL, "time", presetTime.getMcTime())));
        lore.addEmpty();
        lore.wrap("<gray>" + String.valueOf(presetTime.getDescription()));
        lore.addEmpty();
        lore.add(MiniText.mm(Strings.text("build.menu.worldadmin.time.preset.preset-time-button.mc-time",
                "time", presetTime.getMcTime())));
        lore.addEmpty();
        lore.add(MiniText.mm(Strings.text("build.menu.worldadmin.time.preset.preset-time-button.click-set")));

        return MenuStack.of(icon, name, lore);
    }
}
