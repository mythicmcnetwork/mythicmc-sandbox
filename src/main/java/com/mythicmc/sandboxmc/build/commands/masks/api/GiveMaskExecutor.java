package com.mythicmc.sandboxmc.build.commands.masks.api;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.CreativeExecutor;
import com.mythicmc.sandboxmc.build.masks.MaskType;
import com.mythicmc.sandboxmc.build.masks.MaskWithData;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.command.builder.CommandContext;
import org.jetbrains.annotations.NotNull;


public class GiveMaskExecutor extends CreativeExecutor {
    private final MaskType mask;
    private final boolean negated;

    public GiveMaskExecutor(MaskType<?> mask, boolean negated) {
        this.mask = mask;
        this.negated = negated;
    }

    @Override
    public void apply(@NotNull BuildPlayer player, @NotNull CommandContext context) {
        if (!player.canEditWorld()) {
            player.sendPit(NamedTextColor.RED, Strings.text("build.commands.masks.api.give-mask-executor.cant.title"), MiniText.mm(Strings.text("build.commands.masks.api.give-mask-executor.cant.message")));
            return;
        }

        MaskWithData<?> data = mask.createDefault()
                .withNegated(negated);

        mask.giveToPlayer(player, data);
    }
}
