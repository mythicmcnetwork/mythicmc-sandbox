package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sound.TunesMenu;

public final class SoundsCommand extends SandboxCommands.PlayerCommand {
    public SoundsCommand() {
        super(MenuGate.open("opens the Tunes menu, which gates itself"), "command.sounds-command.player-only", player -> TunesMenu.open(player, null),
                "sounds", "tunes", "soundstudio");
    }
}
