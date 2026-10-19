package com.mythicmc.sandboxmc.build.commands.world;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.CreativeExecutor;
import com.mythicmc.sandboxmc.build.menu.worldadmin.WorldAdminMenu;
import com.mythicmc.sandboxmc.build.menu.worldadmin.time.TimeChange;
import com.mythicmc.sandboxmc.build.menu.worldadmin.time.WorldTimeMenu;
import com.mythicmc.sandboxmc.build.menu.worldadmin.time.preset.PresetTime;
import com.mythicmc.sandboxmc.build.storage.datainworld.world.CreativeTimeStorage;
import com.mythicmc.sandboxmc.build.tools.CreativeToolType;
import com.mythicmc.sandboxmc.build.ux.messaging.MsgCat;
import com.mythicmc.sandboxmc.build.ux.messaging.SentMessage;
import com.mythicmc.sandboxmc.core.gui.support.NumberFmt;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.CommandContext;
import net.minestom.server.command.builder.arguments.ArgumentEnum;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.arguments.number.ArgumentDouble;
import net.minestom.server.command.builder.arguments.number.ArgumentInteger;
import net.minestom.server.sound.SoundEvent;
import org.jetbrains.annotations.NotNull;


public class TimeCommand extends Command {
    public static final String LABEL = "time";

    public TimeCommand() {
        super(LABEL);

        setDefaultExecutor(new CreativeExecutor() {
            @Override
            public void apply(@NotNull BuildPlayer player, @NotNull CommandContext context) {
                WorldAdminMenu adminMenu = new WorldAdminMenu(player.createMainMenu());
                new WorldTimeMenu(adminMenu).display(player.getPlayer());
            }
        });

        ArgumentEnum<PresetTime> presetArg = ArgumentType.Enum("time preset", PresetTime.class);
        addSyntax(new CreativeExecutor() {
            @Override
            public void apply(@NotNull BuildPlayer player, @NotNull CommandContext context) {
                PresetTime preset = context.get(presetArg);
                setTime(player, preset.getMcTime());
            }
        }, ArgumentType.Literal("set"), presetArg);

        addSyntax(new CreativeExecutor() {
            @Override
            public void apply(@NotNull BuildPlayer player, @NotNull CommandContext context) {
                long time = player.getInstance().getTime() % 24_000;
                player.sendPit(NamedTextColor.GREEN, Strings.text("build.commands.world.time-command.get.title"), MiniText.mm(Strings.text("build.commands.world.time-command.get.message", "time", time)));
            }
        }, ArgumentType.Literal("get"));

        ArgumentInteger timeArg = ArgumentType.Integer("time (between 0 and 24000)");
        addSyntax(new CreativeExecutor() {
            @Override
            public void apply(@NotNull BuildPlayer player, @NotNull CommandContext context) {
                setTime(player, context.get(timeArg));
            }
        }, ArgumentType.Literal("set"), timeArg);

        ArgumentDouble rateArg = ArgumentType.Double("rate (time per second)");
        addSyntax(new CreativeExecutor() {
            @Override
            public void apply(@NotNull BuildPlayer player, @NotNull CommandContext context) {
                double rate = context.get(rateArg) / 20;
                setRate(player, rate);
            }
        }, ArgumentType.Literal("setrate"), rateArg);
    }

    public static void setTime(BuildPlayer player, int time) {
        if (!player.canEditWorld(true)) {
            return;
        }

        CreativeTimeStorage timeStorage = player.getInstance().getWorldStorage().getTime();

        TimeChange.Time timeBefore = new TimeChange.Time(timeStorage.getTime(), timeStorage.getTimeRate());

        timeStorage.setTime(time);
        player.getInstance().setTime(time);

        TimeChange.Time timeAfter = new TimeChange.Time(timeStorage.getTime(), timeStorage.getTimeRate());

        SentMessage msg = player.broadcast().send(MsgCat.WORLD,
                NamedTextColor.GREEN, Strings.text("build.commands.world.time-command.set.title"), MiniText.mm(Strings.text("build.commands.world.time-command.set.message", "time", time)),
                SoundEvent.ENTITY_WOLF_WHINE, 2.0 - (time / 1000.0) * (0.9 / 24));

        player.addToHistory(CreativeToolType.TIME, Strings.text("build.commands.world.time-command.set.history-title"), msg, new TimeChange(timeBefore, timeAfter));
    }

    public static void setRate(BuildPlayer player, double timeRate) {
        if (!player.canEditWorld(true)) {
            return;
        }
        timeRate = Math.clamp(timeRate, -24_000, 24_000);

        CreativeTimeStorage timeStorage = player.getInstance().getWorldStorage().getTime();

        TimeChange.Time timeBefore = new TimeChange.Time(timeStorage.getTime(), timeStorage.getTimeRate());

        timeStorage.setTimeRate(timeRate);

        TimeChange.Time timeAfter = new TimeChange.Time(timeStorage.getTime(), timeStorage.getTimeRate());

        SentMessage msg = player.broadcast().send(MsgCat.WORLD,
                NamedTextColor.GREEN, Strings.text("build.commands.world.time-command.set.title"), MiniText.mm(Strings.text("build.commands.world.time-command.set-rate.message", "rate", NumberFmt.TWO_DECIMAL.format(timeRate * 20))),
                SoundEvent.ENTITY_GOAT_SCREAMING_AMBIENT, Pitch.rng(1.8, 0.2), 0.6);

        player.addToHistory(CreativeToolType.TIME, Strings.text("build.commands.world.time-command.set-rate.history-title"), msg, new TimeChange(timeBefore, timeAfter));
    }
}
