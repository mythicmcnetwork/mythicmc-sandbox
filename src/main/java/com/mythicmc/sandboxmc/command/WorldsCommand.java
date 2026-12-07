package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.worldgen.WorldStore;
import com.mythicmc.sandboxmc.worldgen.WorldsMenu;

public final class WorldsCommand extends SandboxCommands.PlayerCommand {
    public WorldsCommand(WorldStore worlds) {
        super(MenuGate.open("every player may create and manage their own worlds"), null,
                player -> WorldsMenu.openFor(player, worlds), "worlds");
    }
}
