package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.permission.Gated;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.worldgen.WorldStore;
import com.mythicmc.sandboxmc.worldgen.WorldsMenu;
import net.minestom.server.command.builder.Command;
import net.minestom.server.entity.Player;

/** Opens the worlds menu, where Divine+ players create, enter and manage their worlds. */
public final class WorldsCommand extends Command implements Gated {

    private final WorldStore worlds;

    public WorldsCommand(WorldStore worlds) {
        super("worlds");
        this.worlds = worlds;
        setDefaultExecutor((sender, ctx) -> {
            if (sender instanceof Player player) {
                WorldsMenu.openFor(player, worlds);
            }
        });
    }

    @Override
    public MenuGate gate() {
        return MenuGate.open("every player may create and manage their own worlds");
    }
}
