package com.mythicmc.sandboxmc.build.commands.preferences;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.CreativeExecutor;
import com.mythicmc.sandboxmc.build.ux.messaging.MsgCat;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.CommandContext;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.arguments.number.ArgumentNumber;
import net.minestom.server.sound.SoundEvent;
import org.jetbrains.annotations.NotNull;


public class SpeedEffectCommand extends Command {
    public static final String LABEL = "speed";

    public static final int MAX = 9;

    public SpeedEffectCommand() {
        super(LABEL);

        setDefaultExecutor(new CreativeExecutor() {
            @Override
            public void apply(@NotNull BuildPlayer player, @NotNull CommandContext context) {
                setSpeedEffect(player, -1);
            }

            @Override
            public boolean canRunWithoutBuildPermissions(BuildPlayer player) {
                return true;
            }
        });

        ArgumentNumber<Integer> amplifierArg = ArgumentType.Integer("amplifier").max(MAX);
        addSyntax(new CreativeExecutor() {
            @Override
            public void apply(@NotNull BuildPlayer player, @NotNull CommandContext context) {
                int amplifierInput = context.get(amplifierArg);
                setSpeedEffect(player, amplifierInput);
            }
        }, amplifierArg);
    }

    public static void setSpeedEffect(BuildPlayer player, int amplifier) {
        player.getCreativeStorage().setSpeedEnchant(amplifier);
        player.applyWalkSpeedFromStorage();
        if (amplifier < 0) {
            player.msg().send(MsgCat.PREFERENCE,
                    NamedTextColor.DARK_BLUE, Strings.text("build.commands.preferences.speed-effect-command.removed.title"), MiniText.mm(Strings.text("build.commands.preferences.speed-effect-command.removed.message")),
                    SoundEvent.BLOCK_RESPAWN_ANCHOR_DEPLETE, 2f);
        } else {
            double pitch = 0.9 + (amplifier / 8.0);
            player.msg().send(MsgCat.PREFERENCE,
                    NamedTextColor.BLUE, Strings.text("build.commands.preferences.speed-effect-command.set.title"), MiniText.mm(Strings.text("build.commands.preferences.speed-effect-command.set.message", "amplifier", amplifier)),
                    SoundEvent.ENTITY_PUFFER_FISH_BLOW_OUT, pitch);
        }
    }
}
