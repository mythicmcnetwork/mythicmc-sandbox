package com.mythicmc.sandboxmc.build.commands.world;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.CreativeInstance;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.CreativeExecutor;
import com.mythicmc.sandboxmc.build.menu.worldadmin.WorldAdminMenu;
import com.mythicmc.sandboxmc.build.menu.worldadmin.weather.RainLevelButton;
import com.mythicmc.sandboxmc.build.menu.worldadmin.weather.ThunderLevelButton;
import com.mythicmc.sandboxmc.build.menu.worldadmin.weather.WeatherChange;
import com.mythicmc.sandboxmc.build.menu.worldadmin.weather.WeatherMenu;
import com.mythicmc.sandboxmc.build.storage.datainworld.world.CreativeWeatherStorage;
import com.mythicmc.sandboxmc.build.tools.CreativeToolType;
import com.mythicmc.sandboxmc.build.ux.messaging.MsgCat;
import com.mythicmc.sandboxmc.build.ux.messaging.SentMessage;
import com.mythicmc.sandboxmc.core.gui.support.NumberFmt;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.CommandContext;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.arguments.number.ArgumentDouble;
import net.minestom.server.instance.Weather;
import net.minestom.server.sound.SoundEvent;
import org.jetbrains.annotations.NotNull;


public class WeatherCommand extends Command {
    public static final String LABEL = "weather";

    public WeatherCommand() {
        super(LABEL);

        setDefaultExecutor(new CreativeExecutor() {
            @Override
            public void apply(@NotNull BuildPlayer player, @NotNull CommandContext context) {
                WorldAdminMenu adminMenu = new WorldAdminMenu(player.createMainMenu());
                new WeatherMenu(adminMenu).display(player.getPlayer());
            }
        });

        addSyntax(new CreativeExecutor() {
            @Override
            public void apply(@NotNull BuildPlayer player, @NotNull CommandContext context) {
                boolean raining = player.getInstance().getWorldStorage().getWeather().getRainLevel() != 0;
                setRaining(player, !raining);
            }
        }, ArgumentType.Literal("rain"));

        ArgumentDouble rainLevelArg = ArgumentType.Double(("rain level (between " + String.valueOf((int) RainLevelButton.MIN_RAIN) + " and " + String.valueOf((int) RainLevelButton.MAX_RAIN)));
        addSyntax(new CreativeExecutor() {
            @Override
            public void apply(@NotNull BuildPlayer player, @NotNull CommandContext context) {
                double rainLevel = context.get(rainLevelArg);
                rainLevel = Math.clamp(rainLevel, RainLevelButton.MIN_RAIN, RainLevelButton.MAX_RAIN);
                setRainLevel(player, rainLevel);
            }
        }, ArgumentType.Literal("rain"), rainLevelArg);

        ArgumentDouble thunderLevelArg = ArgumentType.Double(("thunder level (between " + String.valueOf((int) ThunderLevelButton.MIN_THUNDER) + " and " + String.valueOf((int) ThunderLevelButton.MAX_THUNDER)));
        addSyntax(new CreativeExecutor() {
            @Override
            public void apply(@NotNull BuildPlayer player, @NotNull CommandContext context) {
                double thunderLevel = context.get(thunderLevelArg);
                thunderLevel = Math.clamp(thunderLevel, ThunderLevelButton.MIN_THUNDER, ThunderLevelButton.MAX_THUNDER);
                setThunderLevel(player, thunderLevel);
            }
        }, ArgumentType.Literal("thunder"), thunderLevelArg);
    }

    public static void setRaining(BuildPlayer player, boolean raining) {
        if (!player.canEditWorld(true)) return;

        CreativeInstance instance = player.getInstance();

        CreativeWeatherStorage weatherStorage = instance.getWorldStorage().getWeather();
        Weather weatherBefore = weatherStorage.asWeather();

        SentMessage msg;
        if (raining) {
            weatherStorage.setRainLevel(1f);


            msg = player.broadcast().send(MsgCat.WORLD,
                    NamedTextColor.BLUE, Strings.text("build.commands.world.weather-command.rain.title"), MiniText.mm(Strings.text("build.commands.world.weather-command.rain.enabled.message", "level", NumberFmt.TWO_DECIMAL.format(1f))),
                    SoundEvent.ENTITY_DOLPHIN_SPLASH, 2.0);
        } else {
            weatherStorage.setRainLevel(0f);

            msg = player.broadcast().send(MsgCat.WORLD,
                    NamedTextColor.BLUE, Strings.text("build.commands.world.weather-command.rain.title"), MiniText.mm(Strings.text("build.commands.world.weather-command.rain.disabled.message", "level", NumberFmt.TWO_DECIMAL.format(0f))),
                    SoundEvent.ENTITY_DOLPHIN_SPLASH, 0.5);
        }

        Weather weatherAfter = weatherStorage.asWeather();
        instance.setWeather(weatherStorage.asWeather(), 1);

        player.addToHistory(CreativeToolType.WEATHER, Strings.text("build.commands.world.weather-command.rain.history-title"), msg, new WeatherChange(weatherBefore, weatherAfter));
    }

    public static void setRainLevel(BuildPlayer player, double mcRainLevel) {
        if (!player.canEditWorld(true)) return;
        mcRainLevel = Math.clamp(mcRainLevel, 0.0, 1.0);

        CreativeInstance instance = player.getInstance();

        CreativeWeatherStorage weatherStorage = instance.getWorldStorage().getWeather();
        Weather weatherBefore = weatherStorage.asWeather();

        weatherStorage.setRainLevel((float) mcRainLevel);
        Weather weatherAfter = weatherStorage.asWeather();
        instance.setWeather(weatherAfter, 1);

        SentMessage msg = player.msg().send(MsgCat.WORLD,
                NamedTextColor.BLUE, Strings.text("build.commands.world.weather-command.rain-level.title"), MiniText.mm(Strings.text("build.commands.world.weather-command.rain-level.message", "level", NumberFmt.TWO_DECIMAL.format(mcRainLevel))),
                SoundEvent.ENTITY_DOLPHIN_SPLASH, Pitch.range(mcRainLevel, -1, 10));

        player.addToHistory(CreativeToolType.WEATHER, Strings.text("build.commands.world.weather-command.rain-level.history-title"), msg, new WeatherChange(weatherBefore, weatherAfter));
    }

    public static void setThunderLevel(BuildPlayer player, double mcThunderLevel) {
        if (!player.canEditWorld(true)) return;
        mcThunderLevel = Math.clamp(mcThunderLevel, 0.0, 1.0);

        CreativeInstance instance = player.getInstance();

        CreativeWeatherStorage weatherStorage = instance.getWorldStorage().getWeather();
        Weather weatherBefore = weatherStorage.asWeather();

        weatherStorage.setThunderLevel((float) mcThunderLevel);
        Weather weatherAfter = weatherStorage.asWeather();
        instance.setWeather(weatherAfter, 1);

        SentMessage msg = player.msg().send(MsgCat.WORLD,
                NamedTextColor.YELLOW, Strings.text("build.commands.world.weather-command.thunder-level.title"), MiniText.mm(Strings.text("build.commands.world.weather-command.thunder-level.message", "level", NumberFmt.TWO_DECIMAL.format(mcThunderLevel))),
                SoundEvent.ITEM_TRIDENT_THUNDER, 1.9, 0.3);

        player.addToHistory(CreativeToolType.WEATHER, Strings.text("build.commands.world.weather-command.thunder-level.history-title"), msg, new WeatherChange(weatherBefore, weatherAfter));
    }
}
