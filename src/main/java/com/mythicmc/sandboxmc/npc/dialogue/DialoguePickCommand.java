package com.mythicmc.sandboxmc.npc.dialogue;

import com.mythicmc.sandboxmc.permission.Gated;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.arguments.ArgumentWord;
import net.minestom.server.command.builder.arguments.number.ArgumentInteger;
import net.minestom.server.entity.Player;

/**
 * Hidden dispatcher behind every clickable dialogue reply: resolves the player's open session, checks the token and
 * calls {@link DialogueServiceImpl#choose}. Stale tokens are ignored silently.
 */
public final class DialoguePickCommand extends Command implements Gated {

    public DialoguePickCommand(DialogueServiceImpl service) {
        super("dialoguepick");

        // No usage hint: a player typing it gets a no-op instead of a leaked command.
        setDefaultExecutor((sender, ctx) -> { });

        ArgumentWord tokenArg = ArgumentType.Word("token");
        ArgumentWord nodeArg = ArgumentType.Word("node");
        ArgumentInteger indexArg = ArgumentType.Integer("index");
        addSyntax((sender, ctx) -> {
            if (!(sender instanceof Player player)) {
                return;
            }
            service.choose(player, ctx.get(tokenArg), ctx.get(nodeArg), ctx.get(indexArg));
        }, tokenArg, nodeArg, indexArg);
    }

    @Override
    public MenuGate gate() {
        return MenuGate.open("hidden click dispatcher for dialogue buttons, it only routes the caller's own click");
    }
}
