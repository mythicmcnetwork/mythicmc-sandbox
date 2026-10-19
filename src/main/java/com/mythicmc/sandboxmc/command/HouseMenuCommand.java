package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.permission.Access;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.permission.Gated;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import net.minestom.server.command.builder.Command;
import net.minestom.server.entity.Player;

public final class HouseMenuCommand extends Command implements Gated {

    public HouseMenuCommand() {
        super("sandboxmenu", "manage");

        setDefaultExecutor((sender, ctx) -> {
            if (!(sender instanceof Player player)) {
                Msg.cant(sender, Strings.text("command.house-menu-command.player-only"));
                return;
            }
            if (!Access.can(player, Capability.OPEN_MENU)) {
                Msg.cant(player, Strings.text("command.house-menu-command.not-while-visiting"));
                return;
            }
            com.mythicmc.sandboxmc.session.SandboxHotbar.openOwnerMenu(player);
        });
    }

    @Override
    public MenuGate gate() {
        return Gates.of(Capability.OPEN_MENU);
    }
}
