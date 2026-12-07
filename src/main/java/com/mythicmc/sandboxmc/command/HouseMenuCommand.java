package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.session.SandboxHotbar;

public final class HouseMenuCommand extends SandboxCommands.PlayerCommand {
    public HouseMenuCommand() {
        super(Gates.of(Capability.OPEN_MENU), "command.house-menu-command.player-only", SandboxHotbar::openOwnerMenu,
                "sandboxmenu", "manage");
    }
}
