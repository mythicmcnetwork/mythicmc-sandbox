package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.permission.Access;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.session.SandboxHotbar;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;

public final class ClearCommand extends SandboxCommands.PlayerCommand {
    public ClearCommand() {
        super(Gates.of(Capability.CLEAR_INVENTORY), "command.clear-command.only-players", player -> {
            if (!Access.can(player, Capability.CLEAR_INVENTORY)) {
                Msg.fail(player, Strings.text("command.clear-command.no-permission"));
                return;
            }
            player.getInventory().clear();
            SandboxHotbar.give(player);
            Msg.success(player, Strings.text("command.clear-command.cleared"));
        }, "clear");
    }
}
