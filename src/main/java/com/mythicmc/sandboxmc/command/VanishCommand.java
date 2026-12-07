package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.audit.AuditAction;
import com.mythicmc.sandboxmc.audit.AuditLog;
import com.mythicmc.sandboxmc.audit.SelfAudited;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.session.Vanish;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;

public final class VanishCommand extends SandboxCommands.PlayerCommand implements SelfAudited {
    public VanishCommand() {
        super(Gates.of(Capability.VANISH), "command.vanish-command.players-only", player -> {
            boolean vanished = Vanish.toggle(player);
            AuditLog.record(player, AuditAction.VANISH_TOGGLED, player.getUsername(), vanished ? "Vanished" : "Visible again");
            Sounds.click(player);
            Msg.success(player, Strings.text(vanished ? "command.vanish-command.vanished" : "command.vanish-command.visible"));
        }, "vanish");
    }
}
