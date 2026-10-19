package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.worldgen.DecorationsMenu;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.permission.Gated;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import net.minestom.server.command.builder.Command;
import net.minestom.server.entity.Player;

public final class DecorationsCommand extends Command implements Gated {

    public DecorationsCommand() {
        super("decorations");
        setDefaultExecutor((sender, ctx) -> {
            if (!(sender instanceof Player player)) {
                Msg.cant(sender, Strings.text("command.decorations-command.only-players"));
                return;
            }
            DecorationsMenu.openFor(player);
        });
    }

    @Override
    public MenuGate gate() {
        return MenuGate.open("opens the Decorations menu, which gates itself");
    }
}
