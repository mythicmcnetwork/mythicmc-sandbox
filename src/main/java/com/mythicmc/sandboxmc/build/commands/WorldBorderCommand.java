package com.mythicmc.sandboxmc.build.commands;

import com.mythicmc.sandboxmc.build.CreativeInstance;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.menu.preferences.CreativePreferencesMenu;
import com.mythicmc.sandboxmc.build.menu.preferences.toggles.PlayerStorageToggleButton;
import com.mythicmc.sandboxmc.build.storage.playerdata.CreativePlayerStorage;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.CommandContext;
import net.minestom.server.coordinate.BlockVec;
import org.jetbrains.annotations.NotNull;

public class WorldBorderCommand extends Command {
    public static final String LABEL = "worldborder";

    public WorldBorderCommand() {
        super(LABEL);
        setDefaultExecutor(new CreativeExecutor() {
            @Override
            public void apply(@NotNull BuildPlayer player, @NotNull CommandContext context) {
                CreativePlayerStorage storage = player.getCreativeStorage();
                boolean render = !storage.isRenderingWorldBorder();
                storage.setRenderingWorldBorder(render);
                applyWorldBorder(player);

                PlayerStorageToggleButton.sendToggleChangeFx(player, CreativePreferencesMenu.RENDER_WORLD_BORDER, render);
            }

            @Override
            public boolean canRunWithoutBuildPermissions(BuildPlayer player) {
                return true;
            }
        });
    }

    public static void applyWorldBorder(BuildPlayer player) {
        boolean render = player.getCreativeStorage().isRenderingWorldBorder();
        CreativeInstance instance = player.getInstance();
        if (render) {
            player.sendWorldBorder(instance.getBoundsAsBorder());
        } else {
            BlockVec center = instance.getWorldCenter();
            player.sendWorldBorder(center, Double.MAX_VALUE / 2);
        }
    }
}
