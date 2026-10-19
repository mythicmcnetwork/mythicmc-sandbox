package com.mythicmc.sandboxmc.build.commands;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.command.CommandSender;
import net.minestom.server.command.builder.CommandContext;
import net.minestom.server.command.builder.CommandExecutor;
import net.minestom.server.sound.SoundEvent;
import org.jetbrains.annotations.NotNull;


public abstract class CreativeExecutor implements CommandExecutor {
    @Override
    public final void apply(@NotNull CommandSender sender, @NotNull CommandContext context) {
        if (!(sender instanceof net.minestom.server.entity.Player mcPlayer)) {
            sender.sendMessage(MiniText.mm(Strings.text("build.commands.creative-executor.not-player")));
            return;
        }
        BuildPlayer player = BuildPlayer.of(mcPlayer);

        boolean hasEditPerm = player.canEditWorld();
        if (!hasEditPerm && !canRunWithoutBuildPermissions(player)) {
            player.playSound(SoundEvent.BLOCK_NOTE_BLOCK_BIT, Pitch.base(0.5).addRand(0.45));
            player.sendPit(NamedTextColor.RED, Strings.text("build.commands.creative-executor.no-permission-title"),
                    MiniText.mm(Strings.text("build.commands.creative-executor.no-permission-message")));
            return;
        }

        apply(player, context);
    }

    public abstract void apply(@NotNull BuildPlayer player, @NotNull CommandContext context);

    public boolean canRunWithoutBuildPermissions(BuildPlayer player) {
        return false;
    }
}
