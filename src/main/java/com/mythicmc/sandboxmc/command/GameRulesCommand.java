package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.menu.GameRulesMenu;

public final class GameRulesCommand extends SandboxCommands.PlayerCommand {
    public GameRulesCommand() {
        super(MenuGate.open("opens the Game Rules menu, which gates itself"), "command.game-rules-command.player-only", GameRulesMenu::openFor,
                "gamerules", "gr");
    }
}
