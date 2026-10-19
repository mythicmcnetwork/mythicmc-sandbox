package com.mythicmc.sandboxmc.build.commands.patterns;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.command.builder.exception.ArgumentSyntaxException;


public class PatternParseException extends ArgumentSyntaxException {
    private final String inputPiece;
    private final String errorMsg;

    public PatternParseException(String inputPiece, String errorMsg) {
        super(errorMsg, inputPiece, 0);
        this.inputPiece = inputPiece;
        this.errorMsg = errorMsg;
    }

    public void sendError(BuildPlayer player) {
        player.sendPit(NamedTextColor.RED, Strings.text("build.commands.patterns.pattern-parse-exception.title"), MiniText.mm(Strings.text("build.commands.patterns.pattern-parse-exception.message")));
        player.sendMessage(MiniText.mm(Strings.text("build.commands.patterns.pattern-parse-exception.input", "input", inputPiece)));
        player.sendMessage(MiniText.mm(Strings.text("build.commands.patterns.pattern-parse-exception.error", "error", errorMsg)));
    }
}
