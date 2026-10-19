package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.menu.ScoreboardEditor;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.permission.Gated;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import net.minestom.server.command.builder.Command;
import net.minestom.server.entity.Player;

public final class ScoreboardCommand extends Command implements Gated {

    public ScoreboardCommand() {
        super("scoreboard", "sb", "board");

        setDefaultExecutor((sender, ctx) -> {
            if (!(sender instanceof Player player)) {
                Msg.cant(sender, Strings.text("command.scoreboard-command.player-only"));
                return;
            }
            ScoreboardEditor.open(player);
        });
    }

    @Override
    public MenuGate gate() {
        return MenuGate.open("opens the scoreboard editor, which gates itself");
    }
}
