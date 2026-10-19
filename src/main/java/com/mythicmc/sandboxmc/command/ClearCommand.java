package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.permission.Access;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.session.SandboxHotbar;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.permission.Gated;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import net.minestom.server.command.builder.Command;
import net.minestom.server.entity.Player;

public final class ClearCommand extends Command implements Gated {

    public ClearCommand() {
        super("clear");

        setDefaultExecutor((sender, ctx) -> {
            if (!(sender instanceof Player player)) {
                Msg.cant(sender, Strings.text("command.clear-command.only-players"));
                return;
            }
            if (!Access.can(player, Capability.CLEAR_INVENTORY)) {
                Msg.fail(player, Strings.text("command.clear-command.no-permission"));
                return;
            }
            player.getInventory().clear();
            SandboxHotbar.give(player);
            Msg.success(player, Strings.text("command.clear-command.cleared"));
        });
    }

    @Override
    public MenuGate gate() {
        return Gates.of(Capability.CLEAR_INVENTORY);
    }
}
