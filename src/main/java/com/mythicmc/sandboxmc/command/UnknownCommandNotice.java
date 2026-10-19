package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.command.CommandManager;
import net.minestom.server.command.CommandSender;
import net.minestom.server.entity.Player;

public final class UnknownCommandNotice {

    private static final int MAX_ECHO = 32;

    private UnknownCommandNotice() {
    }

    public static void install(CommandManager commands) {
        commands.setUnknownCommandCallback((sender, command) -> notice(sender, command));
    }

    private static void notice(CommandSender sender, String command) {
        String typed = MiniText.escape(firstWord(command));
        if (!(sender instanceof Player player)) {
            Msg.fail(sender, Strings.text("command.unknown-command-notice.console", "command", typed));
            return;
        }
        Msg.fail(player, Strings.text("command.unknown-command-notice.player",
                "command", typed));
        Sounds.fail(player);
    }

    private static String firstWord(String command) {
        if (command == null) {
            return "";
        }
        String word = command.strip().split("\\s+", 2)[0];
        return word.length() <= MAX_ECHO ? word : word.substring(0, MAX_ECHO) + "…";
    }
}
