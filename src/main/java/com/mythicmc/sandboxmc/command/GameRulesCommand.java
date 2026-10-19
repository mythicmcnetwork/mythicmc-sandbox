package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.menu.GameRulesMenu;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.permission.Gated;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import net.minestom.server.command.builder.Command;
import net.minestom.server.entity.Player;

public final class GameRulesCommand extends Command implements Gated {

    public GameRulesCommand() {
        super("gamerules", "gr");

        setDefaultExecutor((sender, ctx) -> {
            if (!(sender instanceof Player player)) {
                Msg.cant(sender, Strings.text("command.game-rules-command.player-only"));
                return;
            }
            GameRulesMenu.openFor(player);
        });
    }

    @Override
    public MenuGate gate() {
        return MenuGate.open("opens the Game Rules menu, which gates itself");
    }
}
