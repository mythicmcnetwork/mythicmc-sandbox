package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.audit.AuditAction;
import com.mythicmc.sandboxmc.audit.AuditLog;
import com.mythicmc.sandboxmc.audit.SelfAudited;
import com.mythicmc.sandboxmc.permission.Access;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.session.Vanish;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.permission.Gated;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import net.minestom.server.command.builder.Command;
import net.minestom.server.entity.Player;

public final class VanishCommand extends Command implements Gated, SelfAudited {

    public VanishCommand() {
        super("vanish");

        setDefaultExecutor((sender, ctx) -> {
            if (!(sender instanceof Player player)) {
                Msg.cant(sender, Strings.text("command.vanish-command.players-only"));
                return;
            }
            if (!Access.can(player, Capability.VANISH)) {
                Msg.cant(player, Strings.text("command.vanish-command.not-own-sandbox"));
                Sounds.fail(player);
                return;
            }
            boolean nowVanished = Vanish.toggle(player);
            AuditLog.record(player, AuditAction.VANISH_TOGGLED, player.getUsername(),
                    nowVanished ? "Vanished" : "Visible again");
            Sounds.click(player);
            if (nowVanished) {
                Msg.success(player, Strings.text("command.vanish-command.vanished"));
            } else {
                Msg.success(player, Strings.text("command.vanish-command.visible"));
            }
        });
    }

    @Override
    public MenuGate gate() {
        return Gates.of(Capability.VANISH);
    }
}
