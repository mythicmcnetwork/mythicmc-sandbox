package com.mythicmc.sandboxmc.build.menu.worldadmin.weather;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenuInv;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import com.mythicmc.sandboxmc.core.gui.signui.input.SignUXNumberInput;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.world.WeatherCommand;
import com.mythicmc.sandboxmc.core.gui.support.NumberFmt;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;


public class RainLevelButton implements ChestButton {
    public static final double MIN_RAIN = 0;
    public static final double MAX_RAIN = 1.0;

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = BuildPlayer.of(p);

        String[] displayLines = SignUX.inputLines(Strings.text("build.menu.worldadmin.weather.rain-level-button.sign-title"),
                Strings.text("build.menu.worldadmin.weather.rain-level-button.sign-range", "min", (int) MIN_RAIN, "max", (int) MAX_RAIN));
        SignUX.display(player.getPlayer(), displayLines, new SignUXNumberInput().bounds(MIN_RAIN, MAX_RAIN).build(player.getPlayer(), input -> {
            WeatherCommand.setRainLevel(player, input);
            ChestMenuInv.rerender(player.getPlayer());
        }));
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm(Strings.text("build.menu.worldadmin.weather.rain-level-button.title"));

        Lore lore = new Lore();
        lore.wrap(Strings.text("build.menu.worldadmin.weather.rain-level-button.description"));
        lore.addEmpty();
        lore.wrap(Strings.text("build.menu.worldadmin.weather.rain-level-button.range-hint"));
        lore.addEmpty();

        float rainLevel = player.getInstance().getWeather().rainLevel();
        lore.add(MiniText.mm(Strings.text("build.menu.worldadmin.weather.rain-level-button.level",
                "level", NumberFmt.TWO_DECIMAL.format(rainLevel))));
        lore.addEmpty();

        lore.add(Strings.text("build.menu.worldadmin.weather.rain-level-button.click-edit"));

        return MenuStack.of(Material.WATER_BUCKET, name, lore);
    }
}
