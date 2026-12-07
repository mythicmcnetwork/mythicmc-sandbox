package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.menu.NpcListMenu;

public final class NpcsCommand extends SandboxCommands.PlayerCommand {
    public NpcsCommand() {
        super(MenuGate.open("opens the NPC list, which gates itself"), "command.npcs-command.player-only", NpcListMenu::openFor,
                "npcs");
    }
}
