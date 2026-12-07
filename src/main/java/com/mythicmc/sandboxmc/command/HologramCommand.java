package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.menu.HologramListMenu;

public final class HologramCommand extends SandboxCommands.PlayerCommand {
    public HologramCommand() {
        super(MenuGate.open("opens the hologram list, which gates itself"), "command.hologram-command.player-only", HologramListMenu::openFor,
                "hologram", "holo");
    }
}
