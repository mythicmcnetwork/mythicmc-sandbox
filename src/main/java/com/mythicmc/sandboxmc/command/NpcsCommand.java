package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.menu.NpcListMenu;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.permission.Gated;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import net.minestom.server.command.builder.Command;
import net.minestom.server.entity.Player;

public final class NpcsCommand extends Command implements Gated {

    public NpcsCommand() {
        super("npcs");

        setDefaultExecutor((sender, ctx) -> {
            if (!(sender instanceof Player player)) {
                Msg.cant(sender, Strings.text("command.npcs-command.player-only"));
                return;
            }
            NpcListMenu.openFor(player);
        });
    }

    @Override
    public MenuGate gate() {
        return MenuGate.open("opens the NPC list, which gates itself");
    }
}
