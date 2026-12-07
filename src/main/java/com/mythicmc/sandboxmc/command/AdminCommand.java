package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.audit.AuditAction;
import com.mythicmc.sandboxmc.audit.AuditLog;
import com.mythicmc.sandboxmc.audit.SelfAudited;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.menu.SandboxReviewMenu;
import com.mythicmc.sandboxmc.permission.AdminMode;
import com.mythicmc.sandboxmc.rank.Staff;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;

/** Toggles admin mode; the admin gate is the command condition. */
public final class AdminCommand extends SandboxCommands.PlayerCommand implements SelfAudited {
    public AdminCommand(Staff staff) {
        super(MenuGate.custom("staff.admin", Strings.text("command.admin-command.gate-refusal"), staff::isAdmin),
                "command.admin-command.only-players", player -> {
                    boolean on = AdminMode.toggle(player);
                    AuditLog.record(player, on ? AuditAction.ADMIN_MODE_ON : AuditAction.ADMIN_MODE_OFF, player.getUsername(), null);
                    Sounds.success(player);
                    Msg.success(player, Strings.text(on ? "command.admin-command.on" : "command.admin-command.off"));
                    if (on) {
                        SandboxReviewMenu.notifyQueue(player, SandboxServices.houses(), staff);
                    }
                }, "admin");
    }
}
