package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.menu.ScoreboardEditor;

public final class ScoreboardCommand extends SandboxCommands.PlayerCommand {
    public ScoreboardCommand() {
        super(MenuGate.open("opens the scoreboard editor, which gates itself"), "command.scoreboard-command.player-only", ScoreboardEditor::open,
                "scoreboard", "sb", "board");
    }
}
