package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.session.VisitorTest;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.permission.Gated;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import net.minestom.server.command.builder.Command;
import net.minestom.server.entity.Player;

public final class VisitorModeCommand extends Command implements Gated {

    public VisitorModeCommand() {
        super("visitormode", "testmode");

        setDefaultExecutor((sender, ctx) -> {
            if (!(sender instanceof Player player)) {
                Msg.cant(sender, Strings.text("command.visitor-mode-command.players-only"));
                return;
            }
            boolean now = VisitorTest.toggle(player);
            Sounds.click(player);
            if (now) {
                player.sendActionBar(Msg.plain(Msg.WARN, Strings.text("command.visitor-mode-command.on")));
            } else {
                player.sendActionBar(Msg.plain(Msg.SUCCESS, Strings.text("command.visitor-mode-command.off")));
            }
        });
    }

    @Override
    public MenuGate gate() {
        return MenuGate.open("self-scoped preview toggle, it only ever changes the caller");
    }
}
