package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.permission.Gated;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.audience.Audience;
import net.minestom.server.command.builder.Command;
import net.minestom.server.entity.Player;

/** The credit the license requires to stay visible to players. See LICENSE, "Attribution". */
public final class CreditsCommand extends Command implements Gated {

    public CreditsCommand() {
        super("credits", "about");
        setDefaultExecutor((sender, ctx) -> send(sender));
    }

    public static void send(Audience to) {
        Msg.blank(to);
        Msg.line(to, text(to, "credit"));
        Msg.line(to, text(to, "source"));
        Msg.line(to, text(to, "license"));
        Msg.blank(to);
        if (to instanceof Player player) {
            Sounds.click(player);
        }
    }

    /** One credits line in the viewer's language. */
    public static String text(Audience to, String line) {
        String key = "command.credits-command." + line;
        return to instanceof Player player ? Strings.text(player, key) : Strings.text(key);
    }

    @Override
    public MenuGate gate() {
        return MenuGate.open("anyone may see who made the server");
    }
}
