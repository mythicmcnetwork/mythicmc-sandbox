package com.mythicmc.sandboxmc.build.commands.tools.api.give;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.CreativeExecutor;
import com.mythicmc.sandboxmc.build.tools.CreativeTool;
import com.mythicmc.sandboxmc.build.tools.CreativeToolType;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.command.builder.CommandContext;
import org.jetbrains.annotations.NotNull;


public class GiveToolExecutor extends CreativeExecutor {
    private final CreativeTool<?, ?> tool;

    public GiveToolExecutor(CreativeTool<?, ?> tool) {
        this.tool = tool;
    }

    @Override
    public void apply(@NotNull BuildPlayer player, @NotNull CommandContext context) {
        boolean canEdit = player.canEditWorld();

        CreativeToolType toolType = tool.getType();
        if (!toolType.canInstantiate()) {
            player.sendPit(NamedTextColor.RED, Strings.text("build.commands.tools.api.give.give-tool-executor.cant.title"), MiniText.mm(Strings.text("build.commands.tools.api.give.give-tool-executor.cant-spawn.message")));
            return;
        }

        if (!canEdit && !toolType.isAvailableWithoutBuildPerms()) {
            player.sendPit(NamedTextColor.RED, Strings.text("build.commands.tools.api.give.give-tool-executor.cant.title"), MiniText.mm(Strings.text("build.commands.tools.api.give.give-tool-executor.no-perms.message")));
            return;
        }

        tool.giveToPlayer(player);
    }

    @Override
    public boolean canRunWithoutBuildPermissions(BuildPlayer player) {
        return true;
    }
}
