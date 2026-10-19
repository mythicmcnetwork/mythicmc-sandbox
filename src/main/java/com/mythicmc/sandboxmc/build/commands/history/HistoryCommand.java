package com.mythicmc.sandboxmc.build.commands.history;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.CreativeExecutor;
import com.mythicmc.sandboxmc.build.menu.CreativeMainMenu;
import com.mythicmc.sandboxmc.build.menu.history.HistoryMenu;
import com.mythicmc.sandboxmc.build.tools.impl.history.HistoryTool;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.CommandContext;
import org.jetbrains.annotations.NotNull;

public class HistoryCommand extends Command {
    public static final String LABEL = "history";

    public HistoryCommand() {
        super(LABEL);

        setDefaultExecutor(new CreativeExecutor() {
            @Override
            public void apply(@NotNull BuildPlayer player, @NotNull CommandContext context) {
                openHistoryMenu(player);
            }
        });
    }

    public static void openHistoryMenu(BuildPlayer player) {
        HistoryTool historyTool = player.getCreative().getHistoryTool();
        CreativeMainMenu mainMenu = new CreativeMainMenu(player);
        new HistoryMenu(historyTool, mainMenu, player).display(player.getPlayer());
    }
}
