package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.session.VisitorTest;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;

public final class VisitorModeCommand extends SandboxCommands.PlayerCommand {
    public VisitorModeCommand() {
        super(MenuGate.open("self-scoped preview toggle, it only ever changes the caller"), "command.visitor-mode-command.players-only", player -> {
            boolean on = VisitorTest.toggle(player);
            Sounds.click(player);
            player.sendActionBar(on
                    ? Msg.plain(Msg.WARN, Strings.text("command.visitor-mode-command.on"))
                    : Msg.plain(Msg.SUCCESS, Strings.text("command.visitor-mode-command.off")));
        }, "visitormode", "testmode");
    }
}
