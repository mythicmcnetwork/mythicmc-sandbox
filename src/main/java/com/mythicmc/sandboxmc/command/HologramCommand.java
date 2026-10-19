package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.menu.HologramListMenu;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.permission.Gated;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import net.minestom.server.command.builder.Command;
import net.minestom.server.entity.Player;

public final class HologramCommand extends Command implements Gated {

    public HologramCommand() {
        super("hologram", "holo");

        setDefaultExecutor((sender, ctx) -> {
            if (!(sender instanceof Player player)) {
                Msg.cant(sender, Strings.text("command.hologram-command.player-only"));
                return;
            }
            HologramListMenu.openFor(player);
        });
    }

    @Override
    public MenuGate gate() {
        return MenuGate.open("opens the hologram list, which gates itself");
    }
}
