package com.mythicmc.sandboxmc.build.menu.blueprints;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.build.commands.CreativeExecutor;
import com.mythicmc.sandboxmc.build.menu.CreativeMainMenu;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.worldedit.WorldEdit;
import com.mythicmc.sandboxmc.permission.Gated;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.permission.Capability;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.CommandContext;
import org.jetbrains.annotations.NotNull;

public class BlueprintsCommand extends Command implements Gated {
    public static final String LABEL = "blueprints";

    public BlueprintsCommand() {
        super(LABEL, "schem", "schematic", "/schem", "/schematic");
        setDefaultExecutor(new CreativeExecutor() {
            @Override
            public void apply(@NotNull BuildPlayer player, @NotNull CommandContext context) {
                House house = WorldEdit.buildHouse(player.getPlayer(), SandboxServices.houses());
                if (house == null) {
                    return;
                }
                CreativeMainMenu mainMenu = new CreativeMainMenu(player);
                new BlueprintsMenu(mainMenu, player, house).display(player.getPlayer());
            }
        });
    }

    @Override
    public MenuGate gate() {
        // Gated like the wand and Build Tools menu, not on Build Mode being open.
        return Gates.of(Capability.WORLDEDIT);
    }
}
