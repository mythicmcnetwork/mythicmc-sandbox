package com.mythicmc.sandboxmc.build.commands.enderchest;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.CreativeExecutor;
import com.mythicmc.sandboxmc.build.menu.CreativeMainMenu;
import com.mythicmc.sandboxmc.build.menu.enderchest.EnderChestMenu;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.CommandContext;
import org.jetbrains.annotations.NotNull;

public class EnderChestCommand extends Command {
    public static final String LABEL = "enderchest";
    public static final String LABEL_SHORT = "echest";
    public static final String ONE = "e";

    public EnderChestCommand() {
        super(LABEL, LABEL_SHORT, ONE);

        setDefaultExecutor(new CreativeExecutor() {
            @Override
            public void apply(@NotNull BuildPlayer player, @NotNull CommandContext context) {
                CreativeMainMenu mainMenu = new CreativeMainMenu(player);
                new EnderChestMenu(mainMenu, player).display(player.getPlayer());
            }
        });

        addSubcommand(new EnderChestSaveCommand());
    }
}
