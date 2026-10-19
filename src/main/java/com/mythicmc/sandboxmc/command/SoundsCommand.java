package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.sound.TunesMenu;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.permission.Gated;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import net.minestom.server.command.builder.Command;
import net.minestom.server.entity.Player;

public final class SoundsCommand extends Command implements Gated {

    public SoundsCommand() {
        super("sounds", "tunes", "soundstudio");

        setDefaultExecutor((sender, ctx) -> {
            if (sender instanceof Player player) {
                TunesMenu.open(player, null);
            } else {
                Msg.cant(sender, Strings.text("command.sounds-command.player-only"));
            }
        });
    }

    @Override
    public MenuGate gate() {
        return MenuGate.open("opens the Tunes menu, which gates itself");
    }
}
