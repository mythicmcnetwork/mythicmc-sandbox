package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.worldgen.DecorationsMenu;

public final class DecorationsCommand extends SandboxCommands.PlayerCommand {
    public DecorationsCommand() {
        super(MenuGate.open("opens the Decorations menu, which gates itself"), "command.decorations-command.only-players", DecorationsMenu::openFor,
                "decorations");
    }
}
