package com.mythicmc.sandboxmc.build.commands.menus;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.CreativeExecutor;
import com.mythicmc.sandboxmc.build.menu.CreativeMainMenu;
import com.mythicmc.sandboxmc.build.menu.worldadmin.WorldAdminMenu;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.CommandContext;
import org.jetbrains.annotations.NotNull;

public class WorldAdminCommand extends Command {
    public static final String LABEL = "worldadmin";

    public WorldAdminCommand() {
        super(LABEL);
        setDefaultExecutor(new CreativeExecutor() {
            @Override
            public void apply(@NotNull BuildPlayer player, @NotNull CommandContext context) {
                CreativeMainMenu mainMenu = new CreativeMainMenu(player);
                WorldAdminMenu adminMenu = new WorldAdminMenu(mainMenu);
                adminMenu.display(player.getPlayer());
            }
        });
    }
}
