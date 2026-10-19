package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.audit.AuditAction;
import com.mythicmc.sandboxmc.audit.AuditLog;
import com.mythicmc.sandboxmc.audit.SelfAudited;
import com.mythicmc.sandboxmc.permission.AdminMode;
import com.mythicmc.sandboxmc.rank.Staff;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.permission.Gated;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import net.minestom.server.command.builder.Command;
import net.minestom.server.entity.Player;

public final class AdminCommand extends Command implements Gated, SelfAudited {

    private final Staff staff;

    public AdminCommand(Staff staff) {
        super("admin");
        this.staff = staff;

        setDefaultExecutor((sender, ctx) -> {
            if (!(sender instanceof Player player)) {
                Msg.cant(sender, Strings.text("command.admin-command.only-players"));
                return;
            }
            if (!staff.isAdmin(player)) {
                Msg.fail(player, Strings.text("command.admin-command.no-permission"));
                Sounds.fail(player);
                return;
            }
            boolean nowOn = AdminMode.toggle(player);
            AuditLog.record(player, nowOn ? AuditAction.ADMIN_MODE_ON : AuditAction.ADMIN_MODE_OFF,
                    player.getUsername(), null);
            Sounds.success(player);
            if (nowOn) {
                Msg.success(player, Strings.text("command.admin-command.on"));
                com.mythicmc.sandboxmc.menu.SandboxReviewMenu.notifyQueue(player,
                        com.mythicmc.sandboxmc.SandboxServices.houses(), staff);
            } else {
                Msg.success(player, Strings.text("command.admin-command.off"));
            }
        });
    }

    @Override
    public MenuGate gate() {
        return MenuGate.custom("staff.admin",
                Strings.text("command.admin-command.gate-refusal"), staff::isAdmin);
    }
}
