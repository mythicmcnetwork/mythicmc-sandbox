package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.permission.Access;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.session.SandboxHotbar;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;

public final class HouseMenuCommand extends SandboxCommands.PlayerCommand {
    public HouseMenuCommand() {
        super(Gates.of(Capability.OPEN_MENU), "command.house-menu-command.player-only", player -> {
            if (Access.can(player, Capability.OPEN_MENU)) {
                SandboxHotbar.openOwnerMenu(player);
            } else {
                Msg.cant(player, Strings.text("command.house-menu-command.not-while-visiting"));
            }
        }, "sandboxmenu", "manage");
    }
}
