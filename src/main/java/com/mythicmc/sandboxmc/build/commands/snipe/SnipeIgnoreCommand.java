package com.mythicmc.sandboxmc.build.commands.snipe;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.CreativeExecutor;
import com.mythicmc.sandboxmc.build.menu.preferences.toggles.PlayerStorageToggleButton;
import com.mythicmc.sandboxmc.build.tools.snipe.settings.menu.SnipeSettingsMenu;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.CommandContext;
import org.jetbrains.annotations.NotNull;

public class SnipeIgnoreCommand extends Command {
    public static final String LABEL = "ignore";
    public static final String FULL = SnipeCommand.LABEL + " " + LABEL;

    public SnipeIgnoreCommand() {
        super(LABEL);

        setDefaultExecutor(new CreativeExecutor() {
            @Override
            public void apply(@NotNull BuildPlayer player, @NotNull CommandContext context) {
                new PlayerStorageToggleButton(0, SnipeSettingsMenu.IGNORE_BLOCKS).toggle(player.getPlayer());
            }
        });
    }
}
